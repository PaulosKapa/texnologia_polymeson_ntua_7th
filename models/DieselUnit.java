package models;

/**
 * The island's existing diesel power station (ντιζελοστάσιο).
 *
 * <p>Every scenario has exactly one. It is not something we buy: it already
 * exists, so it is a {@link Unit} (read from island.json), not an {@link Item}
 * (read from catalog.json).</p>
 *
 * <p>This class only holds numbers. How the diesel is operated hour by hour is
 * decided by {@code simulation.Controller}.</p>
 */
public class DieselUnit extends Unit {
    /** Minimum power when it runs (kW). It cannot run below this. */
    private double pmin;
    /** Maximum power (kW). */
    private double pmax;
    /** Fuel cost per kWh produced (€/kWh). */
    private double fuel;
    /** CO2 emitted per kWh produced (kg CO2/kWh). */
    private double co2;
    /** Cost of each start-up (€). */
    private double start;

    /**
     * Creates a diesel unit with the values read from island.json.
     *
     * @param id    unique id, e.g. "d1"
     * @param x     map column
     * @param y     map row
     * @param pmin  minimum power when running (kW)
     * @param pmax  maximum power (kW)
     * @param fuel  fuel cost (€/kWh)
     * @param co2   emissions (kg CO2/kWh)
     * @param start cost of one start-up (€)
     */
    public DieselUnit(String id, int x, int y,
                      double pmin, double pmax, double fuel, double co2, double start) {
        // The parent class Unit stores the common fields (id, type, x, y).
        super(id, "DIESEL", x, y);
        this.pmin = pmin;
        this.pmax = pmax;
        this.fuel = fuel;
        this.co2 = co2;
        this.start = start;
    }

    /** @return minimum power when running (kW) */
    public double getPmin() {
        return pmin;
    }

    /** @return maximum power (kW) */
    public double getPmax() {
        return pmax;
    }

    /** @return fuel cost (€ per kWh produced) */
    public double getFuel() {
        return fuel;
    }

    /** @return emissions (kg CO2 per kWh produced) */
    public double getCo2() {
        return co2;
    }

    /** @return cost of one start-up (€) */
    public double getStart() {
        return start;
    }
}
