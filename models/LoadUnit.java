package models;

/**
 * An existing electricity consumer (φορτίο), e.g. a village or a hotel.
 *
 * <p>Its demand in each hour is {@code scale × profile × 1000} kW, where the
 * profile value comes from the column named after its {@code category} in the
 * day's CSV file. The formula itself lives in {@code simulation.Production}.</p>
 */
public class LoadUnit extends Unit {
    /** Category name, e.g. "village". Must match a column of the CSV files. */
    private String category;
    /** How big this consumer is compared to the normalised profile. */
    private double scale;

    /**
     * Creates a load with the values read from island.json.
     *
     * @param id       unique id, e.g. "v1"
     * @param x        map column
     * @param y        map row
     * @param category load category, e.g. "village"
     * @param scale    size multiplier (&gt; 0)
     */
    public LoadUnit(String id, int x, int y, String category, double scale) {
        super(id, "LOAD", x, y);
        this.category = category;
        this.scale = scale;
    }

    /** @return the category name, e.g. "village" */
    public String getCategory() {
        return category;
    }

    /** @return the size multiplier */
    public double getScale() {
        return scale;
    }
}
