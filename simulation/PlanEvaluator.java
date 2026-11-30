package simulation;

import java.util.ArrayList;

import models.Day;
import models.DieselUnit;
import models.Item;
import models.Plan;
import models.Scenario;

/**
 * Evaluates one plan for a whole year: simulates every representative day
 * and computes the annual cost K (spec section "Σχέδια και κόστος").
 *
 * <pre>
 *   K = Σ over built items ( capex / life )                                    ← capital cost
 *     + Σ over days d  weight_d × ( fuel × E_D,d + start × S_d + λ × co2 × E_D,d ) ← operating cost
 * </pre>
 * <p>where E_D,d is the diesel energy of day d, S_d its start-ups, and
 * λ = 0.08 €/kg CO2 the carbon price.</p>
 *
 * <p>It keeps no changing state, so one evaluator can be used by several
 * optimizer threads at the same time.</p>
 */
public class PlanEvaluator {
    /** Carbon price λ (€ per kg CO2). Fixed by the guide for all scenarios. */
    public static final double CARBON_PRICE = 0.08;

    /**
     * Unserved energy below this (kWh) is treated as zero. Computers store
     * decimals with tiny rounding errors (e.g. 0.1 + 0.2 = 0.30000000000000004),
     * so "exactly covered" can show up as 0.0000000001 kWh unserved. That is
     * not a real blackout.
     */
    public static final double BLACKOUT_TOLERANCE = 1e-6;

    private Scenario scenario;
    private DaySimulator simulator;

    /**
     * @param scenario the scenario to evaluate plans in
     */
    public PlanEvaluator(Scenario scenario) {
        this.scenario = scenario;
        this.simulator = new DaySimulator(scenario);
    }

    /**
     * Simulates all representative days of a plan and computes its yearly numbers.
     *
     * @param plan the plan to evaluate (it is copied, so the caller may change
     *             it afterwards without affecting the result)
     * @return the plan's annual cost, acceptability and details
     */
    public PlanResult evaluate(Plan plan) {
        Plan planCopy = plan.copy();
        DieselUnit diesel = scenario.getIsland().getDiesel();

        // ---- 1. Capital cost: each item's price spread over its lifetime ----
        double capitalCost = 0;
        for (int i = 0; i < planCopy.getSiteCount(); i++) {
            Item item = planCopy.getChoice(i);
            if (item != null) {
                capitalCost = capitalCost + item.getCapex() / item.getLife();
            }
        }
        double investment = planCopy.getInvestment();
        boolean withinBudget = investment <= scenario.getIsland().getBudget();

        // ---- 2. Operating cost: simulate each day, multiply by its weight ----
        double operatingCost = 0;
        double yearDieselEnergy = 0;
        double yearDemand = 0;
        double yearUnserved = 0;
        double yearCurtailed = 0;
        boolean hasBlackout = false;
        ArrayList<DayResult> dayResults = new ArrayList<>();

        for (Day day : scenario.getDays()) {
            DayResult dayResult = simulator.simulate(planCopy, day);
            dayResults.add(dayResult);

            double dieselEnergy = dayResult.getDieselEnergy();
            double fuelCost = diesel.getFuel() * dieselEnergy;
            double startCost = diesel.getStart() * dayResult.getDieselStarts();
            double co2Cost = CARBON_PRICE * diesel.getCo2() * dieselEnergy;

            // This day stands for "weight" days of the year.
            int weight = day.getWeight();
            operatingCost = operatingCost + weight * (fuelCost + startCost + co2Cost);
            yearDieselEnergy = yearDieselEnergy + weight * dieselEnergy;
            yearDemand = yearDemand + weight * dayResult.getDemand();
            yearUnserved = yearUnserved + weight * dayResult.getUnserved();
            yearCurtailed = yearCurtailed + weight * dayResult.getCurtailed();

            if (dayResult.getUnserved() > BLACKOUT_TOLERANCE) {
                hasBlackout = true;
            }
        }

        // ---- 3. Totals ----
        double annualCost = capitalCost + operatingCost;
        double emissionsKg = diesel.getCo2() * yearDieselEnergy;

        // Renewable share = 1 − (diesel energy / demand) over the year.
        // (If there is no demand at all, nothing comes from diesel: share 1.)
        double resShare = 1;
        if (yearDemand > 0) {
            resShare = 1 - yearDieselEnergy / yearDemand;
        }

        return new PlanResult(planCopy, annualCost, capitalCost, operatingCost, investment,
                              withinBudget, hasBlackout, resShare, emissionsKg,
                              yearUnserved, yearCurtailed, dayResults);
    }
}
