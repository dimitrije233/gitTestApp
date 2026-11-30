# Hot repository star snapshots

Collects the raw data behind the Hot Repositories tab: one star-count reading
per repository per day. This is independent of the Android app and can run
before any of the app is built.

## Why this exists now

Star velocity (stars gained over the last seven days) is the main "hot"
signal, and it can only be computed from readings taken at the time. GitHub
does not expose a repository's historical star count, so a day without a
snapshot is a day of history that is gone for good. The workflow therefore
starts before the feature that will read this data.

## What it records

`snapshots.json` holds one row per repository per UTC date:

| Field | Meaning |
|---|---|
| `date` | The UTC date the reading was taken (`YYYY-MM-DD`). |
| `full_name` | `owner/repo`. |
| `stars` | `stargazers_count`. This is the real star count; GitHub's `watchers_count` mirrors it and is intentionally not used. |
| `forks` | `forks_count`, kept so a later quality filter can check the fork-to-star ratio. |
| `pushed_at` | When the repository was last pushed, as a rough activity signal. |

Rows are sorted by date, then name. Running the collector twice on the same
day updates that day's counts in place; it never writes a duplicate row.

## What it deliberately does not do

It does not compute a hot score and it does not generate `hot.json`. Both need
at least seven days of readings to mean anything, and producing either now
would mean inventing growth numbers. Add them once the history exists.

## How it chooses repositories

Two GitHub search queries run each day:

- Repositories **created** within the last 30 days with at least 50 stars, to
  catch things that are new.
- Repositories **pushed** within the last 7 days with at least 50 stars, to
  catch older projects that are active again.

Each query is capped at 500 results so it stays far below the search API's
1,000-result ceiling. The thresholds are starting points in `snapshot.py` and
are meant to be tuned once real output is visible.

## Running it

GitHub Actions runs it daily (`.github/workflows/hot-snapshot.yml`) and commits
the updated `snapshots.json`. It can also be triggered by hand from the
Actions tab.

Locally:

```bash
export GH_TOKEN=github_pat_xxx   # needs public repository read access
python hot/snapshot.py --output hot/snapshots.json
```

The token is read from the `GH_TOKEN` environment variable and is never
written to the snapshot file or the logs.

## Tests

```bash
python -m unittest hot/test_snapshot.py
```

The tests use a fake GitHub client and make no network calls.
