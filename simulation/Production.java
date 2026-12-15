package simulation;

import models.Wind;

/**
 * The three formulas that turn the weather and the demand profiles into kW
 * (guide, section 6).
 *
 * <p>All methods are {@code static}: they are plain formulas, like
 * {@code Math.max}. They keep no state, so you call them directly, e.g.
 * {@code Production.pvPower(100, 0.5)}.</p>
 *
 * <p>Note: the simulation step is one hour, so "kW during one hour" and
 * "kWh in that hour" are the same number. We use both words freely.</p>
 */
public class Production {

    /** On a mountain cell ('^') the wind speed is 15% higher. */
    public static final double MOUNTAIN_WIND_FACTOR = 1.15;

    /** Load profiles are normalised; × 1000 turns them into kW. */
    public static final double PROFILE_TO_KW = 1000;

    /**
     * Power of one PV park in one hour.
     *
     * <p>Formula: {@code size × solar}. Example: a 200 kW park with solar
     * factor 0.5 gives 100 kW.</p>
     *
     * @param size  rated power of the park (kW)
     * @param solar solar factor of the hour (0..1)
     * @return produced power (kW)
     */
    public static double pvPower(double size, double solar) {
        return size * solar;
    }

    /**
     * Power of one wind turbine in one hour, from its power curve.
     *
     * <p>With v the wind speed at the turbine:</p>
     * <pre>
     *   v &lt; cutin  or  v ≥ cutout   →  0            (too little wind, or too much: it stops)
     *   cutin ≤ v &lt; rated           →  size × (v³ − cutin³) / (rated³ − cutin³)
     *   rated ≤ v &lt; cutout          →  size         (full power)
     * </pre>
     *
     * @param wind        the turbine (gives size, cutin, rated, cutout)
     * @param groundSpeed wind speed of the hour at land level (m/s)
     * @param onMountain  true if the turbine stands on a mountain cell
     * @return produced power (kW)
     */
    public static double windPower(Wind wind, double groundSpeed, boolean onMountain) {
        double v = groundSpeed;
        if (onMountain) {
            v = groundSpeed * MOUNTAIN_WIND_FACTOR;
        }

        double cutin = wind.getCutin();
        double rated = wind.getRated();
        double cutout = wind.getCutout();

        if (v < cutin || v >= cutout) {
            return 0;
        }
        if (v < rated) {
            // Between cut-in and rated speed the power grows with v³.
            // At v = cutin this gives 0, at v = rated it gives size.
            double vCubed = v * v * v;
            double cutinCubed = cutin * cutin * cutin;
            double ratedCubed = rated * rated * rated;
            return wind.getSize() * (vCubed - cutinCubed) / (ratedCubed - cutinCubed);
        }
        // Here rated ≤ v < cutout.
        return wind.getSize();
    }

    /**
     * Demand of one load in one hour.
     *
     * <p>Formula: {@code scale × profile × 1000}. Example from the guide:
     * scale 0.35 and profile 0.80 give 280 kW.</p>
     *
     * @param scale        the load's scale
     * @param profileValue the hour's value of the load's category column
     * @return demand (kW)
     */
    public static double loadDemand(double scale, double profileValue) {
        return scale * profileValue * PROFILE_TO_KW;
    }
}
