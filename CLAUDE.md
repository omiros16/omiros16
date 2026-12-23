# Two apps in one repository

- `app/`, `build.sh`, `tools/`, `apk/`: **Timetable**, an Android app in plain Java (no Gradle).
- `football/`: **Ανάλυση Αγώνων**, a web app published with GitHub Pages from the default branch.

Work on one of them must not change the other.

## Checking

| Changed | Run, once |
|---|---|
| `football/` | `node football/test/model.test.mjs` |
| `football/scripts/` or the data format | also `node football/scripts/update.mjs football/data` (needs internet), then `node football/test/data.test.mjs football/data` |
| `app/` or `build.sh` | `./build.sh` (there are no automated tests for this app: say what you did not check) |

Check as much as you need to when a change touches:
- saved days on the phone (`DayStore.java`): an update must keep the user's existing data
- probabilities, odds or stakes in `football/js/`

## Rules

- New Timetable version: raise `VERSION_CODE` and `VERSION_NAME` in `build.sh`, and keep the same signing key,
  so that it installs over the old one without losing data.
- `football/data/` is built by the workflow: never commit it.
- A push to the default branch that touches `football/` publishes the site.
