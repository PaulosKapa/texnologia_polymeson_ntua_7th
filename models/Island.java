package models;

import java.util.ArrayList;
//κλάση για φόρτωση του νησιού (τις παραμέτρους τις παίρνει από το loader.java)
public class Island {
    String name;
    int width;
    int height;
    double budget;
    ArrayList<String> map;
    ArrayList<Unit> units;
    ArrayList<Site> sites;
    
    public Island(String name,
                  int width,
                  int height,
                  double budget,
                  ArrayList<String> map,
                  ArrayList<Unit> units,
                  ArrayList<Site> sites){

        this.name = name;
        this.width = width;
        this.height = height;
        this.budget = budget;
        this.map = map;
        this.units = units;
        this.sites =sites;

    }
    public String getName(){
        return name;
    }
    public int getWidth(){
        return width;
    }
    public int getHeight(){
        return height;
    }
    public double getBudget(){
        return budget;
    }
    public ArrayList<String> getMap(){
        return map;
    }
    public ArrayList<Unit> getUnits(){
        return units;
    }
    public ArrayList<Site> getSites(){
        return sites;
    }

    /**
     * Returns the terrain letter of one map cell.
     *
     * <p>The map is stored as one long list of letters, row after row
     * (that is how Loader builds it). Row y starts at position
     * {@code y * width}, so cell (x, y) is at position {@code y * width + x}.</p>
     *
     * @param x column (0 = left)
     * @param y row (0 = top)
     * @return '~' sea, '.' land, '^' mountain or 'H' settlement
     */
    public char getTerrain(int x, int y){
        String letter = map.get(y * width + x);
        return letter.charAt(0);
    }

    /**
     * Finds the diesel station among the existing units.
     *
     * @return the diesel unit, or null if the island has none
     */
    public DieselUnit getDiesel(){
        for (Unit unit : units) {
            // "instanceof" asks: is this Unit object actually a DieselUnit?
            if (unit instanceof DieselUnit) {
                return (DieselUnit) unit;
            }
        }
        return null;
    }

    /**
     * Collects all the loads (villages, hotels, ...) among the existing units.
     *
     * @return a new list containing only the LoadUnit objects
     */
    public ArrayList<LoadUnit> getLoads(){
        ArrayList<LoadUnit> loads = new ArrayList<>();
        for (Unit unit : units) {
            if (unit instanceof LoadUnit) {
                loads.add((LoadUnit) unit);
            }
        }
        return loads;
    }
}
