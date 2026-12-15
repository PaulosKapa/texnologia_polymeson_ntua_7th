# MediaLab Energy Island — Architecture

This document explains **how the whole application fits together**: what each part does, how data flows between the parts, and where each feature of the spec plugs in. It is a map, not code. Read it top to bottom once, then use it as a reference while we build each step.

Sources it is based on:
- `multimedia_project_26-27_v2.pdf` (the spec, called **"the spec"** below)
- `medialab_scenarios_v2/medialab/ΟΔΗΓΟΣ_ΣΕΝΑΡΙΩΝ-2.md` (the scenario guide, called **"the guide"** below). Section 6 of the guide gives the exact formulas; an automatic checker compares our annual cost to theirs with €1 accuracy, so we follow it exactly.

Status markers used throughout:
- **[exists]** already in the repo and works
- **[extend]** already in the repo, needs more fields or methods
- **[new]** to be written

---

## 1. The big idea

The application answers one question: *what should we build, and where, so the island always has electricity at the lowest yearly cost?*

Everything revolves around **three objects**:

| Object | Meaning | Analogy |
|---|---|---|
| **Scenario** | The fixed problem: the island map, budget, diesel plant, loads, candidate sites, the catalog of things we may build, and the representative days. Loaded from files. | The exam question |
| **Plan** | One possible answer: for every candidate site, either "nothing" or one catalog item (e.g. site `s3` → `pv200`). | One student's answer |
| **PlanResult** | The grade of that answer: annual cost, investment, is it acceptable, renewable share, plus the hour-by-hour details. | The grade sheet |

And around **three jobs**:

1. **Evaluate** a plan → simulate every representative day, hour by hour, and add up the cost. (spec A.1 "simulation")
2. **Optimize** → generate many plans, evaluate each, keep the 10 best. (spec A.1 "optimizer")
3. **Show and edit** → the GUI displays a scenario, lets the user build a plan by hand, runs the two jobs above and shows results. (spec A.3)

### The one rule that keeps everything simple

```
   FILES  ───────▶   LOGIC   ───────▶   GUI
 (JSON, CSV)       (plain Java)        (JavaFX)
```

- **Logic code never imports JavaFX.** It only takes data in and returns data out. This is what makes it unit-testable without opening a window, and it is a clean OOP point to explain in the oral exam.
- **GUI code never does the maths.** Buttons call logic methods and display what comes back.

---

## 2. Data flow in one picture

```
 medialab/scenarios/a/                                  
 ├─ island.json   ─┐                                   
 ├─ catalog.json  ─┼──▶ ScenarioLoader ──▶ ScenarioValidator ──▶ Scenario
 └─ days/*.csv,   ─┘        (read)            (check rules)       (in memory)
    weights.json                                                     │
                                                                     │
           user clicks on map ──▶ Placements ──▶ Plan ◀──────────────┤
           or loads a plan file ─────────────────▶ │                 │
                                                   ▼                 ▼
                                            ┌──────────────────────────┐
                                            │       PlanEvaluator      │  for each day:
                                            │  (whole year, cost K)    │──────────────┐
                                            └────────────┬─────────────┘              ▼
                                                         │               ┌──────────────────────┐
                                                         │               │     DaySimulator      │ for each hour:
                                                         │               │  (24 hours of 1 day)  │──────────┐
                                                         │               └──────────┬───────────┘          ▼
                                                         │                          │            ┌───────────────────┐
                                                         │                          │            │    Controller     │
                                                         │                          │            │ (the 4 rules, one │
                                                         │                          │            │  hour)            │
                                                         ▼                          ▼            └───────────────────┘
                                                    PlanResult  ◀─────────────  DayResult  ◀────────  HourResult
                                                         │
             ┌───────────────────────────────────────────┼──────────────────────────────────┐
             ▼                                           ▼                                  ▼
     summary panel (GUI)                     simulation screen (GUI)                 PlanStore (save to
     cost, RES share, acceptable?            plays back the 24 HourResults           medialab/results/)


 Optimizer (ExhaustiveSearch or HeuristicSearch)
   generates Plans ──▶ PlanEvaluator ──▶ PlanResult ──▶ TopPlans (best 10) ──▶ results table (GUI)
        │                                                                     └─▶ PlanStore / CSV export
        └── SearchListener ──▶ progress bar + "best cost vs plans checked" chart (GUI)
```

