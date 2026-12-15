package optimizer;

import java.util.ArrayList;
import java.util.Random;

import models.Item;
import models.Plan;
import simulation.PlanResult;

/**
 * Heuristic search (ευρετική αναζήτηση) for scenarios too big for the
 * exhaustive search. It is fast but does not guarantee the very best plan.
 *
 * <p><b>The idea: hill climbing (local search).</b></p>
 * <pre>
 *   start from some plan
 *   repeat:
 *       look at every "neighbour": the plans that differ in exactly ONE site
 *       if the best neighbour is better than the current plan → move to it
 *       otherwise → stop (no single change helps any more)
 * </pre>
 *
 * <p><b>Several climbs.</b> A climber can get stuck on a plan where no single
 * change helps, although a better plan exists elsewhere. So we climb
 * {@link #CLIMBS} times from different starting plans and keep the best:
 * climb 0 starts from the empty plan, the others from random plans.</p>
 *
 * <p><b>Threads.</b> The climbs are shared between the threads: thread k does
 * climbs k, k + threadCount, k + 2·threadCount, .... Each climb uses its own
 * random generator seeded with its climb number, so the result is the same
 * whatever the number of threads, and the same every time you run it.</p>
 */
public class HeuristicSearch extends BaseSearch {
    /** How many climbs from different starting plans. */
    public static final int CLIMBS = 10;

    /** Base seed for the random starting plans (fixed, so results repeat). */
    public static final long SEED = 42;

    @Override
    protected Runnable createWorker(int threadIndex, int threadCount) {
        return new Climber(threadIndex, threadCount);
    }

    /** The job of one thread: its share of the climbs. */
    private class Climber implements Runnable {
        private int threadIndex;
        private int threadCount;

        Climber(int threadIndex, int threadCount) {
            this.threadIndex = threadIndex;
            this.threadCount = threadCount;
        }

        @Override
        public void run() {
            for (int climb = threadIndex; climb < CLIMBS; climb = climb + threadCount) {
                if (stopRequested) {
                    return;
                }
                Plan start;
                if (climb == 0) {
                    start = new Plan(space.getSiteCount());   // empty plan
                } else {
                    start = randomPlan(new Random(SEED + climb));
                }
                climbFrom(start);
            }
        }
    }

    /**
     * One hill climb. Every plan it evaluates also goes to the top-10 list
     * (inside evaluateAndRecord), so the table fills with good plans found
     * along the way.
     *
     * @param start the starting plan
     */
    private void climbFrom(Plan start) {
        PlanResult current = evaluateAndRecord(start);
        while (!stopRequested) {
            PlanResult bestNeighbour = findBestNeighbour(current.getPlan());
            if (bestNeighbour == null || !bestNeighbour.isBetterThan(current)) {
                return;   // stuck: no neighbour is better
            }
            current = bestNeighbour;   // take the step
        }
    }

    /**
     * Evaluates every plan that differs from the given one in exactly one site
     * (and fits in the budget), and returns the best of them.
     *
     * @param plan the current plan
     * @return the best neighbour, or null if there is none within budget
     */
    private PlanResult findBestNeighbour(Plan plan) {
        PlanResult best = null;
        for (int site = 0; site < plan.getSiteCount(); site++) {
            for (Item option : space.getOptions(site)) {
                if (stopRequested) {
                    return best;
                }
                // Same as what is already there? Not a change, skip.
                // (== compares objects: catalog items are shared, so the same
                //  item is the very same object.)
                if (option == plan.getChoice(site)) {
                    continue;
                }
                Plan neighbour = plan.copy();
                neighbour.setChoice(site, option);
                if (neighbour.getInvestment() > budget) {
                    continue;   // never simulate plans we can't afford
                }
                PlanResult result = evaluateAndRecord(neighbour);
                if (best == null || result.isBetterThan(best)) {
                    best = result;
                }
            }
        }
        return best;
    }

    /**
     * Builds a random starting plan that fits in the budget: for each site pick
     * a random option; if it would exceed the budget, build nothing there.
     *
     * @param random the random number generator to use
     * @return the plan
     */
    private Plan randomPlan(Random random) {
        Plan plan = new Plan(space.getSiteCount());
        double investment = 0;
        for (int site = 0; site < plan.getSiteCount(); site++) {
            ArrayList<Item> options = space.getOptions(site);
            // random.nextInt(n) gives a whole number from 0 to n − 1.
            Item option = options.get(random.nextInt(options.size()));
            if (option != null && investment + option.getCapex() <= budget) {
                plan.setChoice(site, option);
                investment = investment + option.getCapex();
            }
        }
        return plan;
    }
}
