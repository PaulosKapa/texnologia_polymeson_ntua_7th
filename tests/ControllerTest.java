package tests;

import java.util.ArrayList;

import models.Battery;
import models.DieselUnit;
import simulation.BatteryState;
import simulation.Controller;
import simulation.HourResult;

/**
 * Tests the 4 rules of the controller with the worked examples of
 * ARCHITECTURE.md (section 6.3). Battery b300 (300 kWh, pmax 150, eff 0.9,
 * min 30 kWh, max 285 kWh) and a diesel with pmin 100, pmax 700.
 */
public class ControllerTest {

    private static final DieselUnit DIESEL = new DieselUnit("d1", 0, 0, 100, 700, 0.3, 0.75, 30);

    public static void run() {
        Check.section("Controller");
        Controller controller = new Controller(DIESEL);

        // ---- Rule 1: surplus charges the battery ----
        ArrayList<BatteryState> batteries = oneBatteryAtLevel(150);
        HourResult h = controller.runHour(200, 200, 150, batteries);
        Check.equal("rule 1: charges 150", 150, h.getCharged());
        Check.equal("rule 1: battery 150 + 150×0.9 = 285", 285, batteries.get(0).getLevel());
        Check.equal("rule 1: nothing curtailed", 0, h.getCurtailed());
        Check.isTrue("rule 1: diesel off", !h.isDieselOn());
        Check.equal("rule 1: energy balance", 0, h.balanceError());

        // ---- Rule 1 without batteries: everything extra is curtailed ----
        h = controller.runHour(100, 150, 0, new ArrayList<BatteryState>());
        Check.equal("rule 1, no battery: 50 curtailed", 50, h.getCurtailed());
        Check.equal("rule 1, no battery: energy balance", 0, h.balanceError());

        // ---- Rule 2: the battery covers a small deficit ----
        batteries = oneBatteryAtLevel(150);
        h = controller.runHour(300, 0, 200, batteries);
        Check.equal("rule 2: discharges 100", 100, h.getDischarged());
        Check.equal("rule 2: battery 150 − 100 = 50", 50, batteries.get(0).getLevel());
        Check.isTrue("rule 2: diesel off", !h.isDieselOn());
        Check.equal("rule 2: energy balance", 0, h.balanceError());

        // ---- Rule 3: diesel covers what the battery can't ----
        batteries = oneBatteryAtLevel(50);   // can give only 50 − 30 = 20
        h = controller.runHour(400, 0, 0, batteries);
        Check.equal("rule 3: diesel = 400 − 20 = 380", 380, h.getDiesel());
        Check.equal("rule 3: battery gives its 20", 20, h.getDischarged());
        Check.equal("rule 3: battery at its minimum", 30, batteries.get(0).getLevel());
        Check.equal("rule 3: no blackout", 0, h.getUnserved());
        Check.equal("rule 3: energy balance", 0, h.balanceError());

        // ---- Rule 3 with pmin: the diesel's extra goes into the battery ----
        batteries = oneBatteryAtLevel(30);   // empty (at minimum)
        h = controller.runHour(150, 0, 100, batteries);
        Check.equal("rule 3 pmin: diesel runs at pmin 100", 100, h.getDiesel());
        Check.equal("rule 3 pmin: battery takes the extra 50", 50, h.getCharged());
        Check.equal("rule 3 pmin: battery 30 + 50×0.9 = 75", 75, batteries.get(0).getLevel());
        Check.equal("rule 3 pmin: nothing curtailed", 0, h.getCurtailed());
        Check.equal("rule 3 pmin: energy balance", 0, h.balanceError());

        // ---- Rule 3 with pmin and no battery: the extra is curtailed ----
        h = controller.runHour(50, 0, 0, new ArrayList<BatteryState>());
        Check.equal("rule 3 pmin, no battery: diesel 100", 100, h.getDiesel());
        Check.equal("rule 3 pmin, no battery: 50 curtailed", 50, h.getCurtailed());
        Check.equal("rule 3 pmin, no battery: energy balance", 0, h.balanceError());

        // ---- Rule 4: not enough even with the diesel at full power ----
        batteries = oneBatteryAtLevel(30);
        h = controller.runHour(1000, 0, 0, batteries);
        Check.equal("rule 4: diesel at pmax 700", 700, h.getDiesel());
        Check.equal("rule 4: 300 unserved", 300, h.getUnserved());
        Check.equal("rule 4: energy balance", 0, h.balanceError());

        // ---- Two batteries are used in order: the first one first ----
        // small: 100 kWh, pmax 30, eff 1, 0%..100% → starts at 50, can give 30
        Battery small = new Battery("small", "BATTERY", 0, 100, 10, 30, 1.0, 0.0, 1.0);
        Battery b300 = new Battery("b300", "BATTERY", 120000, 300, 12, 150, 0.9, 0.1, 0.95);
        batteries = new ArrayList<>();
        batteries.add(new BatteryState(small));
        batteries.add(new BatteryState(b300));
        h = controller.runHour(50, 0, 0, batteries);
        Check.equal("two batteries: first gives its maximum 30", 20, batteries.get(0).getLevel());
        Check.equal("two batteries: second gives the remaining 20", 130, batteries.get(1).getLevel());
        Check.equal("two batteries: total discharged 50", 50, h.getDischarged());
        Check.equal("two batteries: energy balance", 0, h.balanceError());
    }

    /** Makes a list with one b300 battery, brought to the wanted level. */
    private static ArrayList<BatteryState> oneBatteryAtLevel(double level) {
        Battery b300 = new Battery("b300", "BATTERY", 120000, 300, 12, 150, 0.9, 0.1, 0.95);
        BatteryState state = new BatteryState(b300);   // starts at 150
        state.discharge(150 - level);                  // move it to the wanted level
        ArrayList<BatteryState> list = new ArrayList<>();
        list.add(state);
        return list;
    }
}
