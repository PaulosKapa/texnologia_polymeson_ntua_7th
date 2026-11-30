package models;

import java.io.File;
import java.util.ArrayList;

/**
 * Everything that describes one problem to solve (σενάριο), in one object.
 *
 * <p>A scenario folder (e.g. medialab/scenarios/a/) contains island.json,
 * catalog.json and days/. After loading, all three live here, so the rest of
 * the program can pass around a single Scenario instead of three things.</p>
 *
 * <p>A Scenario is the fixed <b>question</b>. A {@link Plan} is one possible
 * <b>answer</b>.</p>
 */
public class Scenario {
    /** The folder it was loaded from (also used to save it back). */
    private File folder;
    /** Map, budget, diesel, loads and candidate sites (island.json). */
    private Island island;
    /** What can be built (catalog.json). */
    private ArrayList<Item> catalog;
    /** The representative days (days/ folder). */
    private ArrayList<Day> days;

    /**
     * Creates a scenario from already-loaded parts. See actions.ScenarioLoader.
     *
     * @param folder  the scenario folder
     * @param island  contents of island.json
     * @param catalog contents of catalog.json
     * @param days    contents of the days/ folder
     */
    public Scenario(File folder, Island island, ArrayList<Item> catalog, ArrayList<Day> days) {
        this.folder = folder;
        this.island = island;
        this.catalog = catalog;
        this.days = days;
    }

    /** @return the scenario id, which is its folder name (e.g. "a") */
    public String getId() {
        return folder.getName();
    }

    /** @return the folder the scenario was loaded from */
    public File getFolder() {
        return folder;
    }

    /** @return the island (map, budget, units, sites) */
    public Island getIsland() {
        return island;
    }

    /** @return the catalog items that can be built */
    public ArrayList<Item> getCatalog() {
        return catalog;
    }

    /** @return the representative days */
    public ArrayList<Day> getDays() {
        return days;
    }
}
