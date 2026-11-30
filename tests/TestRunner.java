package tests;

/**
 * Runs all the tests and prints a summary.
 *
 * <p>Run it with the repository folder as the working directory, because
 * the tests load files from medialab/scenarios/ and tests/data/.</p>
 */
public class TestRunner {
    public static void main(String[] args) throws Exception {
        ProductionTest.run();
        BatteryStateTest.run();
        ControllerTest.run();
        LoaderTest.run();
        DaySimulatorTest.run();
        PlanEvaluatorTest.run();
        SearchTest.run();

        Check.printSummary();
        // Exit code 1 if anything failed, so a script could notice.
        if (Check.getFailed() > 0) {
            System.exit(1);
        }
    }
}
