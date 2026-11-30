package simulation;

import java.util.ArrayList;

import models.Plan;

/**
 * The "grade sheet" of one plan for a whole year: its cost, whether it is
 * acceptable, and the details of every simulated day.
 *
 * <p>Created by {@link PlanEvaluator}. Used by the optimizer (to compare
 * plans), the results table, and the simulation screen (which reads the
 * stored {@link DayResult}s instead of simulating again).</p>
 */
public class PlanResult {
    private Plan plan;
    private double annualCost;        // K
    private double capitalCost;       // Σ capex / life  (€ per year)
    private double operatingCost;     // fuel + start-ups + CO2 (€ per year)
    private double investment;        // Σ capex (€), compared with the budget
    private boolean withinBudget;
    private boolean hasBlackout;      // unserved energy on at least one day
    private double resShare;          // renewable share (0..1), information only
    private double emissionsKg;       // kg CO2 per year
    private double unservedEnergy;    // kWh per year (weighted by the days' weights)
    private double curtailedEnergy;   // kWh per year (weighted)
    private ArrayList<DayResult> dayResults;

    /**
     * Stores the evaluated numbers. See PlanEvaluator for how each is computed.
     *
     * @param plan            the plan that was evaluated
     * @param annualCost      K = capitalCost + operatingCost (€/year)
     * @param capitalCost     Σ capex / life (€/year)
     * @param operatingCost   fuel + start-up + CO2 cost (€/year)
     * @param investment      Σ capex (€)
     * @param withinBudget    investment ≤ budget
     * @param hasBlackout     some day has unserved energy
     * @param resShare        renewable share (0..1)
     * @param emissionsKg     CO2 per year (kg)
     * @param unservedEnergy  unserved energy per year (kWh)
     * @param curtailedEnergy curtailed energy per year (kWh)
     * @param dayResults      the result of every representative day
     */
    public PlanResult(Plan plan, double annualCost, double capitalCost, double operatingCost,
                      double investment, boolean withinBudget, boolean hasBlackout,
                      double resShare, double emissionsKg, double unservedEnergy,
                      double curtailedEnergy, ArrayList<DayResult> dayResults) {
        this.plan = plan;
        this.annualCost = annualCost;
        this.capitalCost = capitalCost;
        this.operatingCost = operatingCost;
        this.investment = investment;
        this.withinBudget = withinBudget;
        this.hasBlackout = hasBlackout;
        this.resShare = resShare;
        this.emissionsKg = emissionsKg;
        this.unservedEnergy = unservedEnergy;
        this.curtailedEnergy = curtailedEnergy;
        this.dayResults = dayResults;
    }

    /**
     * A plan is acceptable (αποδεκτό) when it fits the budget and causes no
     * blackout on any day.
     *
     * @return true if acceptable
     */
    public boolean isAcceptable() {
        return withinBudget && !hasBlackout;
    }

    /**
     * Decides which of two plans is better. Used by the optimizer and to sort
     * the results table.
     *
     * <ol>
     *   <li>An acceptable plan beats an unacceptable one.</li>
     *   <li>Two acceptable plans: the cheaper one (lower annual cost) wins.</li>
     *   <li>Two unacceptable plans: the one with less unserved energy wins
     *       (closer to acceptable), and if equal, the cheaper one. This lets
     *       the heuristic search move step by step toward acceptable plans.</li>
     * </ol>
     *
     * @param other the plan result to compare with
     * @return true if this one is strictly better than other
     */
    public boolean isBetterThan(PlanResult other) {
        if (this.isAcceptable() != other.isAcceptable()) {
            return this.isAcceptable();
        }
        if (!this.isAcceptable() && this.unservedEnergy != other.unservedEnergy) {
            return this.unservedEnergy < other.unservedEnergy;
        }
        return this.annualCost < other.annualCost;
    }

    /** @return the evaluated plan */
    public Plan getPlan() { return plan; }

    /** @return annual cost K (€/year) */
    public double getAnnualCost() { return annualCost; }

    /** @return capital cost part: Σ capex / life (€/year) */
    public double getCapitalCost() { return capitalCost; }

    /** @return operating cost part: fuel + start-ups + CO2 (€/year) */
    public double getOperatingCost() { return operatingCost; }

    /** @return total investment Σ capex (€) */
    public double getInvestment() { return investment; }

    /** @return true if the investment does not exceed the budget */
    public boolean isWithinBudget() { return withinBudget; }

    /** @return true if at least one day has unserved energy */
    public boolean hasBlackout() { return hasBlackout; }

    /** @return renewable share of the year's demand (0..1) */
    public double getResShare() { return resShare; }

    /** @return CO2 emissions per year (kg) */
    public double getEmissionsKg() { return emissionsKg; }

    /** @return unserved energy per year (kWh) */
    public double getUnservedEnergy() { return unservedEnergy; }

    /** @return curtailed energy per year (kWh) */
    public double getCurtailedEnergy() { return curtailedEnergy; }

    /** @return the result of every representative day */
    public ArrayList<DayResult> getDayResults() { return dayResults; }
}