Read it as nested loops: **the optimizer** loops over plans → **the evaluator** loops over days → **the day simulator** loops over hours → **the controller** decides one hour.

---

## 3. Vocabulary: spec term → class

| Spec / guide term (Greek) | Class |
|---|---|
| νησί, πλέγμα κελιών | `Island` |
| υφιστάμενες μονάδες: ντιζελοστάσιο, φορτίο | `DieselUnit`, `LoadUnit` (subclasses of `Unit`) |
| υποψήφια θέση | `Site` |
| κατάλογος τεχνολογιών | list of `Item` (`Item`, `Wind`, `Battery`) |
| αντιπροσωπευτική ημέρα, βάρος | `Day` |
| σενάριο | `Scenario` |
| σχέδιο | `Plan` |
| ελεγκτής λειτουργίας (4 κανόνες) | `Controller` |
| στάθμη μπαταρίας | `BatteryState` |
| προσομοίωση ημέρας | `DaySimulator` |
| ετήσιο κόστος K, αποδεκτό σχέδιο, μερίδιο ΑΠΕ | `PlanEvaluator` → `PlanResult` |
| βελτιστοποιητής: εξαντλητική με κλάδεμα / ευρετική | `ExhaustiveSearch` / `HeuristicSearch` |
| 10 καλύτερα σχέδια | `TopPlans` |
| έλεγχοι εγκυρότητας | `ScenarioValidator` |

---

## 4. Packages and files

The repo keeps its current package names. Four new packages are added for the logic, plus a test package.

```
texnologia_polymeson_ntua_7th/
├── Main.java                     [extend]  GUI entry point (window, menus, screens)
│
├── models/        DATA ONLY — fields + getters, no maths, no JavaFX
│   ├── Island.java               [extend]  + getTerrain(x, y), getDiesel(), getLoads()
│   ├── Site.java                 [exists]
│   ├── Unit.java                 [exists]  base class of existing units
│   ├── DieselUnit.java           [new]     pmin, pmax, fuel, co2, start
│   ├── LoadUnit.java             [new]     category, scale
│   ├── Item.java                 [exists]  catalog item (used for PV as-is)
│   ├── Wind.java                 [exists]
│   ├── Battery.java              [extend]  + socMin, socMax
│   ├── Day.java                  [new]     one CSV day: 24 solar, 24 wind, profiles, weight
│   ├── Scenario.java             [new]     Island + catalog + days, all in one object
│   ├── Plan.java                 [new]     what is built on each site
│   ├── Tiles.java                [exists]  (JavaFX — see section 11)
│   └── InventoryTiles.java       [exists]  (JavaFX — see section 11)
│
├── actions/       FILES IN AND OUT
│   ├── Loader.java               [extend]  island.json → Island (+ diesel/load fields)
│   ├── UnitsLoader.java          [extend]  catalog.json → items (+ soc_min/soc_max)
│   ├── DaysLoader.java           [new]     days/weights.json + CSVs → list of Day
│   ├── ScenarioLoader.java       [new]     loads a whole scenario folder, then validates
│   ├── ScenarioValidator.java    [new]     the 11 checks of guide section 7
│   ├── ValidationError.java      [new]     one error: file, element, x/y, message
│   ├── ScenarioWriter.java       [new]     Island → island.json (editor "save")
│   ├── PlanStore.java            [new]     save/load plans and results (JSON) + CSV export
│   ├── Inventory.java            [exists]
│   └── Placements.java           [extend]  + toPlan() / loadPlan(plan)
│
├── simulation/    THE MATHS OF ONE PLAN
│   ├── Production.java           [new]     PV, wind and demand formulas
│   ├── BatteryState.java         [new]     one battery's charge level during a day
│   ├── HourResult.java           [new]     the numbers of one hour
│   ├── Controller.java           [new]     the 4 rules for one hour
│   ├── DayResult.java            [new]     24 HourResults + day totals
│   ├── DaySimulator.java         [new]     runs the 24 hours of one day
│   ├── PlanResult.java           [new]     the yearly numbers of one plan
│   └── PlanEvaluator.java        [new]     runs all days, computes cost K
│
├── optimizer/     SEARCHING FOR THE BEST PLAN
│   ├── Optimizer.java            [new]     interface: run(), stop()
│   ├── SearchListener.java       [new]     interface: progress callback for the GUI
│   ├── BaseSearch.java           [new]     what both searches share: threads, counting, stop
│   ├── SearchSpace.java          [new]     the options of each site
│   ├── TopPlans.java             [new]     keeps the 10 best results
│   ├── ExhaustiveSearch.java     [new]     tries everything, skips over-budget branches
│   └── HeuristicSearch.java      [new]     local search, for big scenarios
│
├── app/
│   └── AppState.java             [new]     "what is open right now" (see section 9)
│
└── tests/         PLAIN-JAVA UNIT TESTS (no extra libraries)
    ├── Check.java                [new]     ~20-line assert helper
    ├── TestRunner.java           [new]     main() that runs every test, prints PASS/FAIL
    ├── ProductionTest.java, BatteryStateTest.java, ControllerTest.java, ...
    └── data/tiny/                [new]     a 3×3 scenario small enough to calculate by hand
```

