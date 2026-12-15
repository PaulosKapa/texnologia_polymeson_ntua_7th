package simulation;

import models.Battery;

/**
 * One built battery while a day is being simulated: it remembers how much
 * energy is stored in it right now (its "level", στάθμη).
 *
 * <p>Why a separate class from {@link Battery}? A {@code Battery} is a catalog
 * entry: fixed numbers like capacity and efficiency. The same catalog battery
 * can be built on two sites, and each copy has its <b>own</b> level that changes
 * every hour. So: Battery = the specification, BatteryState = one working copy.</p>
 *
 * <p>Rules (guide, section 6):</p>
 * <ul>
 *   <li>the level always stays between {@code socMin × size} and {@code socMax × size};</li>
 *   <li>in one hour at most {@code pmax} kWh goes in or out;</li>
 *   <li>charging with E from the grid stores only {@code E × eff} (losses);</li>
 *   <li>discharging gives E to the grid and lowers the level by exactly E.</li>
 * </ul>
 */
public class BatteryState {
    /** The catalog battery this copy was built from. */
    private Battery battery;
    /** Energy stored right now (kWh). */
    private double level;

    /**
     * Creates the battery at the start of a day.
     *
     * <p>Every day starts at 50% of the capacity. If 50% is outside the
     * allowed range, we use the nearest limit instead:
     * {@code min(max(0.5, socMin), socMax) × size}.
     * Example: socMin 0.6 → starts at 60%; socMax 0.4 → starts at 40%.</p>
     *
     * @param battery the catalog battery
     */
    public BatteryState(Battery battery) {
        this.battery = battery;
        double startFraction = Math.min(Math.max(0.5, battery.getSocMin()), battery.getSocMax());
        this.level = startFraction * battery.getSize();
    }

    /** @return the energy stored right now (kWh) */
    public double getLevel() {
        return level;
    }

    /** @return the lowest allowed level (kWh) */
    public double getMinLevel() {
        return battery.getSocMin() * battery.getSize();
    }

    /** @return the highest allowed level (kWh) */
    public double getMaxLevel() {
        return battery.getSocMax() * battery.getSize();
    }

    /**
     * How much energy the battery can give to the grid in this hour.
     *
     * <p>It is the smaller of two limits: its power limit {@code pmax}, and
     * the energy it holds above its minimum level.</p>
     *
     * @return the most it can discharge now (kWh), never negative
     */
    public double maxDischarge() {
        double aboveMinimum = level - getMinLevel();
        double amount = Math.min(battery.getPmax(), aboveMinimum);
        // Tiny rounding errors of double arithmetic could give e.g. -0.0000000001.
        return Math.max(0, amount);
    }

    /**
     * How much energy the battery can take from the grid in this hour.
     *
     * <p>Because only {@code E × eff} is stored, filling the free space
     * {@code maxLevel − level} needs {@code (maxLevel − level) / eff} from the
     * grid. The power limit {@code pmax} also applies.</p>
     *
     * @return the most it can charge now (kWh taken from the grid), never negative
     */
    public double maxCharge() {
        double freeSpace = getMaxLevel() - level;
        double gridEnergyToFill = freeSpace / battery.getEff();
        double amount = Math.min(battery.getPmax(), gridEnergyToFill);
        return Math.max(0, amount);
    }

    /**
     * Gives energy to the grid. The caller must not ask for more than
     * {@link #maxDischarge()}.
     *
     * @param energy kWh delivered to the grid
     */
    public void discharge(double energy) {
        level = level - energy;
    }

    /**
     * Takes energy from the grid. The caller must not give more than
     * {@link #maxCharge()}. Only {@code energy × eff} is actually stored.
     *
     * @param energy kWh taken from the grid
     */
    public void charge(double energy) {
        level = level + energy * battery.getEff();
    }
}
