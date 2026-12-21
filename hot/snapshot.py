"""Daily GitHub star-snapshot collector for the Hot Repositories feature.

This script is intentionally independent of the Android app. It only records
raw data: which repositories were seen, and how many stars each had on a given
UTC date. It does not compute hot scores. Star velocity needs several days of
history, and inventing that history is worse than not having it yet.

The snapshot store is append-only and idempotent. Running twice on the same
day updates that day's counts in place instead of adding duplicate rows, so a
manual re-run can never corrupt the history.

Nothing here calls the network. ``collect_snapshots`` talks to a ``client``
object, and the only real client (``GitHubClient``) is built in ``main``. Tests
pass in a fake.
"""

import argparse
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass
from datetime import datetime, timezone

SEARCH_URL = "https://api.github.com/search/repositories"
USER_AGENT = "github-release-tracker-hot-snapshot"

# GitHub rejects search queries that would match more than 1000 results, and
# only returns the first 1000 anyway. Stay well under the ceiling so a query
# that grows between runs still fits.
MAX_RESULTS_PER_QUERY = 500
RESULTS_PER_PAGE = 100

# Candidate discovery. Varied on purpose: one query finds young repositories,
# the other finds older repositories that are active again. Both are bounded
# by a minimum star count so the daily set stays small and repeatable.
DEFAULT_QUERIES = [
    "created:>={created_after} stars:>={min_stars}",
    "pushed:>={pushed_after} stars:>={min_stars}",
]


class GitHubApiError(Exception):
    """Raised when the GitHub API returns an error or an unexpected payload."""


@dataclass(frozen=True)
class Snapshot:
    """One repository's star count as observed on one UTC date."""

    date: str
    full_name: str
    stars: int
    forks: int
    pushed_at: str
    owner_avatar_url: str

    def to_dict(self) -> dict:
        return {
            "date": self.date,
            "full_name": self.full_name,
            "stars": self.stars,
            "forks": self.forks,
            "pushed_at": self.pushed_at,
            "owner_avatar_url": self.owner_avatar_url,
        }


def utc_today() -> str:
    """Current date in UTC as ``YYYY-MM-DD``.

    UTC, not local time, so a run on any machine records the same date.
    """
    return datetime.now(timezone.utc).strftime("%Y-%m-%d")


def days_ago(days: int, today: str) -> str:
    """Return the UTC date ``days`` before ``today`` (``YYYY-MM-DD``)."""
    current = datetime.strptime(today, "%Y-%m-%d").replace(tzinfo=timezone.utc)
    return datetime.fromtimestamp(
        current.timestamp() - days * 24 * 60 * 60, tz=timezone.utc
    ).strftime("%Y-%m-%d")


def build_queries(today: str, min_stars: int, created_within_days: int,
                  pushed_within_days: int) -> list[str]:
    """Fill the discovery query templates for a given run date."""
    values = {
        "created_after": days_ago(created_within_days, today),
        "pushed_after": days_ago(pushed_within_days, today),
        "min_stars": min_stars,
    }
    return [query.format(**values) for query in DEFAULT_QUERIES]


def parse_repo(item: dict) -> Snapshot | None:
    """Extract the fields we keep from one search result.

    Returns ``None`` when a result is missing a field we require, so one bad
    item never aborts the whole run. ``stargazers_count`` is the star count;
    GitHub's ``watchers_count`` mirrors it and is deliberately not used.
    """
    full_name = item.get("full_name")
    stars = item.get("stargazers_count")
    owner = item.get("owner")
    if not isinstance(full_name, str) or not isinstance(stars, int) or not isinstance(owner, dict):
        return None
    avatar_url = owner.get("avatar_url")
    forks = item.get("forks_count")
    return Snapshot(
        date="",
        full_name=full_name,
        stars=stars,
        forks=forks if isinstance(forks, int) else 0,
        pushed_at=item.get("pushed_at") or "",
        owner_avatar_url=avatar_url if isinstance(avatar_url, str) else "",
    )


def collect_snapshots(client, queries: list[str], today: str,
                      max_results: int = MAX_RESULTS_PER_QUERY) -> list[Snapshot]:
    """Query every discovery search and merge the results into one list.

    A repository matched by more than one query is kept once. The list is
    sorted by name so the saved file is stable between runs.
    """
    seen: dict[str, Snapshot] = {}
    for query in queries:
        for item in client.search_repositories(query, max_results):
            snapshot = parse_repo(item)
            if snapshot is None or snapshot.full_name in seen:
                continue
            seen[snapshot.full_name] = Snapshot(
                date=today,
                full_name=snapshot.full_name,
                stars=snapshot.stars,
                forks=snapshot.forks,
                pushed_at=snapshot.pushed_at,
                owner_avatar_url=snapshot.owner_avatar_url,
            )
    return [seen[name] for name in sorted(seen)]


def empty_store() -> dict:
    return {"snapshots": []}


def load_store(path: str) -> dict:
    """Read the snapshot store, or an empty one if it does not exist yet."""
    if not os.path.exists(path):
        return empty_store()
    with open(path, encoding="utf-8") as handle:
        data = json.load(handle)
    if not isinstance(data, dict) or not isinstance(data.get("snapshots"), list):
        raise ValueError(f"{path} is not a snapshot store")
    return data


