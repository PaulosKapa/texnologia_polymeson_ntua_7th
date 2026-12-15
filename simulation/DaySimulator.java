package simulation;

import java.util.ArrayList;

import models.Battery;
import models.Day;
import models.Island;
import models.Item;
import models.LoadUnit;
import models.Plan;
import models.Scenario;
import models.Site;
import models.Wind;

/**
 * Simulates one representative day of one plan, hour by hour (24 steps).
 *
 * <p>For every hour it:</p>
 * <ol>
 *   <li>adds up the demand of all loads,</li>
 *   <li>adds up the production of all built PV parks and wind turbines,</li>
 *   <li>asks the {@link Controller} what the batteries and diesel do,</li>
 *   <li>counts a diesel start-up if the diesel runs now but did not run in the previous hour.</li>
 * </ol>
 *
 * <p>Each call to {@link #simulate} creates fresh {@link BatteryState}s, so
 * every day starts from the same initial battery level and nothing carries
 * over from a previous call. That also makes it safe to use one DaySimulator
 * from several threads at once (the optimizer does this).</p>
 */
public class DaySimulator {
    private Scenario scenario;
    private Controller controller;

    /**
     * @param scenario the scenario whose island, diesel and loads are used
     */
    public DaySimulator(Scenario scenario) {
        this.scenario = scenario;
        this.controller = new Controller(scenario.getIsland().getDiesel());
    }

    /**
     * Simulates the 24 hours of one day for one plan.
     *
     * @param plan what is built on each site
     * @param day  the representative day (weather and demand profiles)
     * @return the 24 hourly results and the day's totals
     */
    public DayResult simulate(Plan plan, Day day) {
        // One working battery for every site where the plan builds a battery,
        // in site order (the controller uses them in this order).
        ArrayList<BatteryState> batteries = new ArrayList<>();
        for (int i = 0; i < plan.getSiteCount(); i++) {
            Item item = plan.getChoice(i);
            if (item instanceof Battery) {
                batteries.add(new BatteryState((Battery) item));
            }
        }

        DayResult result = new DayResult(day);
        // Every day starts with the diesel off, so running at hour 0 counts as a start.
        boolean dieselWasOn = false;

        for (int hour = 0; hour < Day.HOURS; hour++) {
            double demand = totalDemand(day, hour);
            double pv = totalPv(plan, day, hour);
            double wind = totalWind(plan, day, hour);

            HourResult hourResult = controller.runHour(demand, pv, wind, batteries);

            // A start-up = running now, and NOT running in the previous hour.
            boolean started = hourResult.isDieselOn() && !dieselWasOn;
            result.addHour(hourResult, started);
            dieselWasOn = hourResult.isDieselOn();
        }
        return result;
    }

    /** Sum of the demand of all loads in this hour (kWh). */
    private double totalDemand(Day day, int hour) {
        double total = 0;
        for (LoadUnit load : scenario.getIsland().getLoads()) {
            double profile = day.getProfile(load.getCategory(), hour);
            total = total + Production.loadDemand(load.getScale(), profile);
        }
        return total;
    }

    /** Sum of the production of all PV parks the plan builds, in this hour (kWh). */
    private double totalPv(Plan plan, Day day, int hour) {
        double total = 0;
        for (int i = 0; i < plan.getSiteCount(); i++) {
            Item item = plan.getChoice(i);
            if (item != null && item.getType().equals("PV")) {
                total = total + Production.pvPower(item.getSize(), day.getSolar(hour));
            }
        }
        return total;
    }

    /** Sum of the production of all wind turbines the plan builds, in this hour (kWh). */
    private double totalWind(Plan plan, Day day, int hour) {
        Island island = scenario.getIsland();
        double total = 0;
        for (int i = 0; i < plan.getSiteCount(); i++) {
            Item item = plan.getChoice(i);
            if (item instanceof Wind) {
                // The turbine is on site i; look up that site's terrain.
                Site site = island.getSites().get(i);
                boolean onMountain = island.getTerrain(site.getX(), site.getY()) == '^';
                total = total + Production.windPower((Wind) item, day.getWindMs(hour), onMountain);
            }
        }
        return total;
    }
}