**Dependency direction** (who is allowed to use whom):

```
 Main / GUI  ──▶  app  ──▶  optimizer  ──▶  simulation  ──▶  models
                   │                                          ▲
                   └──────────▶  actions  ────────────────────┘
 tests  ──▶  everything except the GUI
```

Arrows only point one way. `simulation` never knows the optimizer exists; `models` knows nobody. That is what lets us test each layer alone.

---

## 5. The data (`models`)

These classes only **hold** data. If you can read a getter, you can read these.

**Island** [extend] — what's already there: `name`, `width`, `height`, `budget`, `map` (the terrain letters), `units`, `sites`. To add:
- `getTerrain(x, y)` → the map letter at that cell (`'~' '.' '^' 'H'`). Needed for "wind on a mountain gets ×1.15" and for validation.
- `getDiesel()` → the one `DieselUnit`; `getLoads()` → all `LoadUnit`s.

**Unit → DieselUnit, LoadUnit** [new subclasses]. Right now `Loader` keeps only `id/type/x/y` and throws away the diesel's `pmin, pmax, fuel, co2, start` and the load's `category, scale`. The simulation needs them, so each becomes a subclass of `Unit` with its own fields. (The existing `models/Diesel.java` extends `Item`, which is wrong — the diesel plant is not something you can buy from the catalog. It gets replaced by `DieselUnit`.)

**Item → Wind, Battery** [exists/extend]. Catalog entries. `Battery` needs `socMin` and `socMax` added (the catalog has them, the loader skips them). PV needs no subclass: `size` is all it needs.

**Day** [new]. One representative day = one CSV file:
```
name     = "winter.csv"
weight   = 90                      (how many days of the year it stands for)
solar    = double[24]              (0..1)
windMs   = double[24]              (m/s, at land level)
profiles = HashMap<String, double[24]>   e.g. "village" → 24 values
```

**Scenario** [new]. Just a box holding `Island` + `ArrayList<Item> catalog` + `ArrayList<Day> days` + the folder it came from. Passing one `Scenario` around is simpler than passing three things everywhere.

**Plan** [new]. The heart of the program, and deliberately tiny:
```
Item[] choices      // choices[i] = what is built on site i, or null for "nothing"
                    // index i follows the order of island.getSites()
```
Methods: `getChoice(i)`, `setChoice(i, item)`, `getInvestment()` (sum of capex), `copy()`.
Using the site order as the index matters: the guide says multiple batteries are used **in the order their sites appear**, and the exhaustive search walks the sites in that same order.

---

## 6. The simulation (`simulation`) — from smallest to biggest

### 6.1 `Production` — three formulas (guide §6)

Static methods, no state. Each is 3–8 lines and easy to test by hand.

