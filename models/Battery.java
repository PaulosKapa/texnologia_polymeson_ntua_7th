package models;
//κλάση για μπαταρίες
/**
 * A battery that can be bought from the catalog.
 *
 * <p>For a battery, {@code size} (inherited from {@link Item}) is its capacity
 * in kWh. The charge level during a simulated day is NOT stored here, because
 * the same catalog battery can be built on several sites, each with its own
 * level. That changing level lives in {@code simulation.BatteryState}.</p>
 */
public class Battery extends Item {
    /** Maximum charge or discharge energy per hour (kW). */
    double pmax;
    /** Charging efficiency (0..1): charging with E stores E × eff. */
    double eff;
    /** Lowest allowed level, as a fraction of the capacity (0..1). */
    double socMin;
    /** Highest allowed level, as a fraction of the capacity (0..1). */
    double socMax;

    public Battery(String id,
                String type,
                double capex,
                double size,
                int life,
                double pmax,
                double eff,
                double socMin,
                double socMax){
                    super(id, type, capex, size, life);
                    this.pmax = pmax;
                    this.eff = eff;
                    this.socMin = socMin;
                    this.socMax = socMax;
                }
    
    public double getPmax(){
        return pmax;
    }
    
    public double getEff(){
        return eff;
    }

    /** @return lowest allowed level as a fraction of capacity (soc_min) */
    public double getSocMin(){
        return socMin;
    }

    /** @return highest allowed level as a fraction of capacity (soc_max) */
    public double getSocMax(){
        return socMax;
    }

    public String getDetails() {
        return super.getDetails() + "\nPmax: " + getPmax() + "\nEff: " + getEff()
                + "\nSoc min: " + getSocMin() + "\nSoc max: " + getSocMax();
    }
}
