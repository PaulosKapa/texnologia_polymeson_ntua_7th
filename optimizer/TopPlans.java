package optimizer;

import java.util.ArrayList;

import simulation.PlanResult;

/**
 * Keeps the best acceptable plans seen so far (at most 10), best first.
 * This is what the results table shows.
 *
 * <p>Several search threads put results in here at the same time. The word
 * {@code synchronized} on the methods means: only one thread at a time may be
 * inside any of them. Without it, two threads inserting at the same moment
 * could mix up the list.</p>
 */
public class TopPlans {
    /** How many plans the results table shows. */
    public static final int MAX_SIZE = 10;

    /** The kept results, sorted: best (cheapest) first. */
    private ArrayList<PlanResult> results = new ArrayList<>();

    /**
     * Offers a result. It is kept only if it is acceptable and among the 10 best.
     *
     * @param result an evaluated plan
     */
    public synchronized void offer(PlanResult result) {
        if (!result.isAcceptable()) {
            return;
        }
        // Find the first kept result that the new one beats, and insert before it.
        // If it beats none, position stays at the end of the list.
        int position = results.size();
        for (int i = 0; i < results.size(); i++) {
            if (result.isBetterThan(results.get(i))) {
                position = i;
                break;
            }
        }
        results.add(position, result);
        // Too many? Drop the worst one (the last).
        if (results.size() > MAX_SIZE) {
            results.remove(results.size() - 1);
        }
    }

    /**
     * @return the best result, or null if no acceptable plan was found
     */
    public synchronized PlanResult getBest() {
        if (results.isEmpty()) {
            return null;
        }
        return results.get(0);
    }

    /**
     * @return the annual cost of the best result, or
     *         Double.POSITIVE_INFINITY if there is none yet
     */
    public synchronized double getBestCost() {
        if (results.isEmpty()) {
            return Double.POSITIVE_INFINITY;
        }
        return results.get(0).getAnnualCost();
    }

    /**
     * @return a copy of the kept results, best first (a copy, so the caller
     *         can use it while the search keeps adding)
     */
    public synchronized ArrayList<PlanResult> getResults() {
        return new ArrayList<>(results);
    }
}
