package actions;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import models.DieselUnit;
import models.Island;
import models.LoadUnit;
import models.Site;
import models.Unit;

//κλάση για να διαχειριστεί την φόρτωση του αρχείου island.json
/**
 * Reads island.json into an {@link Island} object.
 *
 * <p>This class only <b>reads</b>: if a field is missing or has the wrong type
 * it stops and says which file and which element. Checking the rules of the
 * guide (e.g. "no unit on the sea") is a separate step.</p>
 */
public class Loader {
    /**
     * Reads an island.json file.
     *
     * @param filePath path to island.json
     * @return the island
     * @throws Exception with a clear message if the file is missing or broken
     */
    public static Island loadMap(String filePath) throws Exception{
        String content;
        try{
            //βρίσκει το περιεχόμενο του αρχείου και το μετατρέπει σε string
            // (UTF-8 because the files contain Greek, e.g. "Νήσος Άλφα")
            content = new String(Files.readAllBytes(Paths.get(filePath)), StandardCharsets.UTF_8);
        }
        catch(Exception e){
            throw new Exception("island.json: file not found (" + filePath + ")");
        }
        JSONObject json;
        try{
            //φτιάχνει καιούριο json αντικείμενο από το περιεχόμενο του αρχείου
            json = new JSONObject(content);
        }
        catch(JSONException e){
            throw new Exception("island.json: not valid JSON (" + e.getMessage() + ")");
        }

        // We remember which part of the file we are reading. If a field is
        // missing, the error message can then say e.g. "unit d1" instead of
        // only "error".
        String element = "top-level fields";
        try{
            //οι μεταβλητές για το νησί που περιέχει το αρχείο island.json
            String name = json.getString("name");
            int width = json.getInt("width");
            int height = json.getInt("height");
            double budget = json.getDouble("budget");

            //δημιουργούμε μια λίστα να περιέχει όλα τα σημεία του χάρτη, με την πληροφορία του εδάφους τους.
            element = "map";
            JSONArray mapArray = json.getJSONArray("map");
            if(mapArray.length() != height){
                throw new Exception("island.json, map: has " + mapArray.length()
                        + " rows but height is " + height);
            }

            ArrayList<String>mapLetters = new ArrayList<String>();
            for(int i = 0; i < mapArray.length(); i++){
                String l = mapArray.getString(i);
                if(l.length() != width ){
                    throw new Exception("island.json, map row " + i + ": has " + l.length()
                            + " characters but width is " + width);
                }

                for(int j = 0; j< l.length(); j++){
                    mapLetters.add(String.valueOf(l.charAt(j)));
                }
            }

            //μία λίστα που περιέχει όλες τις ήδη εκατεστημένες περιοχές και τις πληροφοριές τους
            JSONArray units = json.getJSONArray("units");
            ArrayList<Unit> unitObjects = new ArrayList<Unit>();
            for(int i = 0; i<units.length(); i++){
                element = "units[" + i + "]";
                JSONObject unit = units.getJSONObject(i);
                String id = unit.getString("id");
                element = "unit " + id;
                unitObjects.add(readUnit(unit, id));
            }
            //λίστα που περιέχει τα κομμάτια του νησιού που μπορούν να εγκαταστηθούν οι διαθέσιμες πηγές ενέργειας.
            JSONArray sites = json.getJSONArray("sites");
            ArrayList<Site> siteObjects = new ArrayList<Site>();
            for(int i = 0; i<sites.length(); i++){
                element = "sites[" + i + "]";
                JSONObject site = sites.getJSONObject(i);
                String id = site.getString("id");
                element = "site " + id;
                int x = site.getInt("x");
                int y = site.getInt("y");
                //μια λίστα με το τι πηγή ενέργειας επιτρέπεται σε κάθε περιοχή
                JSONArray allowedArray = site.getJSONArray("allowed");
                ArrayList<String> allowedItems = new ArrayList<>();
                for(int j = 0; j<allowedArray.length(); j++){
                    allowedItems.add(allowedArray.getString(j));
                }
                siteObjects.add(new Site(id, x, y, allowedItems));
            }

            return(new Island(name, width, height, budget, mapLetters, unitObjects, siteObjects));
        }
        catch(JSONException e){
            // e.getMessage() from the JSON library says which field, e.g.
            // JSONObject["pmin"] not found.
            throw new Exception("island.json, " + element + ": " + e.getMessage());
        }
    }

    /**
     * Builds the right kind of Unit from one entry of the "units" array.
     * A DIESEL entry becomes a DieselUnit, a LOAD entry becomes a LoadUnit,
     * each with its own extra fields.
     *
     * @param unit the JSON object of one unit
     * @param id   its id (already read by the caller)
     * @return the unit object
     * @throws JSONException if a required field is missing or has the wrong type
     */
    private static Unit readUnit(JSONObject unit, String id) throws JSONException {
        String type = unit.getString("type");
        int x = unit.getInt("x");
        int y = unit.getInt("y");

        if (type.equals("DIESEL")) {
            return new DieselUnit(id, x, y,
                    unit.getDouble("pmin"),
                    unit.getDouble("pmax"),
                    unit.getDouble("fuel"),
                    unit.getDouble("co2"),
                    unit.getDouble("start"));
        }
        if (type.equals("LOAD")) {
            return new LoadUnit(id, x, y,
                    unit.getString("category"),
                    unit.getDouble("scale"));
        }
        // Unknown type: keep it as a plain Unit. The validator reports it.
        return new Unit(id, type, x, y);
    }
}
