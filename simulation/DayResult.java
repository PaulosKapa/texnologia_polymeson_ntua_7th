package simulation;

import java.util.ArrayList;

import models.Day;

/**
 * The outcome of simulating one representative day: the 24 hourly results
 * plus the day's totals that the cost formula needs.
 *
 * <p>{@link DaySimulator} creates an empty DayResult and calls
 * {@link #addHour} 24 times. Each call stores the hour and adds its numbers
 * to the totals.</p>
 */
public class DayResult {
    private Day day;
    private ArrayList<HourResult> hours = new ArrayList<>();

    // Totals over the 24 hours (kWh), and the number of diesel start-ups.
    private double dieselEnergy = 0;   // E_D,d
    private int dieselStarts = 0;      // S_d
    private double demand = 0;         // L_d
    private double unserved = 0;
    private double curtailed = 0;

    /**
     * @param day the day being simulated
     */
    public DayResult(Day day) {
        this.day = day;
    }

    /**
     * Stores one hour and adds its numbers to the day's totals.
     *
     * @param hour          the hour's result
     * @param dieselStarted true if the diesel was started in this hour
     */
    public void addHour(HourResult hour, boolean dieselStarted) {
        hours.add(hour);
        dieselEnergy = dieselEnergy + hour.getDiesel();
        demand = demand + hour.getDemand();
        unserved = unserved + hour.getUnserved();
        curtailed = curtailed + hour.getCurtailed();
        if (dieselStarted) {
            dieselStarts = dieselStarts + 1;
        }
    }

    /** @return the day that was simulated */
    public Day getDay() { return day; }

    /** @return the 24 hourly results, hour 0 first */
    public ArrayList<HourResult> getHours() { return hours; }

    /** @return energy produced by the diesel during the day (kWh) */
    public double getDieselEnergy() { return dieselEnergy; }

    /** @return how many times the diesel was started during the day */
    public int getDieselStarts() { return dieselStarts; }

    /** @return total demand of the day (kWh) */
    public double getDemand() { return demand; }

    /** @return demand not covered during the day (kWh) */
    public double getUnserved() { return unserved; }

    /** @return surplus thrown away during the day (kWh) */
    public double getCurtailed() { return curtailed; }
}