| Method | Formula |
|---|---|
| `pvPower(size, solar)` | `size × solar` |
| `windPower(wind, speed, onMountain)` | if mountain: `v = speed × 1.15`. Then: `v < cutin` or `v ≥ cutout` → 0; `cutin ≤ v < rated` → `size × (v³ − cutin³) / (rated³ − cutin³)`; `rated ≤ v < cutout` → `size` |
| `loadDemand(scale, profileValue)` | `scale × profile × 1000` |

### 6.2 `BatteryState` — one battery during one day

Holds the `Battery` item and its current energy `level` (kWh). Rules from guide §6:

| Method | What it does |
|---|---|
| constructor | `level = min(max(0.5, socMin), socMax) × size` (every day starts here) |
| `maxDischarge()` | `min(pmax, level − socMin × size)` — how much it can give this hour |
| `maxCharge()` | `min(pmax, (socMax × size − level) / eff)` — how much grid energy it can take this hour |
| `discharge(e)` | `level = level − e` |
| `charge(e)` | `level = level + e × eff` (losses happen when charging) |

### 6.3 `Controller` — the 4 rules for one hour (spec pages 3–4, guide §6)

Input: the hour's demand `L`, PV `P_PV`, wind `P_W`, the list of `BatteryState`s, the `DieselUnit`.
Output: one `HourResult`.

```
N      = L − (P_PV + P_W)                        net load: what renewables did not cover
D_max  = sum over batteries of maxDischarge()    what the batteries could give this hour

Rule 1  N ≤ 0          surplus: charge batteries with −N (first battery as much as it can,
                       then the next…). Whatever doesn't fit → curtailment C. Diesel OFF.
Rule 2  0 < N ≤ D_max  batteries discharge N (in site order). Diesel OFF.
Rule 3  N > D_max      diesel ON: P_D = min(max(N − D_max, pmin), pmax).
                       Remaining  R = N − P_D:
                         R > 0 → batteries discharge R
                         R < 0 → batteries charge with −R; what doesn't fit → curtailment
Rule 4  (inside 3)     whatever demand is still uncovered → unserved U (blackout)
```

**Worked examples** — one battery `b300` (size 300, pmax 150, eff 0.9, socMin 0.1 → 30 kWh, socMax 0.95 → 285 kWh), diesel with pmin 100, pmax 700:

