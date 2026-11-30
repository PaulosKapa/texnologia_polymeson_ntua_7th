package tests;

import java.io.File;

import actions.ScenarioLoader;
import models.DieselUnit;
import models.Item;
import models.Plan;
import models.Scenario;
import simulation.PlanEvaluator;
import simulation.PlanResult;

/**
 * Tests the annual cost K on the tiny scenario, computed by hand.
 *
 * <pre>
 * Diesel: fuel 0.5 €/kWh, co2 1.0 kg/kWh, start 20 €. λ = 0.08 €/kg. One day, weight 365.
 *
 * Empty plan:  E_D = 1200 kWh/day, 1 start
 *   day cost = 0.5×1200 + 20×1 + 0.08×1.0×1200 = 600 + 20 + 96 = 716
 *   K = 365 × 716 = 261,340
 *
 * pv50 (capex 50,000, life 25):  E_D = 600 kWh/day, 2 starts
 *   day cost = 0.5×600 + 20×2 + 0.08×1.0×600 = 300 + 40 + 48 = 388
 *   K = 50,000/25 + 365 × 388 = 2,000 + 141,620 = 143,620
 *   RES share = 1 − 600/1200 = 0.5
 * </pre>
 */
public class PlanEvaluatorTest {

    public static void run() throws Exception {
        Check.section("PlanEvaluator");
        Scenario tiny = ScenarioLoader.load(new File("tests/data/tiny"));
        PlanEvaluator evaluator = new PlanEvaluator(tiny);

        // ---- Empty plan ----
        PlanResult empty = evaluator.evaluate(new Plan(1));
        Check.equal("empty: K = 261,340", 261340, empty.getAnnualCost());
        Check.equal("empty: no capital cost", 0, empty.getCapitalCost());
        Check.equal("empty: RES share 0", 0, empty.getResShare());
        Check.isTrue("empty: acceptable", empty.isAcceptable());

        // ---- pv50 ----
        Plan pvPlan = new Plan(1);
        pvPlan.setChoice(0, findItem(tiny, "pv50"));
        PlanResult pv = evaluator.evaluate(pvPlan);
        Check.equal("pv50: capital 50,000 / 25", 2000, pv.getCapitalCost());
        Check.equal("pv50: K = 143,620", 143620, pv.getAnnualCost());
        Check.equal("pv50: RES share 0.5", 0.5, pv.getResShare());
        Check.equal("pv50: emissions 600 × 365 × 1.0 kg", 219000, pv.getEmissionsKg());
        Check.isTrue("pv50: acceptable", pv.isAcceptable());
        Check.isTrue("pv50 is better than empty", pv.isBetterThan(empty));
        Check.isTrue("empty is not better than pv50", !empty.isBetterThan(pv));

        // ---- pv100 costs 200,000 > budget 100,000 ----
        Plan bigPlan = new Plan(1);
        bigPlan.setChoice(0, findItem(tiny, "pv100"));
        PlanResult big = evaluator.evaluate(bigPlan);
        Check.isTrue("pv100: over budget", !big.isWithinBudget());
        Check.isTrue("pv100: not acceptable", !big.isAcceptable());
        Check.isTrue("acceptable empty plan beats over-budget pv100", empty.isBetterThan(big));

        // ---- The evaluator keeps its own copy of the plan ----
        pvPlan.setChoice(0, null);
        Check.isTrue("changing the plan later does not change the result",
                pv.getPlan().getChoice(0) != null);

        // ---- Blackout: replace the diesel with a weaker one (pmax 30 < demand 50) ----
        DieselUnit weak = new DieselUnit("d1", 0, 0, 10, 30, 0.5, 1.0, 20);
        tiny.getIsland().getUnits().set(0, weak);   // the diesel is the first unit
        PlanResult blackout = new PlanEvaluator(tiny).evaluate(new Plan(1));
        Check.isTrue("weak diesel: blackout", blackout.hasBlackout());
        Check.isTrue("weak diesel: not acceptable", !blackout.isAcceptable());
        // 20 kWh missing every hour: 20 × 24 × 365
        Check.equal("weak diesel: unserved 175,200 kWh/year", 175200, blackout.getUnservedEnergy());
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
