package tests;

import models.Wind;
import simulation.Production;

/** Tests the three formulas of Production against values computed by hand. */
public class ProductionTest {

    public static void run() {
        Check.section("Production");

        // PV: size × solar
        Check.equal("PV 200 kW at solar 0.5", 100, Production.pvPower(200, 0.5));
        Check.equal("PV at night", 0, Production.pvPower(200, 0));

        // Wind turbine w150 of scenario a: size 150, cutin 3, rated 12, cutout 25.
        Wind w150 = new Wind("w150", "WIND", 240000, 150, 20, 3.0, 12.0, 25.0);
        Check.equal("wind below cut-in (2 m/s)", 0, Production.windPower(w150, 2, false));
        Check.equal("wind exactly at cut-in gives 0", 0, Production.windPower(w150, 3, false));
        // 150 × (7.5³ − 3³) / (12³ − 3³) = 150 × 394.875 / 1701
        Check.equal("wind on the curve (7.5 m/s)", 34.82142857142857, Production.windPower(w150, 7.5, false));
        Check.equal("wind exactly at rated gives full power", 150, Production.windPower(w150, 12, false));
        Check.equal("wind between rated and cut-out", 150, Production.windPower(w150, 20, false));
        Check.equal("wind exactly at cut-out stops", 0, Production.windPower(w150, 25, false));
        Check.equal("wind above cut-out stops", 0, Production.windPower(w150, 30, false));

        // Mountain: speed × 1.15. 10 m/s → 11.5 m/s: 150 × (11.5³ − 27) / 1701
        Check.equal("mountain wind 10 → 11.5 m/s", 131.73500881834215, Production.windPower(w150, 10, true));
        // 11 m/s is below rated on flat land but 12.65 m/s (above rated) on a mountain
        Check.equal("flat 11 m/s is on the curve", 114.99118165784833, Production.windPower(w150, 11, false));
        Check.equal("mountain 11 m/s reaches full power", 150, Production.windPower(w150, 11, true));

        // Load: scale × profile × 1000. The guide's own example.
        Check.equal("load 0.35 × 0.80 × 1000", 280, Production.loadDemand(0.35, 0.80));
    }
}