def merge_snapshots(store: dict, fresh: list[Snapshot]) -> tuple[dict, int]:
    """Fold new observations into the store, replacing same-day duplicates.

    Returns the updated store and the number of genuinely new rows. A row is
    keyed by (date, repository), so re-running on the same day overwrites that
    day's counts instead of appending a second copy.
    """
    merged: dict[tuple[str, str], dict] = {}
    for row in store["snapshots"]:
        merged[(row["date"], row["full_name"])] = row

    new_rows = 0
    for snapshot in fresh:
        key = (snapshot.date, snapshot.full_name)
        if key not in merged:
            new_rows += 1
        merged[key] = snapshot.to_dict()

    ordered = sorted(merged.values(), key=lambda row: (row["date"], row["full_name"]))
    return {"snapshots": ordered}, new_rows


def save_store(path: str, store: dict) -> None:
    """Write the store atomically so a cancelled run cannot truncate it."""
    temporary = f"{path}.tmp"
    with open(temporary, "w", encoding="utf-8") as handle:
        json.dump(store, handle, indent=2, ensure_ascii=False)
        handle.write("\n")
    os.replace(temporary, path)


class GitHubClient:
    """Minimal GitHub API client built on the standard library.

    Uses only ``urllib`` so the workflow needs no ``pip install``. Handles
    pagination, the search API's 1000-result ceiling, and rate-limit backoff.
    """

    def __init__(self, token: str):
        self._token = token

    def search_repositories(self, query: str, max_results: int) -> list[dict]:
        collected: list[dict] = []
        page = 1
        while len(collected) < max_results:
            per_page = min(RESULTS_PER_PAGE, max_results - len(collected))
            payload = self._get(SEARCH_URL, {
                "q": query,
                "sort": "stars",
                "order": "desc",
                "per_page": per_page,
                "page": page,
            })
            items = payload.get("items", [])
            collected.extend(items)
            if len(items) < per_page or len(collected) >= payload.get("total_count", 0):
                break
            page += 1
        return collected[:max_results]

    def _get(self, url: str, params: dict) -> dict:
        full_url = f"{url}?{urllib.parse.urlencode(params)}"
        for attempt in range(3):
            request = urllib.request.Request(full_url, headers={
                "Authorization": f"Bearer {self._token}",
                "Accept": "application/vnd.github+json",
                "User-Agent": USER_AGENT,
                "X-GitHub-Api-Version": "2022-11-28",
            })
            try:
                with urllib.request.urlopen(request, timeout=30) as response:
                    return json.loads(response.read().decode("utf-8"))
            except urllib.error.HTTPError as error:
                if self._should_retry(error) and attempt < 2:
                    self._wait_for_rate_limit(error)
                    continue
                detail = error.read().decode("utf-8", errors="replace")[:300]
                raise GitHubApiError(
                    f"GitHub API returned HTTP {error.code} for {url}: {detail}"
                ) from error
        raise GitHubApiError(f"GitHub API request failed repeatedly: {url}")

    @staticmethod
    def _should_retry(error: urllib.error.HTTPError) -> bool:
        # 429 (rate limited now) is retried on its own, without needing
        # x-ratelimit-remaining to have shown up as "0", while 403 is only a
        # retry when the official limit has been exhausted.
        if error.code == 429:
            return True
        return error.code == 403 and error.headers.get("x-ratelimit-remaining") == "0"

    @staticmethod
    def _wait_for_rate_limit(error: urllib.error.HTTPError) -> None:
        import time
        delay = GitHubClient._retry_delay(error)
        if delay is None:
            delay = 60
        print(f"Rate limit reached, waiting {delay}s", file=sys.stderr)
        time.sleep(min(delay, 300))

    @staticmethod
    def _retry_delay(error: urllib.error.HTTPError) -> int | None:
        """Seconds to wait before retrying, from Retry-After if present.

        ``Retry-After`` is honored over ``x-ratelimit-reset`` because the
        server sent it as an explicit instruction. A fractional or invalid
        value falls back to the reset header, then to a fixed 60s.
        """
        retry_after = error.headers.get("Retry-After")
        if retry_after:
            try:
                return max(0, int(float(retry_after)))
            except ValueError:
                pass
        reset = error.headers.get("x-ratelimit-reset")
        if reset and reset.isdigit():
            import time
            return max(0, int(reset) - int(time.time())) + 1
        return None


def main(argv: list[str]) -> int:
    parser = argparse.ArgumentParser(description="Collect daily GitHub star snapshots.")
    parser.add_argument("--output", default="hot/snapshots.json",
                        help="snapshot store to read and update")
    parser.add_argument("--min-stars", type=int, default=50,
                        help="ignore repositories below this star count")
    parser.add_argument("--created-within-days", type=int, default=30,
                        help="window for the new-repository query")
    parser.add_argument("--pushed-within-days", type=int, default=7,
                        help="window for the recently-active query")
    parser.add_argument("--max-results", type=int, default=MAX_RESULTS_PER_QUERY,
                        help="cap on results read per query")
    parser.add_argument("--date", default=None,
                        help="override the snapshot date (YYYY-MM-DD); default is today, UTC")
    args = parser.parse_args(argv)

    token = os.environ.get("GH_TOKEN", "")
    if not token:
        print("GH_TOKEN is not set. Provide a GitHub token with public read access.",
              file=sys.stderr)
        return 2

    today = args.date or utc_today()
    queries = build_queries(
        today, args.min_stars, args.created_within_days, args.pushed_within_days
    )
    print("Collecting snapshots:")
    for query in queries:
        print(f"  {query}")

    fresh = collect_snapshots(GitHubClient(token), queries, today, args.max_results)
    store, new_rows = merge_snapshots(load_store(args.output), fresh)
    save_store(args.output, store)

    print(f"Recorded {len(fresh)} repositories for {today} "
          f"({new_rows} new rows, {len(store['snapshots'])} total).")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
