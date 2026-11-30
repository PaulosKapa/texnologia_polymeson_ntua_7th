package optimizer;

import java.util.ArrayList;

import models.Item;
import models.Scenario;
import models.Site;

/**
 * Lists, for every site, what may be built there. A plan picks one option
 * per site, so this describes every possible plan.
 *
 * <pre>
 *   site s1 (allowed: WIND)        →  [nothing, w150]
 *   site s3 (allowed: PV, BATTERY) →  [nothing, pv100, pv200, b300]
 * </pre>
 * <p>"nothing" is stored as {@code null}. The same catalog item may appear
 * for several sites (the guide allows building it more than once).</p>
 */
public class SearchSpace {
    /** options.get(i) = the possible choices for site i; the first is always null. */
    private ArrayList<ArrayList<Item>> options = new ArrayList<>();

    /**
     * Builds the option lists from the scenario's sites and catalog.
     *
     * @param scenario the scenario
     */
    public SearchSpace(Scenario scenario) {
        for (Site site : scenario.getIsland().getSites()) {
            ArrayList<Item> siteOptions = new ArrayList<>();
            siteOptions.add(null);   // "build nothing" is always possible
            for (Item item : scenario.getCatalog()) {
                if (site.getAllowed().contains(item.getType())) {
                    siteOptions.add(item);
                }
            }
            options.add(siteOptions);
        }
    }

    /** @return how many sites there are */
    public int getSiteCount() {
        return options.size();
    }

    /**
     * @param siteIndex position of the site
     * @return its options; index 0 is null ("nothing")
     */
    public ArrayList<Item> getOptions(int siteIndex) {
        return options.get(siteIndex);
    }

    /**
     * How many different plans exist (ignoring the budget): the product of the
     * number of options of every site. Scenario a: 2·2·4·3·2·4 = 384.
     *
     * <p>Returned as a double because for big islands the number can be larger
     * than what a long can hold.</p>
     *
     * @return the number of possible plans
     */
    public double countAllPlans() {
        double count = 1;
        for (ArrayList<Item> siteOptions : options) {
            count = count * siteOptions.size();
        }
        return count;
    }
}
