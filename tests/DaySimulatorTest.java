package tests;

import java.io.File;

import actions.ScenarioLoader;
import models.Day;
import models.Item;
import models.Plan;
import models.Scenario;
import simulation.DayResult;
import simulation.DaySimulator;
import simulation.HourResult;

/**
 * Tests one day of simulation.
 *
 * <p>The tiny scenario: demand is 50 kW every hour (0.05 × 1.0 × 1000).
 * The sun shines (solar 1.0) from 06:00 to 17:00, i.e. 12 hours. Diesel:
 * pmin 10, pmax 100. One site that can take a PV park.</p>
 */
public class DaySimulatorTest {

    public static void run() throws Exception {
        Check.section("DaySimulator");
        Scenario tiny = ScenarioLoader.load(new File("tests/data/tiny"));
        DaySimulator simulator = new DaySimulator(tiny);
        Day day = tiny.getDays().get(0);

        // ---- Nothing built: the diesel runs all 24 hours at 50 kW ----
        DayResult empty = simulator.simulate(new Plan(1), day);
        Check.equal("empty: demand 24 × 50", 1200, empty.getDemand());
        Check.equal("empty: diesel 24 × 50", 1200, empty.getDieselEnergy());
        Check.equal("empty: one start (at hour 0)", 1, empty.getDieselStarts());
        Check.equal("empty: no blackout", 0, empty.getUnserved());

        // ---- A 50 kW PV park: covers 06:00-17:00 exactly ----
        Plan pvPlan = new Plan(1);
        pvPlan.setChoice(0, findItem(tiny, "pv50"));
        DayResult withPv = simulator.simulate(pvPlan, day);
        Check.equal("pv50: diesel only 12 night hours × 50", 600, withPv.getDieselEnergy());
        Check.equal("pv50: two starts (hour 0 and hour 18)", 2, withPv.getDieselStarts());
        Check.isTrue("pv50: diesel off at noon", !withPv.getHours().get(12).isDieselOn());
        Check.equal("pv50: PV gives 50 at noon", 50, withPv.getHours().get(12).getPv());
        Check.isTrue("pv50: diesel on at 18:00", withPv.getHours().get(18).isDieselOn());
        Check.equal("pv50: 24 hourly results", 24, withPv.getHours().size());

        // ---- Bigger case: every hour of every day of scenario b, with a full plan ----
        // Whatever happens, energy must balance and batteries must stay within limits.
        Scenario b = ScenarioLoader.load(new File("medialab/scenarios/b"));
        Plan full = new Plan(b.getIsland().getSites().size());
        for (int i = 0; i < full.getSiteCount(); i++) {
            // Build the first allowed catalog item on every site.
            for (Item item : b.getCatalog()) {
                if (b.getIsland().getSites().get(i).getAllowed().contains(item.getType())) {
                    full.setChoice(i, item);
                    break;
                }
            }
        }
        DaySimulator bSimulator = new DaySimulator(b);
        double worstImbalance = 0;
        for (Day bDay : b.getDays()) {
            for (HourResult hour : bSimulator.simulate(full, bDay).getHours()) {
                worstImbalance = Math.max(worstImbalance, Math.abs(hour.balanceError()));
            }
        }
        Check.isTrue("b: energy balances in all 144 hours (worst " + worstImbalance + ")",
                worstImbalance < 1e-6);

        // ---- Every day starts fresh: simulating twice gives the same result ----
        Day firstDay = b.getDays().get(0);
        double first = bSimulator.simulate(full, firstDay).getDieselEnergy();
        double second = bSimulator.simulate(full, firstDay).getDieselEnergy();
        Check.equal("b: same day twice gives the same result (batteries reset)", first, second);
    }

    private static Item findItem(Scenario scenario, String id) {
        for (Item item : scenario.getCatalog()) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }
}
