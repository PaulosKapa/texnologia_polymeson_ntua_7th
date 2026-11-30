package tests;

/**
 * A tiny replacement for a unit-testing library (the spec allows no extra
 * libraries). Each method compares what we expected with what the code gave,
 * prints PASS or FAIL, and counts the results.
 */
public class Check {
    /** Two decimals are "equal" if they differ by less than this. */
    public static final double TOLERANCE = 1e-6;

    private static int passed = 0;
    private static int failed = 0;

    /**
     * Checks that two numbers are equal (up to TOLERANCE).
     *
     * @param name     what is being checked, shown in the output
     * @param expected the value we calculated by hand
     * @param actual   the value the code returned
     */
    public static void equal(String name, double expected, double actual) {
        equalWithin(name, expected, actual, TOLERANCE);
    }

    /**
     * Checks that two numbers are equal up to a given tolerance.
     *
     * @param name      what is being checked
     * @param expected  the expected value
     * @param actual    the value the code returned
     * @param tolerance the largest difference still counted as equal
     */
    public static void equalWithin(String name, double expected, double actual, double tolerance) {
        if (Math.abs(expected - actual) <= tolerance) {
            pass(name);
        } else {
            fail(name, "expected " + expected + " but got " + actual);
        }
    }

    /**
     * Checks that a condition is true.
     *
     * @param name      what is being checked
     * @param condition the condition
     */
    public static void isTrue(String name, boolean condition) {
        if (condition) {
            pass(name);
        } else {
            fail(name, "condition was false");
        }
    }

    /** Prints a section title, to group the output. */
    public static void section(String title) {
        System.out.println();
        System.out.println("== " + title + " ==");
    }

    /** @return how many checks failed so far */
    public static int getFailed() {
        return failed;
    }

    /** Prints the final count of passed and failed checks. */
    public static void printSummary() {
        System.out.println();
        System.out.println("PASSED: " + passed + "   FAILED: " + failed);
    }

    private static void pass(String name) {
        passed++;
        System.out.println("  PASS  " + name);
    }

    private static void fail(String name, String reason) {
        failed++;
        System.out.println("  FAIL  " + name + "  ->  " + reason);
    }
}
