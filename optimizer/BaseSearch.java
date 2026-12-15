package optimizer;

import java.util.ArrayList;

import models.Plan;
import models.Scenario;
import simulation.PlanEvaluator;
import simulation.PlanResult;

/**
 * The parts that both searches share: starting the threads, evaluating and
 * counting plans, reporting progress, and stopping.
 *
 * <p>It is {@code abstract}: it cannot be used on its own, because it does not
 * say <i>how</i> to search. Each subclass ({@link ExhaustiveSearch},
 * {@link HeuristicSearch}) fills that in by implementing {@link #createWorker}:
 * the job one thread does.</p>
 *
 * <pre>
 *   run()
 *    ├─ prepare: evaluator, search space, empty TopPlans
 *    ├─ start threadCount threads, each running createWorker(i, threadCount)
 *    ├─ wait for all of them to finish (join)
 *    └─ return the TopPlans
 * </pre>
 */
public abstract class BaseSearch implements Optimizer {
    /** Report progress to the listener every this many evaluated plans. */
    private static final int REPORT_EVERY = 100;

    // Set at the start of every run() and used by the workers.
    protected SearchSpace space;
    protected PlanEvaluator evaluator;
    protected TopPlans topPlans;
    protected double budget;

    private SearchListener listener;
    private long plansChecked;

    /**
     * Set to true by stop(). "volatile" makes sure that when the GUI thread
     * changes it, the search threads see the new value immediately.
     */
    protected volatile boolean stopRequested;

    /**
     * The job of one thread. Each subclass decides what that is.
     *
     * @param threadIndex which thread this is: 0, 1, ..., threadCount − 1
     * @param threadCount how many threads share the work
     * @return the job, to be run by a Thread
     */
    protected abstract Runnable createWorker(int threadIndex, int threadCount);

    @Override
    public TopPlans run(Scenario scenario, int threadCount, SearchListener listener) {
        // ---- 1. Prepare everything the workers need ----
        this.space = new SearchSpace(scenario);
        this.evaluator = new PlanEvaluator(scenario);
        this.topPlans = new TopPlans();
        this.budget = scenario.getIsland().getBudget();
        this.listener = listener;
        this.plansChecked = 0;
        this.stopRequested = false;
        if (threadCount < 1) {
            threadCount = 1;
        }

        // ---- 2. Start the threads ----
        ArrayList<Thread> threads = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            Thread thread = new Thread(createWorker(i, threadCount));
            threads.add(thread);
            thread.start();   // the worker now runs in parallel with this code
        }

        // ---- 3. Wait until every thread has finished ----
        for (Thread thread : threads) {
            try {
                thread.join();   // "wait here until this thread is done"
            } catch (InterruptedException e) {
                // Someone interrupted us while waiting: treat it like stop().
                stopRequested = true;
            }
        }

        // ---- 4. One last progress report with the final numbers ----
        if (listener != null) {
            listener.onProgress(getPlansChecked(), topPlans.getBestCost());
        }
        return topPlans;
    }

    @Override
    public void stop() {
        stopRequested = true;
    }

    /** @return how many plans have been simulated so far in the current/last run */
    public synchronized long getPlansChecked() {
        return plansChecked;
    }

    /**
     * Evaluates a plan, offers the result to the top-10 list, counts it, and
     * reports progress every REPORT_EVERY plans. Workers call this for every
     * plan they simulate.
     *
     * @param plan the plan to evaluate
     * @return its result
     */
    protected PlanResult evaluateAndRecord(Plan plan) {
        PlanResult result = evaluator.evaluate(plan);
        topPlans.offer(result);

        // Several threads update the counter, so only one at a time may do it.
        // "synchronized (this)" = take turns on this object.
        long count;
        synchronized (this) {
            plansChecked = plansChecked + 1;
            count = plansChecked;
        }
        if (listener != null && count % REPORT_EVERY == 0) {
            listener.onProgress(count, topPlans.getBestCost());
        }
        return result;
    }
}
