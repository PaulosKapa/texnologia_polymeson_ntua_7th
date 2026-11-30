package tests;

import models.Battery;
import simulation.BatteryState;

/** Tests the battery rules: starting level, limits, efficiency. */
public class BatteryStateTest {

    public static void run() {
        Check.section("BatteryState");

        // b300 of scenario a: 300 kWh, pmax 150, eff 0.9, soc 10%..95%
        Battery b300 = new Battery("b300", "BATTERY", 120000, 300, 12, 150, 0.9, 0.1, 0.95);
        BatteryState battery = new BatteryState(b300);

        Check.equal("starts at 50% = 150 kWh", 150, battery.getLevel());
        Check.equal("min level = 10% of 300", 30, battery.getMinLevel());
        Check.equal("max level = 95% of 300", 285, battery.getMaxLevel());

        // Can give min(pmax 150, 150 − 30 = 120) = 120
        Check.equal("max discharge limited by min level", 120, battery.maxDischarge());
        // Free space 285 − 150 = 135, needs 135 / 0.9 = 150 from the grid, pmax 150
        Check.equal("max charge from 150 kWh", 150, battery.maxCharge());

        battery.charge(100);
        Check.equal("charging 100 stores only 90 (eff 0.9)", 240, battery.getLevel());
        // Free space 45 → 45 / 0.9 = 50
        Check.equal("max charge near the top", 50, battery.maxCharge());

        battery.discharge(100);
        Check.equal("discharging 100 lowers the level by exactly 100", 140, battery.getLevel());

        // Starting level when 50% is outside the allowed range
        Battery highMin = new Battery("x", "BATTERY", 0, 100, 10, 50, 1.0, 0.6, 0.9);
        Check.equal("socMin 0.6 → starts at 60%", 60, new BatteryState(highMin).getLevel());
        Battery lowMax = new Battery("y", "BATTERY", 0, 100, 10, 50, 1.0, 0.1, 0.4);
        Check.equal("socMax 0.4 → starts at 40%", 40, new BatteryState(lowMax).getLevel());

        // pmax limit: a big battery with small pmax
        Battery slow = new Battery("z", "BATTERY", 0, 1000, 10, 20, 1.0, 0.0, 1.0);
        BatteryState slowState = new BatteryState(slow);
        Check.equal("discharge limited by pmax", 20, slowState.maxDischarge());
        Check.equal("charge limited by pmax", 20, slowState.maxCharge());
    }
}
