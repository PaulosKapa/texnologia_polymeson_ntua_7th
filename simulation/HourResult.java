package simulation;

/**
 * What happened in one simulated hour: a "receipt" with all the energy
 * numbers (kWh). It only stores values; {@link Controller} computes them.
 *
 * <p>The numbers always satisfy the energy balance of the spec:</p>
 * <pre>
 *   pv + wind + diesel + discharged + unserved  =  demand + charged + curtailed
 *   └──────── energy offered to the grid ─────┘   └── energy used or thrown away ──┘
 * </pre>
 * <p>"unserved" is the blackout: demand nobody could cover. It appears on the
 * left as an imaginary source that closes the balance.</p>
 */
public class HourResult {
    private double demand;      // L(t): total demand of all loads
    private double pv;          // P_PV(t): from all PV parks
    private double wind;        // P_W(t): from all wind turbines
    private double diesel;      // P_D(t): from the diesel station
    private boolean dieselOn;   // was the diesel running this hour?
    private double charged;     // P_B^ch(t): taken from the grid by batteries
    private double discharged;  // P_B^dis(t): given to the grid by batteries
    private double curtailed;   // C(t): surplus that was thrown away (περικοπή)
    private double unserved;    // U(t): demand not covered (μπλακάουτ)
    private double batteryLevel; // total stored energy of all batteries at the end of the hour

    /**
     * Stores the numbers of one hour.
     *
     * @param demand       total demand (kWh)
     * @param pv           PV production (kWh)
     * @param wind         wind production (kWh)
     * @param diesel       diesel production (kWh)
     * @param dieselOn     true if the diesel ran
     * @param charged      energy taken by batteries (kWh)
     * @param discharged   energy given by batteries (kWh)
     * @param curtailed    surplus thrown away (kWh)
     * @param unserved     demand not covered (kWh)
     * @param batteryLevel total battery level at the end of the hour (kWh)
     */
    public HourResult(double demand, double pv, double wind, double diesel, boolean dieselOn,
                      double charged, double discharged, double curtailed, double unserved,
                      double batteryLevel) {
        this.demand = demand;
        this.pv = pv;
        this.wind = wind;
        this.diesel = diesel;
        this.dieselOn = dieselOn;
        this.charged = charged;
        this.discharged = discharged;
        this.curtailed = curtailed;
        this.unserved = unserved;
        this.batteryLevel = batteryLevel;
    }

    /** @return total demand (kWh) */
    public double getDemand() { return demand; }

    /** @return PV production (kWh) */
    public double getPv() { return pv; }

    /** @return wind production (kWh) */
    public double getWind() { return wind; }

    /** @return diesel production (kWh) */
    public double getDiesel() { return diesel; }

    /** @return true if the diesel ran this hour */
    public boolean isDieselOn() { return dieselOn; }

    /** @return energy taken from the grid by the batteries (kWh) */
    public double getCharged() { return charged; }

    /** @return energy given to the grid by the batteries (kWh) */
    public double getDischarged() { return discharged; }

    /** @return surplus energy thrown away (kWh) */
    public double getCurtailed() { return curtailed; }

    /** @return demand that was not covered (kWh) */
    public double getUnserved() { return unserved; }

    /** @return total battery level at the end of the hour (kWh) */
    public double getBatteryLevel() { return batteryLevel; }

    /**
     * Left side minus right side of the energy balance. Should be 0
     * (or a tiny rounding error). Used by the tests to prove that no
     * energy appears from nowhere or disappears.
     *
     * @return the imbalance (kWh)
     */
    public double balanceError() {
        double offered = pv + wind + diesel + discharged + unserved;
        double used = demand + charged + curtailed;
        return offered - used;
    }
}
