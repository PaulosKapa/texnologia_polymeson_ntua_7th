package demo;

import java.io.File;
import java.util.ArrayList;

import actions.ScenarioLoader;
import models.Day;
import models.DieselUnit;
import models.Item;
import models.LoadUnit;
import models.Plan;
import models.Scenario;
import models.Site;
import optimizer.ExhaustiveSearch;
import optimizer.HeuristicSearch;
import optimizer.SearchListener;
import optimizer.TopPlans;
import simulation.DayResult;
import simulation.HourResult;
import simulation.PlanEvaluator;
import simulation.PlanResult;

/**
 * A console demo of the logic, without the GUI. It walks through the whole
 * chain: load a scenario → evaluate a plan → optimise → show the best plan
 * day by day and hour by hour.
 *
 * <p>Usage (working directory = the repository folder):</p>
 * <pre>
 *   java demo.LogicDemo              → scenario a, first day
 *   java demo.LogicDemo b            → scenario b, first day
 *   java demo.LogicDemo b summer_peak.csv  → scenario b, the hourly table of that day
 * </pre>
 */
public class LogicDemo {

    public static void main(String[] args) throws Exception {
        String scenarioId = "a";
        if (args.length >= 1) {
            scenarioId = args[0];
        }

        // ---------------------------------------------------------------
        // 1. Load the scenario
        // ---------------------------------------------------------------
        title("1. Loading medialab/scenarios/" + scenarioId);
        Scenario scenario = ScenarioLoader.load(new File("medialab/scenarios/" + scenarioId));
        printScenario(scenario);

        // ---------------------------------------------------------------
        // 2. Evaluate the plan "build nothing" (today's island: diesel only)
        // ---------------------------------------------------------------
        title("2. Evaluating the empty plan (diesel only, like today)");
        PlanEvaluator evaluator = new PlanEvaluator(scenario);
        PlanResult today = evaluator.evaluate(new Plan(scenario.getIsland().getSites().size()));
        printResultSummary(scenario, today);

        // ---------------------------------------------------------------
        // 3. Exhaustive search
        // ---------------------------------------------------------------
        title("3. Exhaustive search (4 threads)");
        ExhaustiveSearch exhaustive = new ExhaustiveSearch();
        long startTime = System.currentTimeMillis();
        TopPlans top = exhaustive.run(scenario, 4, new PrintProgress());
        long exhaustiveMillis = System.currentTimeMillis() - startTime;
        System.out.printf("Done: %d plans simulated in %d ms%n%n",
                exhaustive.getPlansChecked(), exhaustiveMillis);
        printTopPlans(scenario, top);

        // ---------------------------------------------------------------
        // 4. Heuristic search, for comparison
        // ---------------------------------------------------------------
        title("4. Heuristic search (1 thread)");
        HeuristicSearch heuristic = new HeuristicSearch();
        startTime = System.currentTimeMillis();
        TopPlans heuristicTop = heuristic.run(scenario, 1, null);
        long heuristicMillis = System.currentTimeMillis() - startTime;
        System.out.printf("Best cost found: %s   (%d plans simulated in %d ms)%n",
                euros(heuristicTop.getBestCost()), heuristic.getPlansChecked(), heuristicMillis);
        System.out.printf("Exhaustive best: %s   → %s%n",
                euros(top.getBestCost()),
                Math.abs(heuristicTop.getBestCost() - top.getBestCost()) <= 1 ? "same cost" : "DIFFERENT");

        PlanResult best = top.getBest();
        if (best == null) {
            System.out.println("\nNo acceptable plan exists in this scenario.");
            return;
        }

        // ---------------------------------------------------------------
        // 5. The best plan, day by day
        // ---------------------------------------------------------------
        title("5. The best plan: " + best.getPlan().describe(scenario.getIsland().getSites()));
        printResultSummary(scenario, best);
        System.out.println();
        printDays(best);

        // ---------------------------------------------------------------
        // 6. One day of the best plan, hour by hour
        // ---------------------------------------------------------------
        DayResult chosenDay = best.getDayResults().get(0);
        if (args.length >= 2) {
            for (DayResult dayResult : best.getDayResults()) {
                if (dayResult.getDay().getName().equals(args[1])) {
                    chosenDay = dayResult;
                }
            }
        }
        title("6. Hour by hour: " + chosenDay.getDay().getName() + " (best plan)");
        printHours(chosenDay);
    }

    // =================================================================
    // Printing helpers
    // =================================================================

    /** Prints a section title. */
    private static void title(String text) {
        System.out.println();
        System.out.println("=".repeat(78));
        System.out.println(text);
        System.out.println("=".repeat(78));
    }

