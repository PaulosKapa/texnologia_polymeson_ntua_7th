package tests;

import java.io.File;

import actions.ScenarioLoader;
import models.Scenario;
import optimizer.ExhaustiveSearch;
import optimizer.HeuristicSearch;
import optimizer.Optimizer;
import optimizer.SearchListener;
import optimizer.TopPlans;

/** Tests both optimizers. */
public class SearchTest {

    public static void run() throws Exception {
        Check.section("Search");

        // ---- Tiny: the answer is known (see PlanEvaluatorTest) ----
        Scenario tiny = ScenarioLoader.load(new File("tests/data/tiny"));
        ExhaustiveSearch tinySearch = new ExhaustiveSearch();
        TopPlans tinyTop = tinySearch.run(tiny, 1, null);
        Check.equal("tiny: best cost is pv50's 143,620", 143620, tinyTop.getBestCost());
        // Options: nothing, pv50, pv100. pv100 is over budget → pruned, never simulated.
        Check.equal("tiny: only 2 plans simulated (pv100 pruned)", 2, tinySearch.getPlansChecked());
        Check.equal("tiny: 2 acceptable plans kept", 2, tinyTop.getResults().size());

        // ---- Scenarios a and b ----
        for (String id : new String[] {"a", "b"}) {
            Scenario scenario = ScenarioLoader.load(new File("medialab/scenarios/" + id));

            ExhaustiveSearch oneThread = new ExhaustiveSearch();
            double best = oneThread.run(scenario, 1, null).getBestCost();
            long checked = oneThread.getPlansChecked();
            System.out.printf("        (scenario %s: best annual cost %.2f €, %d plans simulated)%n",
                    id, best, checked);

            ExhaustiveSearch fourThreads = new ExhaustiveSearch();
            TopPlans fourTop = fourThreads.run(scenario, 4, null);
            Check.equal(id + ": 4 threads find the same best cost", best, fourTop.getBestCost());
            Check.equal(id + ": 4 threads simulate the same number of plans", checked,
                    fourThreads.getPlansChecked());
            Check.isTrue(id + ": top list has at most 10 plans", fourTop.getResults().size() <= 10);
            Check.isTrue(id + ": top list is sorted cheapest first", isSorted(fourTop));

            // The guide asks: the heuristic must find the same cost (within 1 €).
            HeuristicSearch heuristic = new HeuristicSearch();
            double heuristicBest = heuristic.run(scenario, 1, null).getBestCost();
            Check.equalWithin(id + ": heuristic (1 thread) finds the optimum", best, heuristicBest, 1.0);
            double heuristicBest3 = new HeuristicSearch().run(scenario, 3, null).getBestCost();
            Check.equalWithin(id + ": heuristic (3 threads) finds the optimum", best, heuristicBest3, 1.0);
            System.out.printf("        (heuristic simulated %d plans instead of %d)%n",
                    heuristic.getPlansChecked(), checked);
        }

        // ---- stop() ends a search early ----
        Scenario b = ScenarioLoader.load(new File("medialab/scenarios/b"));
        ExhaustiveSearch stoppable = new ExhaustiveSearch();
        stoppable.run(b, 1, new StopAtFirstReport(stoppable));
        Check.isTrue("stop: search ended early (" + stoppable.getPlansChecked() + " plans)",
                stoppable.getPlansChecked() < 1000);
    }

    /** True if every kept result costs no more than the next one. */
    private static boolean isSorted(TopPlans top) {
        for (int i = 0; i + 1 < top.getResults().size(); i++) {
            if (top.getResults().get(i).getAnnualCost() > top.getResults().get(i + 1).getAnnualCost()) {
                return false;
            }
        }
        return true;
    }

    /** A listener that asks the search to stop the first time it hears from it. */
    private static class StopAtFirstReport implements SearchListener {
        private Optimizer optimizer;

        StopAtFirstReport(Optimizer optimizer) {
            this.optimizer = optimizer;
        }

        @Override
        public void onProgress(long plansChecked, double bestCostSoFar) {
            optimizer.stop();
        }
    }
}
