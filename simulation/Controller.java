package simulation;

import java.util.ArrayList;

import models.DieselUnit;

/**
 * The operation controller (ελεγκτής λειτουργίας): decides, for ONE hour, what
 * the batteries and the diesel do. This is the heart of the simulation.
 *
 * <p>First it computes the <b>net load</b>: the demand that the sun and wind
 * did not cover.</p>
 * <pre>
 *   N     = demand − (pv + wind)
 *   D_max = how much all batteries together could give this hour
 * </pre>
 * <p>Then exactly one of these cases applies (spec p.3-4, guide section 6):</p>
 * <pre>
 *   Rule 1  N ≤ 0          Surplus. Charge the batteries with it; the rest is curtailed.
 *                          Diesel off.
 *   Rule 2  0 &lt; N ≤ D_max  Small deficit. The batteries cover it. Diesel off.
 *   Rule 3  N &gt; D_max      Big deficit. Diesel on with
 *                              P_D = min(max(N − D_max, pmin), pmax)
 *                          and the batteries handle what is left, R = N − P_D:
 *                              R &gt; 0 → batteries discharge R
 *                              R &lt; 0 → batteries charge with the diesel's extra (it could
 *                                      not go below pmin); what doesn't fit is curtailed
 *   Rule 4  (inside 3)     Whatever is still uncovered is unserved energy (blackout).
 * </pre>
 *
 * <p>With several batteries, they are used one after the other in site order:
 * the first charges/discharges as much as it can, the rest passes to the next.</p>
 */
public class Controller {
    /** The island's diesel station (its pmin and pmax are needed in rule 3). */
    private DieselUnit diesel;

    /**
     * @param diesel the island's diesel station
     */
    public Controller(DieselUnit diesel) {
        this.diesel = diesel;
    }

    /**
     * Runs one hour. The batteries' levels are changed by this call (that is
     * how the state passes from one hour to the next).
     *
     * @param demand    total demand of the hour (kWh)
     * @param pv        total PV production of the hour (kWh)
     * @param wind      total wind production of the hour (kWh)
     * @param batteries the built batteries, in site order (may be empty)
     * @return all the numbers of this hour
     */
    public HourResult runHour(double demand, double pv, double wind,
                              ArrayList<BatteryState> batteries) {
        // Everything starts at 0; each rule below fills in what it uses.
        double dieselPower = 0;
        boolean dieselOn = false;
        double charged = 0;
        double discharged = 0;
        double curtailed = 0;
        double unserved = 0;

        double netLoad = demand - (pv + wind);

        if (netLoad <= 0) {
            // ---- Rule 1: surplus ----
            double surplus = -netLoad;
            charged = chargeBatteries(batteries, surplus);
            curtailed = surplus - charged;
        } else {
            double batteryCanGive = totalMaxDischarge(batteries);   // D_max

            if (netLoad <= batteryCanGive) {
                // ---- Rule 2: the batteries alone cover the deficit ----
                discharged = dischargeBatteries(batteries, netLoad);
            } else {
                // ---- Rule 3: the diesel must run ----
                dieselOn = true;
                // It covers what the batteries can't (N − D_max), but it cannot run
                // below pmin or above pmax.
                dieselPower = Math.min(Math.max(netLoad - batteryCanGive, diesel.getPmin()),
                                       diesel.getPmax());

                double rest = netLoad - dieselPower;   // R
                if (rest > 0) {
                    // Batteries cover the rest as far as they can...
                    discharged = dischargeBatteries(batteries, rest);
                    // ---- Rule 4: ...and whatever is left is a blackout ----
                    unserved = rest - discharged;
                } else if (rest < 0) {
                    // The diesel produces more than needed (because of pmin):
                    // store the extra; what doesn't fit is thrown away.
                    double extra = -rest;
                    charged = chargeBatteries(batteries, extra);
                    curtailed = extra - charged;
                }
            }
        }

        return new HourResult(demand, pv, wind, dieselPower, dieselOn,
                              charged, discharged, curtailed, unserved,
                              totalLevel(batteries));
    }

    /**
     * Charges the batteries one after the other with the given energy.
     *
     * @param batteries the batteries in site order
     * @param energy    the energy available for charging (kWh)
     * @return how much was actually taken by the batteries (≤ energy)
     */
    private double chargeBatteries(ArrayList<BatteryState> batteries, double energy) {
        double taken = 0;
        for (BatteryState battery : batteries) {
            double stillAvailable = energy - taken;
            // This battery takes what is available, but not more than it can.
            double amount = Math.min(stillAvailable, battery.maxCharge());
            battery.charge(amount);
            taken = taken + amount;
        }
        return taken;
    }

    /**
     * Discharges the batteries one after the other until the needed energy is
     * covered or all batteries are at their limit.
     *
     * @param batteries the batteries in site order
     * @param needed    the energy we want from them (kWh)
     * @return how much they actually gave (≤ needed)
     */
    private double dischargeBatteries(ArrayList<BatteryState> batteries, double needed) {
        double given = 0;
        for (BatteryState battery : batteries) {
            double stillNeeded = needed - given;
            double amount = Math.min(stillNeeded, battery.maxDischarge());
            battery.discharge(amount);
            given = given + amount;
        }
        return given;
    }

    /** @return D_max: the sum of maxDischarge() of all batteries (kWh) */
    private double totalMaxDischarge(ArrayList<BatteryState> batteries) {
        double total = 0;
        for (BatteryState battery : batteries) {
            total = total + battery.maxDischarge();
        }
        return total;
    }

    /** @return the sum of the current levels of all batteries (kWh) */
    private double totalLevel(ArrayList<BatteryState> batteries) {
        double total = 0;
        for (BatteryState battery : batteries) {
            total = total + battery.getLevel();
        }
        return total;
    }
}