    /** Prints what was loaded: island, diesel, loads, sites, catalog, days. */
    private static void printScenario(Scenario scenario) {
        DieselUnit diesel = scenario.getIsland().getDiesel();
        System.out.printf("Island: %s   (%d x %d)   budget %s%n",
                scenario.getIsland().getName(), scenario.getIsland().getWidth(),
                scenario.getIsland().getHeight(), euros(scenario.getIsland().getBudget()));
        System.out.printf("Diesel %s: %.0f-%.0f kW, fuel %.2f €/kWh, %.2f kg CO2/kWh, start %.0f €%n",
                diesel.getId(), diesel.getPmin(), diesel.getPmax(), diesel.getFuel(),
                diesel.getCo2(), diesel.getStart());
        for (LoadUnit load : scenario.getIsland().getLoads()) {
            System.out.printf("Load %s: %s × %.2f%n", load.getId(), load.getCategory(), load.getScale());
        }
        System.out.print("Sites:");
        for (Site site : scenario.getIsland().getSites()) {
            char terrain = scenario.getIsland().getTerrain(site.getX(), site.getY());
            System.out.printf("  %s%s%s", site.getId(), site.getAllowed(), terrain == '^' ? "(mountain)" : "");
        }
        System.out.println();
        System.out.print("Catalog:");
        for (Item item : scenario.getCatalog()) {
            System.out.printf("  %s (%s %.0f, %s)", item.getId(), item.getType(), item.getSize(),
                    euros(item.getCapex()));
        }
        System.out.println();
        System.out.print("Days:");
        for (Day day : scenario.getDays()) {
            System.out.printf("  %s×%d", day.getName(), day.getWeight());
        }
        System.out.println();
    }

    /** Prints the yearly numbers of one evaluated plan. */
    private static void printResultSummary(Scenario scenario, PlanResult result) {
        System.out.printf("Annual cost K:  %s   (capital %s + operating %s)%n",
                euros(result.getAnnualCost()), euros(result.getCapitalCost()),
                euros(result.getOperatingCost()));
        System.out.printf("Investment:     %s of %s budget%n",
                euros(result.getInvestment()), euros(scenario.getIsland().getBudget()));
        System.out.printf("RES share:      %.1f %%%n", result.getResShare() * 100);
        System.out.printf("CO2:            %,.0f kg/year%n", result.getEmissionsKg());
        System.out.printf("Curtailed:      %,.0f kWh/year%n", result.getCurtailedEnergy());
        System.out.printf("Unserved:       %,.0f kWh/year%n", result.getUnservedEnergy());
        String verdict = "YES";
        if (!result.isAcceptable()) {
            verdict = "NO —";
            if (!result.isWithinBudget()) {
                verdict = verdict + " over budget";
            }
            if (result.hasBlackout()) {
                verdict = verdict + " blackout on some day";
            }
        }
        System.out.println("Acceptable:     " + verdict);
    }

    /** Prints the top-10 table. */
    private static void printTopPlans(Scenario scenario, TopPlans top) {
        System.out.printf("%-4s %14s %12s %6s  %s%n", "#", "annual cost", "investment", "RES", "plan");
        ArrayList<PlanResult> results = top.getResults();
        for (int i = 0; i < results.size(); i++) {
            PlanResult r = results.get(i);
            System.out.printf("%-4d %14s %12s %5.1f%%  %s%n", i + 1, euros(r.getAnnualCost()),
                    euros(r.getInvestment()), r.getResShare() * 100,
                    r.getPlan().describe(scenario.getIsland().getSites()));
        }
    }

    /** Prints one line per representative day. */
    private static void printDays(PlanResult result) {
        System.out.printf("%-16s %6s %12s %7s %12s %10s%n",
                "day", "weight", "diesel kWh", "starts", "curtail kWh", "unserved");
        for (DayResult day : result.getDayResults()) {
            System.out.printf("%-16s %6d %12.0f %7d %12.0f %10.0f%n",
                    day.getDay().getName(), day.getDay().getWeight(), day.getDieselEnergy(),
                    day.getDieselStarts(), day.getCurtailed(), day.getUnserved());
        }
    }

    /** Prints the 24 hours of one day: where the energy came from and went. */
    private static void printHours(DayResult day) {
        System.out.printf("%4s %7s %6s %6s %7s %7s %7s %7s %7s %8s%n",
                "hour", "demand", "PV", "wind", "diesel", "batt+", "batt-", "curtail", "unserv", "battery");
        System.out.printf("%4s %7s %6s %6s %7s %7s %7s %7s %7s %8s%n",
                "", "", "", "", "", "(given)", "(taken)", "", "", "level");
        for (int hour = 0; hour < day.getHours().size(); hour++) {
            HourResult h = day.getHours().get(hour);
            System.out.printf("%4d %7.0f %6.0f %6.0f %7.0f %7.0f %7.0f %7.0f %7.0f %8.0f%n",
                    hour, h.getDemand(), h.getPv(), h.getWind(), h.getDiesel(),
                    h.getDischarged(), h.getCharged(), h.getCurtailed(), h.getUnserved(),
                    h.getBatteryLevel());
        }
        System.out.println("(all values in kWh; batt+ = battery gives to the grid, batt- = battery charges)");
    }

    /** Formats a money amount like "295,845.70 €". */
    private static String euros(double amount) {
        if (Double.isInfinite(amount)) {
            return "none";
        }
        return String.format("%,.2f €", amount);
    }

    /** Prints a progress line each time the search reports. */
    private static class PrintProgress implements SearchListener {
        @Override
        public void onProgress(long plansChecked, double bestCostSoFar) {
            System.out.printf("  ... %6d plans checked, best so far: %s%n", plansChecked, euros(bestCostSoFar));
        }
    }
}
