package models;

import java.util.ArrayList;

/**
 * A plan (σχέδιο): for every candidate site, what we build there.
 *
 * <p>It is stored as a simple array with one slot per site:</p>
 * <pre>
 *   choices[0] = item built on the 1st site of island.json (or null)
 *   choices[1] = item built on the 2nd site               (or null)
 *   ...
 * </pre>
 * <p>{@code null} means "build nothing here". The slot number is the site's
 * position in {@code island.getSites()}. That order matters: the guide says
 * several batteries are used in the order their sites appear.</p>
 *
 * <p>A Plan does not know whether it is good. That is the job of
 * {@code simulation.PlanEvaluator}.</p>
 */
public class Plan {
    /** choices[i] = the catalog item built on site i, or null for nothing. */
    private Item[] choices;

    /**
     * Creates an empty plan: nothing built anywhere.
     *
     * @param siteCount how many candidate sites the island has
     */
    public Plan(int siteCount) {
        // A new array of objects starts filled with null = "nothing built".
        this.choices = new Item[siteCount];
    }

    /** @return how many sites this plan has slots for */
    public int getSiteCount() {
        return choices.length;
    }

    /**
     * @param siteIndex position of the site in island.getSites()
     * @return the item built there, or null for nothing
     */
    public Item getChoice(int siteIndex) {
        return choices[siteIndex];
    }

    /**
     * Decides what is built on one site.
     *
     * @param siteIndex position of the site in island.getSites()
     * @param item      the catalog item to build, or null for nothing
     */
    public void setChoice(int siteIndex, Item item) {
        choices[siteIndex] = item;
    }

    /**
     * Adds up the purchase cost (capex) of everything built.
     * A plan is only allowed if this is not above the island's budget.
     *
     * @return total investment (€)
     */
    public double getInvestment() {
        double total = 0;
        for (Item item : choices) {
            if (item != null) {
                total = total + item.getCapex();
            }
        }
        return total;
    }

    /**
     * Makes an independent copy. Changing the copy does not change this plan.
     * (The Item objects themselves are shared, which is fine: catalog items
     * never change.)
     *
     * @return a new Plan with the same choices
     */
    public Plan copy() {
        Plan copy = new Plan(choices.length);
        for (int i = 0; i < choices.length; i++) {
            copy.choices[i] = this.choices[i];
        }
        return copy;
    }

    /**
     * A short human-readable description, e.g. {@code "s1=w150, s3=b300"}.
     *
     * @param sites the island's sites (to turn slot numbers into site ids)
     * @return the description, or "nothing built" for an empty plan
     */
    public String describe(ArrayList<Site> sites) {
        String text = "";
        for (int i = 0; i < choices.length; i++) {
            if (choices[i] != null) {
                if (!text.isEmpty()) {
                    text = text + ", ";
                }
                text = text + sites.get(i).getId() + "=" + choices[i].getId();
            }
        }
        if (text.isEmpty()) {
            return "nothing built";
        }
        return text;
    }
}
