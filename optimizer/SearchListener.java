package optimizer;

/**
 * Something that wants to hear how a search is going, e.g. the GUI's
 * progress bar and "best cost vs plans checked" chart.
 *
 * <p>An interface only lists a method; whoever wants progress updates writes
 * a class with that method and gives an object of it to
 * {@link Optimizer#run}. The optimizer then calls it every now and then.</p>
 *
 * <p><b>Careful:</b> it is called from the search threads, not from the
 * JavaFX thread. A GUI implementation must wrap screen updates in
 * {@code Platform.runLater(...)}.</p>
 */
public interface SearchListener {
    /**
     * Called regularly during a search, and once at the end.
     *
     * @param plansChecked  how many plans have been simulated so far
     * @param bestCostSoFar annual cost of the best acceptable plan so far,
     *                      or Double.POSITIVE_INFINITY if none was found yet
     */
    void onProgress(long plansChecked, double bestCostSoFar);
}
