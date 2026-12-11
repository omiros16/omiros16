# Graph Report - omiros16  (2026-12-11)

## Corpus Check
- 27 files · ~31,759 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 20 file(s) not represented in the graph (top: .xml 12, .woff2 5, (none) 1)
- WARNING: 20 of 56 files seen (36%) have no supported extractor and are missing from this graph entirely. It may look complete while representing only part of the codebase.

## Summary
- 499 nodes · 1092 edges · 21 communities (17 shown, 4 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 26 edges (avg confidence: 0.8)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `67418e2b`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- app.js
- DayStore
- MainActivity.java
- update.mjs
- model.test.mjs
- data.test.mjs
- deploy
- MainActivity
- Override
- .buildUi
- model.js
- android.view.View
- markets.js
- .buildRow
- analyze.js
- backtest.mjs
- .openEditor
- Sign.java
- teams.js
- package.py
- sw.js

## God Nodes (most connected - your core abstractions)
1. `MainActivity` - 57 edges
2. `DayStore` - 20 edges
3. `analyze()` - 18 edges
4. `esc()` - 17 edges
5. `buildLeague()` - 16 edges
6. `buildMarkets()` - 15 edges
7. `valueBetsHtml()` - 14 edges
8. `picksHtml()` - 13 edges
9. `main()` - 13 edges
10. `drawMatch()` - 12 edges

## Surprising Connections (you probably didn't know these)
- `MainActivity` --references--> `DayStore`  [EXTRACTED]
  app/src/main/java/com/omiros/timetable/MainActivity.java → app/src/main/java/com/omiros/timetable/DayStore.java
- `MainActivity` --references--> `Day`  [EXTRACTED]
  app/src/main/java/com/omiros/timetable/MainActivity.java → app/src/main/java/com/omiros/timetable/DayStore.java
- `analyze()` --calls--> `buildMarkets()`  [EXTRACTED]
  football/js/analyze.js → football/js/markets.js
- `analyze()` --calls--> `outcome1x2()`  [EXTRACTED]
  football/js/analyze.js → football/js/model.js
- `analyze()` --calls--> `scoreMatrix()`  [EXTRACTED]
  football/js/analyze.js → football/js/model.js

## Import Cycles
- None detected.

## Communities (21 total, 4 thin omitted)

### Community 0 - "app.js"
Cohesion: 0.08
Nodes (65): table(), teamForm(), absHtml(), $app, availableTabs(), bankroll(), computeMatch(), dayFmt (+57 more)

### Community 1 - "DayStore"
Cohesion: 0.06
Nodes (6): DayStore, Day, DialogInterface.OnClickListener, ReminderReceiver, Reminders, RescheduleReceiver

### Community 2 - "MainActivity.java"
Cohesion: 0.04
Nodes (3): DialogInterface.OnClickListener, DialogInterface.OnClickListener, Theme

### Community 3 - "update.mjs"
Cohesion: 0.12
Nodes (38): prepare(), LEAGUES, dayOf(), isoDay(), parseCsv(), today(), ALIASES, DROP (+30 more)

### Community 4 - "model.test.mjs"
Cohesion: 0.07
Nodes (28): after, att, before, bt, ca, cc, cd, cor (+20 more)

### Community 5 - "data.test.mjs"
Cohesion: 0.07
Nodes (24): Αγορές, Ανάλυση Αγώνων ⚽, Για προγραμματιστές, Εγκατάσταση (μία φορά), Ενημέρωση και βάρος, Πηγές δεδομένων, Πώς υπολογίζει, index (+16 more)

### Community 6 - "deploy"
Cohesion: 0.08
Nodes (29): runs-on, steps, timeout-minutes, environment, if, needs, runs-on, steps (+21 more)

### Community 8 - "Override"
Cohesion: 0.16
Nodes (5): View.OnClickListener, Runnable, View.OnLongClickListener, DatePickerDialog.OnDateSetListener, Runnable

### Community 9 - ".buildUi"
Cohesion: 0.13
Nodes (6): View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, Runnable

### Community 10 - "model.js"
Cohesion: 0.19
Nodes (19): dcTau(), fitDispersion(), fitGoals(), fitLeague(), fitRatings(), fitRho(), fitShotProxy(), goalTarget() (+11 more)

### Community 11 - "android.view.View"
Cohesion: 0.14
Nodes (6): View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, PopupMenu.OnMenuItemClickListener

### Community 12 - "markets.js"
Cohesion: 0.30
Nodes (14): asian(), buildMarkets(), countMarket(), fmt(), goalDists(), item(), over(), sumM() (+6 more)

### Community 13 - ".buildRow"
Cohesion: 0.18
Nodes (4): View.OnClickListener, View.OnClickListener, View.OnLongClickListener, Runnable

### Community 14 - "analyze.js"
Cohesion: 0.30
Nodes (11): analyze(), availability(), averages(), meetingsOf(), num(), seasonGames(), absenceEffect(), expectedGoals() (+3 more)

### Community 15 - "backtest.mjs"
Cohesion: 0.26
Nodes (11): F, weightFn(), implied(), meetings(), promotedAt(), res(), runLeague(), score() (+3 more)

### Community 18 - "teams.js"
Cohesion: 0.36
Nodes (8): dice(), DIGRAPHS, grams(), GREEK_ALIASES, latin(), LETTERS, plain(), searchTeams()

### Community 19 - "package.py"
Cohesion: 0.32
Nodes (3): fetch(), build.sh script, write_aligned()

## Knowledge Gaps
- **4 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `MainActivity` to `DayStore`, `MainActivity.java`, `Override`, `.buildUi`, `android.view.View`, `.buildRow`, `.openEditor`?**
  _High betweenness centrality (0.078) - this node is a cross-community bridge._
- **Should `app.js` be split into smaller, more focused modules?**
  _Cohesion score 0.0773405698778833 - nodes in this community are weakly interconnected._
- **Why does `jobs` connect `deploy` to `data.test.mjs`?**
  _High betweenness centrality (0.047) - this node is a cross-community bridge._
- **Should `DayStore` be split into smaller, more focused modules?**
  _Cohesion score 0.05764145954521417 - nodes in this community are weakly interconnected._
- **Why does `DayStore` connect `DayStore` to `Override`, `.buildRow`, `MainActivity`?**
  _High betweenness centrality (0.033) - this node is a cross-community bridge._
- **Should `MainActivity.java` be split into smaller, more focused modules?**
  _Cohesion score 0.044444444444444446 - nodes in this community are weakly interconnected._
- **Should `update.mjs` be split into smaller, more focused modules?**
  _Cohesion score 0.12070874861572536 - nodes in this community are weakly interconnected._