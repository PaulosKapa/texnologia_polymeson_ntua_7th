package optimizer;

import models.Item;
import models.Plan;

/**
 * Exhaustive search with pruning (εξαντλητική αναζήτηση με κλάδεμα).
 * Tries every plan that fits in the budget, so it is guaranteed to find the
 * cheapest acceptable one.
 *
 * <p><b>How it walks through all plans.</b> It decides one site at a time,
 * with a recursive method. Picture a tree: level 0 chooses for site 0,
 * level 1 for site 1, and so on. Every path from the top to the bottom is one
 * complete plan.</p>
 * <pre>
 *                        site 0: nothing │ w150
 *                       ┌────────────────┴───────────┐
 *     site 1:     nothing │ w150               nothing │ w150
 *                   ...                          ...
 * </pre>
 *
 * <p><b>Pruning.</b> Prices are never negative, so the investment can only
 * grow as we go down the tree. If a partial plan already costs more than the
 * budget, every plan below it does too, so we skip that whole branch without
 * simulating any of it.</p>
 *
 * <p><b>Several threads.</b> Every thread walks the same tree (walking is
 * cheap) and numbers the complete plans it reaches 0, 1, 2, .... Thread k only
 * simulates (the expensive part) the plans whose number gives remainder k
 * when divided by threadCount. With 3 threads: thread 0 takes plans 0, 3, 6,
 * ...; thread 1 takes 1, 4, 7, ...; thread 2 takes 2, 5, 8, .... Together they
 * cover every plan exactly once.</p>
 */
public class ExhaustiveSearch extends BaseSearch {

    @Override
    protected Runnable createWorker(int threadIndex, int threadCount) {
        return new Worker(threadIndex, threadCount);
    }

    /**
     * The job of one thread. It is an "inner class": it lives inside
     * ExhaustiveSearch and can use its fields (space, budget, stopRequested,
     * evaluateAndRecord...) directly.
     */
    private class Worker implements Runnable {
        private int threadIndex;
        private int threadCount;
        /** The plan being built while walking the tree (each thread has its own). */
        private Plan plan;
        /** Number of complete plans reached so far (counted the same way in every thread). */
        private long planNumber = 0;

        Worker(int threadIndex, int threadCount) {
            this.threadIndex = threadIndex;
            this.threadCount = threadCount;
            this.plan = new Plan(space.getSiteCount());
        }

        @Override
        public void run() {
            // Start at the top of the tree: site 0, nothing spent yet.
            search(0, 0);
        }

        /**
         * Chooses an option for site siteIndex, then calls itself for the next site.
         *
         * @param siteIndex       the site to decide now
         * @param investmentSoFar capex of the choices already made for sites 0..siteIndex−1
         */
        private void search(int siteIndex, double investmentSoFar) {
            if (stopRequested) {
                return;
            }

            // All sites decided: "plan" is now a complete plan.
            if (siteIndex == plan.getSiteCount()) {
                if (planNumber % threadCount == threadIndex) {
                    evaluateAndRecord(plan);   // this thread's share
                }
                planNumber = planNumber + 1;
                return;
            }

            // Try every option for this site.
            for (Item option : space.getOptions(siteIndex)) {
                double price = 0;
                if (option != null) {
                    price = option.getCapex();
                }
                double newInvestment = investmentSoFar + price;

                if (newInvestment > budget) {
                    continue;   // PRUNING: skip this option and everything below it
                }

                plan.setChoice(siteIndex, option);
                search(siteIndex + 1, newInvestment);   // decide the remaining sites
            }
            // Clean up before going back up the tree.
            plan.setChoice(siteIndex, null);
        }
    }
}
