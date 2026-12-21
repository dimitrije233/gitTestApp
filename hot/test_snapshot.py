"""Tests for the star-snapshot collector. No network access."""

import json
import os
import tempfile
import unittest
from unittest import mock

import snapshot


def repo(name, stars, forks=1, pushed_at="2026-01-01T00:00:00Z"):
    return {
        "full_name": name,
        "stargazers_count": stars,
        "forks_count": forks,
        "pushed_at": pushed_at,
    }


class FakeClient:
    """Returns scripted search results, keyed by the query string."""

    def __init__(self, results):
        self.results = results
        self.calls = []

    def search_repositories(self, query, max_results):
        self.calls.append((query, max_results))
        return self.results.get(query, [])[:max_results]


class ParseRepoTest(unittest.TestCase):
    def test_reads_star_count_not_watchers(self):
        parsed = snapshot.parse_repo({
            **repo("octo/hello", stars=10),
            "watchers_count": 999,
        })
        self.assertEqual(parsed.stars, 10)

    def test_rejects_item_without_a_name(self):
        self.assertIsNone(snapshot.parse_repo({"stargazers_count": 5}))

    def test_rejects_non_numeric_star_count(self):
        self.assertIsNone(snapshot.parse_repo(
            {"full_name": "octo/hello", "stargazers_count": "lots"}
        ))

    def test_defaults_missing_forks(self):
        parsed = snapshot.parse_repo(
            {"full_name": "octo/hello", "stargazers_count": 5}
        )
        self.assertEqual(parsed.forks, 0)


class CollectSnapshotsTest(unittest.TestCase):
    def test_merges_queries_and_deduplicates(self):
        client = FakeClient({
            "q1": [repo("b/b", 2), repo("a/a", 1)],
            "q2": [repo("a/a", 5), repo("c/c", 3)],
        })
        collected = snapshot.collect_snapshots(client, ["q1", "q2"], "2026-01-15")

        names = [item.full_name for item in collected]
        self.assertEqual(names, ["a/a", "b/b", "c/c"])
        # The first observation wins; a later query does not overwrite it.
        self.assertEqual(collected[0].stars, 1)
        self.assertTrue(all(item.date == "2026-01-15" for item in collected))

    def test_skips_malformed_items(self):
        client = FakeClient({"q": [{"no": "name"}, repo("ok/repo", 4)]})
        collected = snapshot.collect_snapshots(client, ["q"], "2026-01-15")
        self.assertEqual([item.full_name for item in collected], ["ok/repo"])

    def test_respects_the_result_cap(self):
        client = FakeClient({"q": [repo(f"o/r{i}", i) for i in range(10)]})
        collected = snapshot.collect_snapshots(client, ["q"], "2026-01-15", max_results=3)
        self.assertEqual(len(collected), 3)
        self.assertEqual(client.calls, [("q", 3)])


class MergeSnapshotsTest(unittest.TestCase):
    def test_appends_new_rows(self):
        store = snapshot.empty_store()
        fresh = [snapshot.Snapshot("2026-01-15", "a/a", 10, 1, "")]
        merged, new_rows = snapshot.merge_snapshots(store, fresh)
        self.assertEqual(new_rows, 1)
        self.assertEqual(len(merged["snapshots"]), 1)

    def test_rerun_on_the_same_day_replaces_instead_of_duplicating(self):
        existing = snapshot.Snapshot("2026-01-15", "a/a", 10, 1, "").to_dict()
        store = {"snapshots": [existing]}
        fresh = [snapshot.Snapshot("2026-01-15", "a/a", 25, 2, "")]

        merged, new_rows = snapshot.merge_snapshots(store, fresh)

        self.assertEqual(new_rows, 0)
        self.assertEqual(len(merged["snapshots"]), 1)
        self.assertEqual(merged["snapshots"][0]["stars"], 25)

    def test_keeps_history_from_earlier_days(self):
        store = {"snapshots": [
            snapshot.Snapshot("2026-01-14", "a/a", 10, 1, "").to_dict()
        ]}
        fresh = [snapshot.Snapshot("2026-01-15", "a/a", 30, 1, "")]

        merged, new_rows = snapshot.merge_snapshots(store, fresh)

        self.assertEqual(new_rows, 1)
        dates = [row["date"] for row in merged["snapshots"]]
        self.assertEqual(dates, ["2026-01-14", "2026-01-15"])

    def test_output_is_sorted_by_date_then_name(self):
        store = {"snapshots": [
            snapshot.Snapshot("2026-01-15", "b/b", 1, 0, "").to_dict()
        ]}
        fresh = [
            snapshot.Snapshot("2026-01-16", "a/a", 1, 0, ""),
            snapshot.Snapshot("2026-01-15", "a/a", 1, 0, ""),
        ]
        merged, _ = snapshot.merge_snapshots(store, fresh)
        keys = [(row["date"], row["full_name"]) for row in merged["snapshots"]]
        self.assertEqual(keys, [
            ("2026-01-15", "a/a"),
            ("2026-01-15", "b/b"),
            ("2026-01-16", "a/a"),
        ])


