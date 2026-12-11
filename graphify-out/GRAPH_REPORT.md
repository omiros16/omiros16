# Graph Report - omiros16  (2026-12-11)

## Corpus Check
- Corpus is ~31,759 words - fits in a single context window. You may not need a graph.

## Summary
- 569 nodes · 1178 edges · 28 communities (17 shown, 11 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 63 edges (avg confidence: 0.81)
- Token cost: 516,486 input · 0 output

## Community Hubs (Navigation)
- Football UI Rendering
- Timetable Storage & Reminders
- Football Docs & Web Shell
- Data Tests & CI Workflow
- Data Fetch & CSV Parsing
- Timetable Dialogs
- Timetable Main Screen
- Model Test Suite
- Timetable Block Logic
- Poisson Goal Model
- Betting Markets
- Block Editor Widgets
- Timeline Row Rendering
- SDK-Free APK Build
- Match Analysis
- Backtesting
- APK Signing
- Today Screenshot
- Tomorrow Screenshot
- Greek Team Search
- Date Picker Navigation
- Touch Icon
- Icon 192px
- Icon 512px
- SVG Icon
- Offline Service Worker
- Team Search Doc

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
- `Timetable (Android app)` --references--> `Ανάλυση Αγώνων (football match analysis web app)`  [EXTRACTED]
  README.md → football/README.md
- `Hash routes #/ and #/info (Πώς δουλεύει)` --references--> `Self-calibration via weekly backtest over last year`  [AMBIGUOUS]
  football/index.html → football/README.md
- `SIL Open Font License 1.1` --semantically_similar_to--> `SIL Open Font License 1.1`  [INFERRED] [semantically similar]
  football/fonts/LICENSE-Commissioner.txt → football/fonts/LICENSE-FiraSans.txt
- `MainActivity` --references--> `DayStore`  [EXTRACTED]
  app/src/main/java/com/omiros/timetable/MainActivity.java → app/src/main/java/com/omiros/timetable/DayStore.java
- `MainActivity` --references--> `Day`  [EXTRACTED]
  app/src/main/java/com/omiros/timetable/MainActivity.java → app/src/main/java/com/omiros/timetable/DayStore.java

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **Match probability pipeline (strength -> Poisson/NB -> markets, tuned by backtest)** — football_readme_team_strength_model, football_readme_poisson_dixon_coles, football_readme_negative_binomial_stats, football_readme_absences_adjustment, football_readme_head_to_head_correction, football_readme_self_calibration_backtest, football_readme_betting_markets [EXTRACTED 1.00]
- **Scheduled data update and deploy flow** — football_readme_football_workflow, football_readme_update_mjs, football_readme_backtest_mjs, football_readme_model_test_mjs, football_readme_github_pages, football_readme_fixed_data_window [EXTRACTED 1.00]
- **Web app shell bootstrap (manifest, fonts, CSS, JS module, mount point)** — football_index_page, football_index_web_manifest, football_index_commissioner_greek_font, football_index_fira_sans_extra_condensed_font, football_index_app_css, football_index_app_js_module, football_index_main_app_container [INFERRED 0.85]
- **Time-blocking daily planner with completion tracking** — docs_now_fifteen_minute_slots, docs_now_meditation_block, docs_now_completion_toggle, docs_now_progress_bar [INFERRED 0.85]

## Communities (28 total, 11 thin omitted)

### Community 0 - "Football UI Rendering"
Cohesion: 0.08
Nodes (65): table(), teamForm(), absHtml(), $app, availableTabs(), bankroll(), computeMatch(), dayFmt (+57 more)

### Community 1 - "Timetable Storage & Reminders"
Cohesion: 0.06
Nodes (6): DayStore, Day, DialogInterface.OnClickListener, ReminderReceiver, Reminders, RescheduleReceiver

### Community 2 - "Football Docs & Web Shell"
Cohesion: 0.05
Nodes (42): Commissioner font (Commissioner Project Authors, github.com/kosbarts/Commissioner), SIL Open Font License 1.1, Fira Sans (Google Inc.), SIL Open Font License 1.1, css/app.css stylesheet, js/app.js ES module entry, Commissioner Greek variable font preload, Fira Sans Extra Condensed 600 font preload (+34 more)

### Community 3 - "Data Tests & CI Workflow"
Cohesion: 0.05
Nodes (42): index, problems, t0, runs-on, steps, timeout-minutes, concurrency, cancel-in-progress (+34 more)

### Community 4 - "Data Fetch & CSV Parsing"
Cohesion: 0.12
Nodes (38): prepare(), LEAGUES, dayOf(), isoDay(), parseCsv(), today(), ALIASES, DROP (+30 more)

### Community 5 - "Timetable Dialogs"
Cohesion: 0.05
Nodes (3): DialogInterface.OnClickListener, DialogInterface.OnClickListener, Theme

### Community 6 - "Timetable Main Screen"
Cohesion: 0.09
Nodes (15): View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener, View.OnClickListener (+7 more)

### Community 7 - "Model Test Suite"
Cohesion: 0.07
Nodes (28): after, att, before, bt, ca, cc, cd, cor (+20 more)

### Community 9 - "Poisson Goal Model"
Cohesion: 0.19
Nodes (19): dcTau(), fitDispersion(), fitGoals(), fitLeague(), fitRatings(), fitRho(), fitShotProxy(), goalTarget() (+11 more)

### Community 10 - "Betting Markets"
Cohesion: 0.30
Nodes (14): asian(), buildMarkets(), countMarket(), fmt(), goalDists(), item(), over(), sumM() (+6 more)

### Community 12 - "Timeline Row Rendering"
Cohesion: 0.18
Nodes (4): View.OnClickListener, View.OnClickListener, View.OnLongClickListener, Runnable

### Community 13 - "SDK-Free APK Build"
Cohesion: 0.20
Nodes (6): fetch(), build.sh script, keystore/timetable.p12 signing key, apk/Timetable.apk, VERSION_CODE in build.sh, write_aligned()

### Community 14 - "Match Analysis"
Cohesion: 0.30
Nodes (11): analyze(), availability(), averages(), meetingsOf(), num(), seasonGames(), absenceEffect(), expectedGoals() (+3 more)

### Community 15 - "Backtesting"
Cohesion: 0.26
Nodes (11): F, weightFn(), implied(), meetings(), promotedAt(), res(), runLeague(), score() (+3 more)

### Community 17 - "Today Screenshot"
Cohesion: 0.27
Nodes (10): Block Completion Checkbox, Current-Time Now Line, Vertical Daily Timeline View, Day Navigation (Today / Tomorrow chips, prev/next arrows), 15-Minute Time Slots, Greek-Localized Dark Theme UI, Header Actions (notification bell, overflow menu), Meditation Scheduled Block (+2 more)

### Community 18 - "Tomorrow Screenshot"
Cohesion: 0.28
Nodes (9): Daily Time-Block Planner Screenshot (Greek UI, dark theme), Block Status: Done / Missed / Pending, Day Header (Tomorrow - Friday 2 October), Today/Tomorrow Toggle and Prev/Next Day Navigation, Example Morning Routine (wake/water/dress, 8km run, shower, breakfast, deep work: project), Daily Progress Summary Bar (2 of 7 hours done, 30 min lost), Notification Bell (Reminders), Time Block Card (+1 more)

### Community 19 - "Greek Team Search"
Cohesion: 0.36
Nodes (8): dice(), DIGRAPHS, grams(), GREEK_ALIASES, latin(), LETTERS, plain(), searchTeams()

## Ambiguous Edges - Review These
- `Self-calibration via weekly backtest over last year` → `Hash routes #/ and #/info (Πώς δουλεύει)`  [AMBIGUOUS]
  football/index.html · relation: references

## Knowledge Gaps
- **28 isolated node(s):** `15-minute daily slots (05:00-24:00)`, `Merging same-activity slots into one block`, `Done status cycle (○ -> ✓ -> ✗) and hours tally`, `Activity start notifications (bell toggle)`, `Overflow menu: copy schedule, reset ✓/✗, clear day` (+23 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 167 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **11 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `MainActivity` connect `Timetable Block Logic` to `Timetable Storage & Reminders`, `Timetable Dialogs`, `Timetable Main Screen`, `Block Editor Widgets`, `Timeline Row Rendering`, `Date Picker Navigation`, `Icon Buttons & Ripples`?**
  _High betweenness centrality (0.060) - this node is a cross-community bridge._
- **What connects `15-minute daily slots (05:00-24:00)`, `Merging same-activity slots into one block`, `Done status cycle (○ -> ✓ -> ✗) and hours tally` to the rest of the system?**
  _28 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Football UI Rendering` be split into smaller, more focused modules?**
  _Cohesion score 0.0773405698778833 - nodes in this community are weakly interconnected._
- **Why does `DayStore` connect `Timetable Storage & Reminders` to `Timetable Block Logic`, `Timeline Row Rendering`?**
  _High betweenness centrality (0.025) - this node is a cross-community bridge._
- **Should `Timetable Storage & Reminders` be split into smaller, more focused modules?**
  _Cohesion score 0.05734767025089606 - nodes in this community are weakly interconnected._
- **Should `Football Docs & Web Shell` be split into smaller, more focused modules?**
  _Cohesion score 0.05411764705882353 - nodes in this community are weakly interconnected._

### Low-confidence Hints
_AMBIGUOUS edges — the extractor was unsure. Verify before acting on these._

- **What is the exact relationship between `Self-calibration via weekly backtest over last year` and `Hash routes #/ and #/info (Πώς δουλεύει)`?**
  _Edge tagged AMBIGUOUS (relation: references) - confidence is low._