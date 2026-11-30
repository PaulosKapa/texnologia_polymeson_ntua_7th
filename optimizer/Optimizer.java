package optimizer;

import models.Scenario;

/**
 * A design optimizer (βελτιστοποιητής): searches for the cheapest acceptable plan.
 *
 * <p>There are two implementations, {@link ExhaustiveSearch} and
 * {@link HeuristicSearch}. Because both implement this interface, the GUI can
 * treat them the same way: it holds a variable of type {@code Optimizer},
 * puts whichever one the user picked in it, and calls {@code run}.</p>
 */
public interface Optimizer {
    /**
     * Runs the search. It blocks until the search finishes or {@link #stop()}
     * is called, so the GUI must call it from a background thread.
     *
     * @param scenario    the scenario to optimise
     * @param threadCount how many threads share the work (1 or more)
     * @param listener    receives progress updates (may be null)
     * @return the best acceptable plans found (at most 10)
     */
    TopPlans run(Scenario scenario, int threadCount, SearchListener listener);

    /**
     * Asks a running search to finish early. {@link #run} then returns the
     * best plans found so far.
     */
    void stop();
}