class StoreRoundTripTest(unittest.TestCase):
    def test_missing_file_reads_as_empty(self):
        store = snapshot.load_store(os.path.join(tempfile.gettempdir(), "does-not-exist.json"))
        self.assertEqual(store, {"snapshots": []})

    def test_save_then_load_round_trips(self):
        with tempfile.TemporaryDirectory() as directory:
            path = os.path.join(directory, "snapshots.json")
            snapshot.save_store(path, {"snapshots": [{"date": "2026-01-15"}]})
            self.assertEqual(snapshot.load_store(path), {"snapshots": [{"date": "2026-01-15"}]})

    def test_rejects_a_file_that_is_not_a_store(self):
        with tempfile.TemporaryDirectory() as directory:
            path = os.path.join(directory, "snapshots.json")
            with open(path, "w", encoding="utf-8") as handle:
                json.dump([1, 2, 3], handle)
            with self.assertRaises(ValueError):
                snapshot.load_store(path)


class QueryAndDateTest(unittest.TestCase):
    def test_builds_both_discovery_queries(self):
        queries = snapshot.build_queries(
            today="2026-02-01", min_stars=50,
            created_within_days=30, pushed_within_days=7,
        )
        self.assertEqual(len(queries), 2)
        self.assertIn("created:>=2026-01-02", queries[0])
        self.assertIn("stars:>=50", queries[0])
        self.assertIn("pushed:>=2026-01-25", queries[1])

    def test_days_ago_crosses_a_year_boundary(self):
        self.assertEqual(snapshot.days_ago(10, "2026-01-05"), "2025-12-26")


class GitHubClientRetryTest(unittest.TestCase):
    def test_retries_only_when_the_rate_limit_is_exhausted(self):
        exhausted = self._error(403, {"x-ratelimit-remaining": "0"})
        forbidden = self._error(403, {"x-ratelimit-remaining": "50"})
        self.assertTrue(snapshot.GitHubClient._should_retry(exhausted))
        self.assertFalse(snapshot.GitHubClient._should_retry(forbidden))
        self.assertFalse(snapshot.GitHubClient._should_retry(self._error(404, {})))
        self.assertTrue(snapshot.GitHubClient._should_retry(
            self._error(429, {"x-ratelimit-remaining": "0"})
        ))

    def test_429_retries_independently_of_remaining_header(self):
        self.assertTrue(snapshot.GitHubClient._should_retry(
            self._error(429, {"x-ratelimit-remaining": "50"})
        ))
        self.assertTrue(snapshot.GitHubClient._should_retry(
            self._error(429, {})
        ))

    def test_retry_after_header_is_honored(self):
        delay = snapshot.GitHubClient._retry_delay(
            self._error(429, {"Retry-After": "30"})
        )
        self.assertEqual(delay, 30)

    def test_retry_after_fraction_is_handled(self):
        delay = snapshot.GitHubClient._retry_delay(
            self._error(429, {"Retry-After": "15.7"})
        )
        self.assertEqual(delay, 15)

    def test_retry_after_invalid_falls_back_to_reset(self):
        with mock.patch("time.time", return_value=1000):
            delay = snapshot.GitHubClient._retry_delay(
                self._error(429, {"x-ratelimit-reset": "1060", "Retry-After": "invalid"})
            )
            self.assertEqual(delay, 61)

    @staticmethod
    def _error(code, headers):
        import urllib.error
        return urllib.error.HTTPError(None, code, "", headers, None)


if __name__ == "__main__":
    unittest.main()