| Case | Inputs | What happens | Balance check `PV+W+D+Bdis+U = L+Bch+C` |
|---|---|---|---|
| Rule 1 | L=200, PV=200, W=150, level 150 | N = −150. maxCharge = min(150, 135/0.9=150) = 150. Charges 150 → level 150+135 = **285**. C = 0. | 200+150+0+0+0 = 200+150+0 ✓ |
| Rule 2 | L=300, W=200, level 150 | N = 100. D_max = min(150, 120) = 120. 100 ≤ 120 → discharge 100 → level **50**. | 0+200+0+100+0 = 300+0+0 ✓ |
| Rule 3 | L=400, no renewables, level 50 | N = 400, D_max = 20. P_D = min(max(380, 100), 700) = **380**. R = 20 → discharge 20 → level 30. | 0+0+380+20+0 = 400 ✓ |
| Rule 3, pmin surplus | L=150, W=100, level 30 (empty) | N = 50, D_max = 0. P_D = max(50, 100) = **100** (can't run below pmin). R = −50 → battery charges 50 → level 30+45 = 75. Nothing wasted. | 0+100+100+0+0 = 150+50+0 ✓ |
| Rule 4 | L=1000, nothing else, level 30 | N = 1000, D_max = 0. P_D = **700** (max). R = 300, battery can give 0 → **U = 300** blackout. | 0+0+700+0+300 = 1000 ✓ |

Every one of those rows becomes a unit test.

`HourResult` just stores the numbers of that hour: `demand, pv, wind, diesel, dieselOn, batteryCharge, batteryDischarge, batteryLevel, curtailed, unserved`. The GUI's charts read these directly.

### 6.4 `DaySimulator` — the 24 hours of one day

```
create one BatteryState for every site whose choice is a Battery (in site order)
dieselWasOn = false          (every day starts with the diesel off)
for hour = 0 .. 23:
    L    = sum of loadDemand(...) over all loads, using that load's category column
    P_PV = sum of pvPower(...)  over all sites with a PV
    P_W  = sum of windPower(...) over all sites with a Wind (mountain? → island.getTerrain)
    h    = controller.runHour(L, P_PV, P_W, batteries, diesel)
    if h.dieselOn and not dieselWasOn → starts++        (hour 0 counts too)
    dieselWasOn = h.dieselOn
    add h to the list, add its numbers to the day totals
return DayResult
```

`DayResult` = the 24 `HourResult`s + totals: diesel energy `E_D`, `starts`, total demand `L_d`, total unserved, total curtailed.

### 6.5 `PlanEvaluator` — one plan, the whole year

```
capitalPerYear = Σ over built items of  capex / life
operatingCost  = Σ over days d of  weight_d × ( fuel × E_D,d  +  start × S_d  +  0.08 × co2 × E_D,d )
K (annual cost) = capitalPerYear + operatingCost

acceptable = (investment ≤ budget)  AND  (no day has unserved energy)
RES share  = 1 − Σ w_d·E_D,d / Σ w_d·L_d            (information only)
```

Returns a `PlanResult` holding: the `Plan`, `annualCost`, `investment`, `acceptable`, `resShare`, yearly emissions, yearly unserved/curtailed energy, and the list of `DayResult`s (so the simulation screen can show any day without re-running).

One small method on `PlanResult` decides "which plan is better"; the optimizer and the results table both use it:

```
isBetterThan(other):
    acceptable beats not acceptable
    both acceptable     → lower annualCost wins
    both not acceptable → less unserved energy wins   (helps the heuristic move toward valid plans)
```

---

## 7. The optimizer (`optimizer`)

### 7.1 The search space

`SearchSpace` lists, for each site, its options: `null` (nothing) plus every catalog item whose type is in that site's `allowed`. The same catalog item may be used on several sites (guide §4).

Real sizes:
- scenario **a**: options per site `[2, 2, 4, 3, 2, 4]` → **384** plans
- scenario **b**: `[2, 2, 5, 3, 4, 3, 3, 5]` → **10,800** plans

Both finish in seconds with the exhaustive search. Hidden test scenarios may be much bigger, which is why the heuristic exists.

### 7.2 `Optimizer` and `SearchListener` (two small interfaces)

```java
interface Optimizer      { TopPlans run(Scenario s, int threadCount, SearchListener listener);  void stop(); }
interface SearchListener { void onProgress(long plansChecked, double bestCostSoFar); }
```

`ExhaustiveSearch` and `HeuristicSearch` both implement `Optimizer`, so the GUI treats them the same way: the user picks a method from a drop-down, the GUI creates that object and calls `run`. That's the classic interface/polymorphism example for the oral exam.

The two searches share a lot: starting and joining the threads, evaluating a plan and putting it in `TopPlans`, counting plans, reporting progress, and stopping. That shared code lives once in the **abstract class `BaseSearch`**, which implements `Optimizer`. Each search `extends BaseSearch` and only fills in `createWorker(threadIndex, threadCount)`, which is the job one thread does. So the hierarchy is:

```
Optimizer (interface)  ◀── implements ──  BaseSearch (abstract)  ◀── extends ──  ExhaustiveSearch
                                                                  ◀── extends ──  HeuristicSearch
```

`stop()` sets a `volatile boolean stopRequested`; the search loop checks it and returns what it has found so far. (`volatile` = "make sure the other thread sees the change".)

### 7.3 `ExhaustiveSearch` — try everything, skip what can't fit the budget

A recursive method that decides one site at a time:

```
search(siteIndex, plan, investmentSoFar):
    if stopRequested: return
    if siteIndex == number of sites:            ← every site decided: a complete plan
        result = evaluator.evaluate(plan); topPlans.offer(result); report progress
        return
    for each option of this site:
        newInvestment = investmentSoFar + capex(option)
        if newInvestment > budget: skip          ← PRUNING: this branch can only get more expensive
        plan.setChoice(siteIndex, option)
        search(siteIndex + 1, plan, newInvestment)
    plan.setChoice(siteIndex, null)
```

Picture for 3 sites: it walks a tree; each level is one site; cutting a branch early skips **every** plan below it without simulating any of them. That's the "κλάδεμα" the spec asks for, and it guarantees the true optimum.

**With several threads** (the spec lets the user choose how many): every thread walks the same tree, which is cheap, but numbers the complete plans it reaches 0, 1, 2, … and **only simulates the ones where `planNumber % threadCount == myThreadIndex`**. Walking the tree costs almost nothing, and simulating is the expensive part, so this splits the real work evenly with one extra `if`.

### 7.4 `HeuristicSearch` — fast, for big scenarios

Local search (hill climbing):

```
current = empty plan
repeat:
    look at every "neighbour": change exactly ONE site to a different option (skip over-budget)
    evaluate each neighbour; keep the best one
    if the best neighbour isBetterThan(current): current = best neighbour
    else: stop                                   ← no single change helps any more
```

Hill climbing can get stuck on a plan where no *single* change helps, even though a better plan exists. The usual fix is to climb several times from different starting points and keep the best. We do **10 climbs** (`HeuristicSearch.CLIMBS`): climb 0 starts from the empty plan, and climbs 1–9 start from random plans that fit the budget.

The climbs are shared between threads: thread k does climbs k, k + threadCount, k + 2·threadCount, …. Climb number c always uses `new Random(42 + c)`, so **the result is the same for any number of threads and on every run**.

Results: on scenario a it simulates 220 plans (exhaustive: 348) and on b 312 plans (exhaustive: 7,524). Both times it finds the same optimal cost as the exhaustive search, which `SearchTest` checks.

### 7.5 `TopPlans`

A list that keeps at most 10 acceptable `PlanResult`s sorted by cost. `offer(result)`: insert in the right position, drop the 11th. The results table shows exactly this list.

It is the **only object shared between search threads**, so `offer` is marked `synchronized`, which means only one thread at a time can be inside it. Everything else is safe without locks: `PlanEvaluator`, `DaySimulator` and `Controller` keep no shared state (each call creates its own `BatteryState`s), and each thread works on its own copy of `Plan`.

### 7.6 Running without freezing the GUI

The spec requires the search to run **outside the GUI thread**. The pattern:

```
GUI button "Start" ──▶ new Thread( () -> optimizer.run(scenario, threadCount, listener) ).start()
                          └─ inside run(): starts threadCount worker threads, waits for all (join)
listener.onProgress(...) ──▶ Platform.runLater( update progress bar + chart )
GUI button "Stop"  ──▶ optimizer.stop()
when run() returns ──▶ Platform.runLater( fill results table )
```

So there are two levels: one background thread so the window never freezes, and inside it the `threadCount` workers that share the search. Only the GUI code touches `Platform.runLater`; the optimizer itself still knows nothing about JavaFX. `SearchTest` also checks that 1 thread and 4 threads find the same best cost.

---

## 8. Files: loading, validation, saving (`actions`, spec A.2)

### 8.1 Where the `medialab/` folder lives

The spec says all files live in a folder called `medialab` with `scenarios/` and `results/` inside. The app finds it through **one constant** (e.g. `AppState.MEDIALAB_DIR`). See open decision 1 at the end.

### 8.2 Loading a scenario

```
ScenarioLoader.load(folder):
    island  = Loader.loadMap(folder/island.json)           ← syntax + field types
    catalog = UnitsLoader.loadUnits(folder/catalog.json)
    days    = DaysLoader.load(folder/days/)                 ← weights.json, then each CSV
    scenario = new Scenario(island, catalog, days)
    errors = ScenarioValidator.check(scenario)              ← the rules (guide §7)
    if errors not empty: throw ScenarioException(errors)    ← GUI shows them in a popup
    return scenario
```

Two kinds of errors:
- **Reading errors** (missing file, broken JSON, missing field, a word where a number should be): we can't continue reading that file, so the loader stops and reports *which file and which element*.
- **Rule errors** (unit on the sea, two things in one cell, weights not summing to 365, `soc_min ≥ soc_max`…): the validator collects **all** of them in a list, so the user sees everything at once.

`ValidationError` holds `file`, `element` (an id or a CSV line), `x, y` (or −1 if not a map cell) and `message`. The x/y is what lets the **editor** paint invalid cells red (spec A.3: "invalid items are marked on the map") — the editor simply re-runs `ScenarioValidator.check` after every change.

The validator is a list of small methods, one per guide rule: `checkMapShape`, `checkCoordinates`, `checkPlacementRules`, `checkExactlyOneDiesel`, `checkSitesAllowed`, `checkValueRanges`, `checkCatalog`, `checkDays`, `checkWeights`. Each is testable by breaking one field of a valid scenario (guide §9 tip).

### 8.3 Saving

| What | Where | Format (ours to define, spec A.2) |
|---|---|---|
| Editor changes | `scenarios/<id>/island.json` | same as the input format (`ScenarioWriter`) |
| A plan | `results/<scenario>_<name>.plan.json` | `{"scenario":"a","build":[{"site":"s1","item":"w150"},{"site":"s3","item":"b300"}]}` — only built sites listed |
| Optimizer results | `results/<scenario>_<method>.results.json` | method, plans checked, and the top-10 list (cost, investment, RES share, build list) |
| CSV export | user-chosen file | `rank,annual_cost,investment,res_share,acceptable,plan` with `plan` like `s1=w150;s3=b300` |

Loading a plan checks that each site id and item id exist in the current scenario and the item's type is allowed there; otherwise → error popup ("plan incompatible with island", spec A.3).

---

## 9. Where the GUI attaches (spec A.3)

### 9.1 `AppState` — the program's memory

The spec says "all operations run on the information in the program's memory". That memory is one object:

```
AppState
  Scenario   scenario          the open scenario (null before loading)
  Plan       plan              the plan the user is building on the map
  PlanResult currentResult     evaluation of that plan (for the summary panel)
  TopPlans   lastTopPlans      last optimizer output (for the results table)
  boolean    unsavedChanges    for the "save before exit?" question
```

Every screen reads from and writes to this one object. Nothing else is global.

### 9.2 Feature → logic call

| GUI feature (spec A.3) | Calls | Gets back |
|---|---|---|
| Startup: list scenarios & saved plans | list folders in `medialab/scenarios/`, files in `medialab/results/` | names |
| Menu: load scenario | `ScenarioLoader.load(folder)` | `Scenario` or error list → popup |
| Map drawing | `scenario.getIsland()` | terrain, units, sites |
| Placing / removing on the map | `Placements` → `appState.plan.setChoice(i, item)` | — |
| **Summary panel** (name, budget vs investment, annual cost, RES share, acceptable?) | `PlanEvaluator.evaluate(scenario, plan)` after every change | `PlanResult` |
| Editor: change terrain, move/delete units & sites, edit parameters, budget | changes `Island` directly, then `ScenarioValidator.check` | errors with x,y → red cells |
| Simulation screen: pick plan + day, play/pause/step | `DaySimulator.simulate(...)` **once** | `DayResult` with 24 `HourResult`s |
| Optimization screen: method, number of threads, progress, chart, stop | `Optimizer.run` on a background thread + `SearchListener` | `TopPlans` |
| Results table: top 10, open in map / in simulation | reads `appState.lastTopPlans` | `PlanResult` → its `Plan` |
| Menu: save/load plan, export CSV | `PlanStore` | — |
| Exit with unsaved changes | checks `appState.unsavedChanges` | confirm dialog |

**A simplification worth noticing:** the simulation screen does **not** simulate live. It runs the whole day instantly, gets 24 `HourResult`s, and the play/pause/step buttons just move an index from 0 to 23 with a JavaFX `Timeline`. All the animation logic is "show hour `i`". The charts (demand, production per source, battery level) are just these 24 numbers drawn as lines.

---

## 10. Testing (`tests`)

The spec only allows the Java standard library, JavaFX and one JSON library, so **no JUnit**. Instead:

```java
// tests/Check.java — the whole "framework"
static void equal(String name, double expected, double actual) {
    if (Math.abs(expected - actual) < 1e-6) { passed++; System.out.println("PASS " + name); }
    else { failed++; System.out.println("FAIL " + name + ": expected " + expected + " got " + actual); }
}
```

`TestRunner.main` calls each test class; each test builds a tiny input by hand, calls one method, and checks the number.

| Test class | Checks |
|---|---|
| `ProductionTest` | PV formula; wind at each of the 4 speed ranges; mountain ×1.15; demand formula (guide example: 0.35 × 0.80 × 1000 = 280) |
| `BatteryStateTest` | starting level and its clamping, charge with efficiency, discharge, the pmax / socMin / socMax limits |
| `ControllerTest` | the 5 worked examples of §6.3, plus two batteries used in site order, plus the energy balance holds in every case |
| `DaySimulatorTest` | diesel start counting (hour 0 counts), batteries reset each day |
| `PlanEvaluatorTest` | cost K by hand on `tests/data/tiny/`, over-budget → not acceptable, blackout → not acceptable |
| `SearchTest` | exhaustive finds the hand-computed best on `tiny`; heuristic == exhaustive cost on scenarios a and b |
| `ValidatorTest` | one test per rule: copy a valid scenario, break one field, expect exactly that error |
| `LoaderTest` | scenarios a and b load with no errors and the expected counts |

Running them: one extra VS Code launch configuration ("Run tests") with `mainClass: tests.TestRunner`, or from a terminal.

---

## 11. Changes to the existing code

Small, and each one is needed for a feature above:

| Where | Change | Why |
|---|---|---|
| `Placements` | stop greying out a catalog item once it's placed | guide §4: the same item can be built on several sites |
| `Placements` | add `toPlan()` / `loadPlan(plan)` | the bridge between the map clicks and the logic |
| `Loader` | read diesel and load fields into `DieselUnit` / `LoadUnit`; clearer error messages naming the element | simulation needs them; guide §7 wants file + element in errors |
| `UnitsLoader` | read `soc_min`, `soc_max` | battery rules |
| `models/Diesel.java` | delete (replaced by `DieselUnit`) | the diesel isn't a catalog item |
| `Main.java` line 121 | `"Name:" + getBudget()` → `getName()` | bug |
| `Main.java` | window title → **"MediaLab Energy Island"** | spec A.3 says so explicitly |
| `Tiles`, `InventoryTiles` | later: move from `models` to a `ui` package | they use JavaFX; `models` should be data only |

---

## 12. Build order

Each step is small, comes with its tests, and is reviewed before the next one starts.

| Step | Builds | Ends with |
|---|---|---|
| 1 | `DieselUnit`, `LoadUnit`, `Battery` fields, `Day`, `Scenario`, `DaysLoader`, `ScenarioLoader` | scenarios a and b load fully into memory |
| 2 | `Production` | the formulas, tested by hand |
| 3 | `BatteryState`, `HourResult`, `Controller` | the 4 rules, tested with the worked examples |
| 4 | `DayResult`, `DaySimulator`, `Plan`, `PlanResult`, `PlanEvaluator` | the annual cost of any plan |
| 5 | `SearchSpace`, `TopPlans`, `ExhaustiveSearch` | the optimal plan for a and b |
| 6 | `HeuristicSearch` | same cost as step 5 on a and b |
| 7 | `ScenarioValidator`, `ValidationError` | the 11 checks |
| 8 | `PlanStore`, `ScenarioWriter`, `AppState` | saving and loading |
| 9+ | GUI screens (section 9) | spec A.3 |

**Status: steps 1–6 are done.** 124 test checks pass. Optimal annual costs: scenario a **€295,845.70** (`s1=w150, s2=w150, s4=pv100, s5=b300, s6=pv200`), scenario b **€950,820.48** (`s1=w250, s2=w250, s5=pv300, s7=pv300, s8=pv300`). An independent Python script written straight from the guide's formulas got the same two numbers.

Steps 1–6 are the logic (spec A.1, 40%). Steps 7–8 are A.2. Javadoc goes on the public methods of the `simulation` package as we write them (spec A.4 asks for at least one fully documented class).

---

## 13. Open decisions

1. ~~Where `medialab/` lives~~ **Decided:** it is in the repo root, and both launch configurations run with the repo folder as the working directory, so `new File("medialab/...")` works.
2. ~~Heuristic details~~ **Decided:** hill climbing with 10 climbs (see 7.4). It matches the optimum on a and b.
3. **Who does what.** The report must state how the work was split between the two members — worth deciding before step 1.
