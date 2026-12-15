package actions;

import java.io.File;
import java.util.ArrayList;

import models.Day;
import models.Island;
import models.Item;
import models.Scenario;

/**
 * Loads a whole scenario folder (e.g. medialab/scenarios/a/) in one call.
 *
 * <p>It does not read anything itself: it asks the three specialised loaders
 * to read their file and then puts the results together in a
 * {@link Scenario}.</p>
 * <pre>
 *   island.json   →  Loader.loadMap        →  Island
 *   catalog.json  →  UnitsLoader.loadUnits →  list of Item
 *   days/         →  DaysLoader.loadDays   →  list of Day
 * </pre>
 */
public class ScenarioLoader {

    /**
     * Loads a scenario folder.
     *
     * @param scenarioFolder the folder, e.g. new File("medialab/scenarios/a")
     * @return the loaded scenario
     * @throws Exception with a message naming the file and element at fault
     */
    public static Scenario load(File scenarioFolder) throws Exception {
        Island island = Loader.loadMap(new File(scenarioFolder, "island.json").getPath());
        ArrayList<Item> catalog =
                UnitsLoader.loadUnits(new File(scenarioFolder, "catalog.json").getPath()).getInventory();
        ArrayList<Day> days = DaysLoader.loadDays(new File(scenarioFolder, "days"));

        // TODO step 7: run ScenarioValidator here (the 11 checks of the guide)
        // and refuse to load the scenario if it finds any error.

        return new Scenario(scenarioFolder, island, catalog, days);
    }
}
