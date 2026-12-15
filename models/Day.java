package models;

import java.util.HashMap;

/**
 * One representative day (αντιπροσωπευτική ημέρα) = one CSV file in days/.
 *
 * <p>Instead of simulating all 365 days of the year, the scenario gives a few
 * typical days (e.g. winter, summer) and a weight for each: how many days of
 * the year it stands for. The weights add up to 365.</p>
 *
 * <p>For every hour 0..23 a day holds:</p>
 * <ul>
 *   <li>the solar factor (0..1),</li>
 *   <li>the wind speed at land level (m/s),</li>
 *   <li>one demand profile value per load category ("village", "hotel", ...).</li>
 * </ul>
 */
public class Day {
    /** Every day has exactly this many hours (one CSV row per hour). */
    public static final int HOURS = 24;

    /** The CSV file name, e.g. "winter.csv". Used as the day's name. */
    private String name;
    /** How many days of the year this day represents (from weights.json). */
    private int weight;
    /** solar[h] = solar factor of hour h. */
    private double[] solar;
    /** windMs[h] = wind speed (m/s) of hour h. */
    private double[] windMs;
    /** profiles.get("village")[h] = village profile value of hour h. */
    private HashMap<String, double[]> profiles;

    /**
     * Creates a day. DaysLoader builds these from the CSV files.
     *
     * @param name     file name, e.g. "winter.csv"
     * @param weight   number of days of the year it represents
     * @param solar    24 solar factors
     * @param windMs   24 wind speeds
     * @param profiles for each category name, its 24 profile values
     */
    public Day(String name, int weight, double[] solar, double[] windMs,
               HashMap<String, double[]> profiles) {
        this.name = name;
        this.weight = weight;
        this.solar = solar;
        this.windMs = windMs;
        this.profiles = profiles;
    }

    /** @return the file name, e.g. "winter.csv" */
    public String getName() {
        return name;
    }

    /** @return how many days of the year this day represents */
    public int getWeight() {
        return weight;
    }

    /**
     * @param hour 0..23
     * @return the solar factor (0..1) of that hour
     */
    public double getSolar(int hour) {
        return solar[hour];
    }

    /**
     * @param hour 0..23
     * @return the wind speed at land level (m/s) of that hour
     */
    public double getWindMs(int hour) {
        return windMs[hour];
    }

    /**
     * Returns the demand profile value of one load category in one hour.
     *
     * @param category the load category, e.g. "village"
     * @param hour     0..23
     * @return the normalised profile value
     * @throws IllegalArgumentException if the CSV had no column for that category
     */
    public double getProfile(String category, int hour) {
        double[] values = profiles.get(category);
        // HashMap.get returns null when the key is missing. Fail with a clear
        // message instead of a confusing NullPointerException.
        if (values == null) {
            throw new IllegalArgumentException(
                    name + ": no column for load category '" + category + "'");
        }
        return values[hour];
    }

    /**
     * @param category a load category name
     * @return true if this day has a profile column for it
     */
    public boolean hasCategory(String category) {
        return profiles.containsKey(category);
    }
}
