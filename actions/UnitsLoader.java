package actions;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import models.Battery;
import models.Item;
import models.Wind;
//κλάση που φορτώνει τις διαθέσιμες πηγές ενέργειας από το catalog.json
/**
 * Reads catalog.json: the list of things that can be built.
 *
 * <p>Each entry becomes an {@link Item}. Wind turbines and batteries have
 * extra fields, so they become the subclasses {@link Wind} and
 * {@link Battery}. A PV park needs nothing extra, so it stays a plain Item.</p>
 */
public class UnitsLoader {
    /**
     * Reads a catalog.json file.
     *
     * @param filePath path to catalog.json
     * @return the catalog items wrapped in an Inventory
     * @throws Exception with a clear message if the file is missing or broken
     */
    public static Inventory loadUnits(String filePath) throws Exception{
        String content;
        try{
            //διαβάζει το περιεχόμενο του αρχείου και το κάνει string
            content = new String(Files.readAllBytes(Paths.get(filePath)), StandardCharsets.UTF_8);
        }
        catch(Exception e){
            throw new Exception("catalog.json: file not found (" + filePath + ")");
        }
        JSONObject json;
        try{
            //κάνει το περιεχόμενο του αρχείου αντικείμενο json
            json = new JSONObject(content);
        }
        catch(JSONException e){
            throw new Exception("catalog.json: not valid JSON (" + e.getMessage() + ")");
        }

        // Which item we are reading, for error messages (see Loader).
        String element = "items";
        try{

            JSONArray itemsArray = json.getJSONArray("items");
            //φτιάχνει λίστα με τα αντικείμενα και τις ιδιοτητές τους
            ArrayList<Item>items = new ArrayList<Item>();

            for(int i = 0; i<itemsArray.length(); i++){
                element = "items[" + i + "]";
                JSONObject item = itemsArray.getJSONObject(i);
                String id = item.getString("id");
                element = "item " + id;
                String type = item.getString("type");
                double size = item.getDouble("size");
                double capex = item.getDouble("capex");
                int life = item.getInt("life");

                switch (type) {
                    case "WIND":
                        double cutin = item.getDouble("cutin");
                        double rated = item.getDouble("rated");
                        double cutout = item.getDouble("cutout");
                        items.add(new Wind(id, type, capex, size, life, cutin, rated, cutout));
                        break;

                    case "BATTERY":
                        double pmax = item.getDouble("pmax");
                        double eff = item.getDouble("eff");
                        double socMin = item.getDouble("soc_min");
                        double socMax = item.getDouble("soc_max");
                        items.add(new Battery(id, type, capex, size, life, pmax, eff, socMin, socMax));
                        break;

                    case "PV":
                        // A PV park only needs the common fields (size = rated power).
                        items.add(new Item(id, type, capex, size, life));
                        break;

                    default:
                        // Unknown type: kept as a plain Item, the validator reports it.
                        items.add(new Item(id, type, capex, size, life));
                        break;
                }
            }


            return(new Inventory(items));
        }
        catch(JSONException e){
            throw new Exception("catalog.json, " + element + ": " + e.getMessage());
        }
    }
}
