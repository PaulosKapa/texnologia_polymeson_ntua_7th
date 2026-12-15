package tests;

import java.io.File;

import actions.DaysLoader;
import actions.ScenarioLoader;
import models.Battery;
import models.Day;
import models.DieselUnit;
import models.Item;
import models.Scenario;

/** Tests that the given scenarios load completely, and that errors name the problem. */
public class LoaderTest {

    public static void run() throws Exception {
        Check.section("Loading");

        // ---- Scenario a ----
        Scenario a = ScenarioLoader.load(new File("medialab/scenarios/a"));
        Check.isTrue("a: id is the folder name", a.getId().equals("a"));
        Check.equal("a: 6 sites", 6, a.getIsland().getSites().size());
        Check.equal("a: 4 catalog items", 4, a.getCatalog().size());
        Check.equal("a: 4 days", 4, a.getDays().size());
        Check.equal("a: weights add up to 365", 365, sumOfWeights(a));
        Check.equal("a: 2 loads", 2, a.getIsland().getLoads().size());

        DieselUnit diesel = a.getIsland().getDiesel();
        Check.equal("a: diesel pmin", 100, diesel.getPmin());
        Check.equal("a: diesel pmax", 700, diesel.getPmax());
        Check.equal("a: diesel start cost", 30, diesel.getStart());

        Battery b300 = (Battery) findItem(a, "b300");
        Check.equal("a: battery soc_min", 0.1, b300.getSocMin());
        Check.equal("a: battery soc_max", 0.95, b300.getSocMax());

        // ---- Scenario b ----
        Scenario b = ScenarioLoader.load(new File("medialab/scenarios/b"));
        Check.equal("b: 8 sites", 8, b.getIsland().getSites().size());
        Check.equal("b: 5 catalog items", 5, b.getCatalog().size());
        Check.equal("b: 6 days", 6, b.getDays().size());
        Check.equal("b: weights add up to 365", 365, sumOfWeights(b));
        Check.isTrue("b: days have a 'hotel' column", b.getDays().get(0).hasCategory("hotel"));

        // ---- The tiny hand-made scenario ----
        Scenario tiny = ScenarioLoader.load(new File("tests/data/tiny"));
        Check.isTrue("tiny: terrain (1,0) is a mountain", tiny.getIsland().getTerrain(1, 0) == '^');
        Check.isTrue("tiny: terrain (1,1) is a settlement", tiny.getIsland().getTerrain(1, 1) == 'H');
        Day day = tiny.getDays().get(0);
        Check.equal("tiny: solar at 06:00", 1.0, day.getSolar(6));
        Check.equal("tiny: solar at 05:00", 0.0, day.getSolar(5));

        // ---- Errors must say which file (and line) is wrong ----
        String message = errorMessageOf(new File("tests/data/does_not_exist"));
        Check.isTrue("missing folder: error mentions island.json", message.contains("island.json"));

        message = "";
        try {
            DaysLoader.loadDays(new File("tests/data/bad_days"));
        } catch (Exception e) {
            message = e.getMessage();
        }
        // In bad.csv the value "abc" is on the row of hour 3 = line 5 of the file.
        Check.isTrue("bad CSV: error names file and line 5 (" + message + ")",
                message.contains("bad.csv") && message.contains("line 5"));
    }

    private static int sumOfWeights(Scenario scenario) {
        int sum = 0;
        for (Day day : scenario.getDays()) {
            sum = sum + day.getWeight();
        }
        return sum;
    }

    private static Item findItem(Scenario scenario, String id) {
        for (Item item : scenario.getCatalog()) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    /** Tries to load a folder and returns the error message ("" if it loaded). */
    private static String errorMessageOf(File folder) {
        try {
            ScenarioLoader.load(folder);
            return "";
        } catch (Exception e) {
            return e.getMessage();
        }
    }
}
