package actions;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import org.json.JSONException;
import org.json.JSONObject;

import models.Day;

/**
 * Reads the days/ folder of a scenario: weights.json and the CSV files it lists.
 *
 * <p>weights.json looks like this:</p>
 * <pre>
 *   { "weights": { "winter.csv": 90, "summer.csv": 92, ... } }
 * </pre>
 * <p>and each CSV file looks like this (header + exactly 24 rows):</p>
 * <pre>
 *   hour,solar,wind_ms,village,hotel
 *   0,0.000,9.9,0.276,0.193
 *   ...
 * </pre>
 * <p>Columns are found <b>by their header name</b>, not by position (the guide
 * says the order after the first three columns is not fixed). Every column
 * other than hour/solar/wind_ms is a load category profile.</p>
 */
public class DaysLoader {

    /**
     * Reads weights.json and every CSV file it mentions.
     *
     * @param daysFolder the scenario's days/ folder
     * @return one Day per CSV file, sorted by file name
     * @throws Exception with a clear message (file, line) if something is wrong
     */
    public static ArrayList<Day> loadDays(File daysFolder) throws Exception {
        File weightsFile = new File(daysFolder, "weights.json");
        JSONObject weights;
        try {
            String content = new String(Files.readAllBytes(weightsFile.toPath()), StandardCharsets.UTF_8);
            weights = new JSONObject(content).getJSONObject("weights");
        } catch (JSONException e) {
            throw new Exception("days/weights.json: " + e.getMessage());
        } catch (Exception e) {
            throw new Exception("days/weights.json: file not found (" + weightsFile.getPath() + ")");
        }

        // The JSON library does not remember the order of the keys, so we sort
        // the file names alphabetically. That way the days always come in the
        // same order (the order does not change any result, only the display).
        ArrayList<String> fileNames = new ArrayList<>(weights.keySet());
        Collections.sort(fileNames);

        ArrayList<Day> days = new ArrayList<>();
        for (String fileName : fileNames) {
            int weight;
            try {
                weight = weights.getInt(fileName);
            } catch (JSONException e) {
                throw new Exception("days/weights.json, " + fileName + ": weight is not a number");
            }
            days.add(loadCsv(new File(daysFolder, fileName), weight));
        }
        return days;
    }

    /**
     * Reads one CSV file into a Day.
     *
     * @param csvFile the file
     * @param weight  its weight from weights.json
     * @return the day
     * @throws Exception with the file name and line number if something is wrong
     */
    private static Day loadCsv(File csvFile, int weight) throws Exception {
        String fileName = "days/" + csvFile.getName();

        // 1. Read all lines of the file into a list of Strings.
        List<String> lines;
        try {
            lines = new ArrayList<>(Files.readAllLines(csvFile.toPath(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new Exception(fileName + ": file not found (it is listed in weights.json)");
        }
        // Ignore empty lines at the end of the file (a common harmless thing).
        while (!lines.isEmpty() && lines.get(lines.size() - 1).trim().isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        if (lines.isEmpty()) {
            throw new Exception(fileName + ": file is empty");
        }

        // 2. The first line is the header: the names of the columns.
        String[] header = splitLine(lines.get(0));
        int hourColumn = findColumn(header, "hour", fileName);
        int solarColumn = findColumn(header, "solar", fileName);
        int windColumn = findColumn(header, "wind_ms", fileName);

        // 3. After the header there must be exactly 24 rows, one per hour.
        int dataRows = lines.size() - 1;
        if (dataRows != Day.HOURS) {
            throw new Exception(fileName + ": has " + dataRows + " hour rows, expected " + Day.HOURS);
        }

        // 4. Prepare the arrays that we will fill, one value per hour.
        double[] solar = new double[Day.HOURS];
        double[] windMs = new double[Day.HOURS];
        // Every other column is a load category, e.g. "village" -> 24 values.
        HashMap<String, double[]> profiles = new HashMap<>();
        for (int c = 0; c < header.length; c++) {
            if (c != hourColumn && c != solarColumn && c != windColumn) {
                profiles.put(header[c], new double[Day.HOURS]);
            }
        }

        // 5. Read the 24 rows.
        for (int hour = 0; hour < Day.HOURS; hour++) {
            // lines.get(0) is the header, so hour h is at lines.get(h + 1).
            // People count file lines from 1, so that is "line h + 2".
            int lineNumber = hour + 2;
            String[] cells = splitLine(lines.get(hour + 1));
            if (cells.length != header.length) {
                throw new Exception(fileName + ", line " + lineNumber + ": has " + cells.length
                        + " values but the header has " + header.length + " columns");
            }

            // The hour column must be 0, 1, 2, ... in order.
            double hourValue = parseNumber(cells[hourColumn], fileName, lineNumber, "hour");
            if (hourValue != hour) {
                throw new Exception(fileName + ", line " + lineNumber + ": hour should be " + hour);
            }

            solar[hour] = parseNumber(cells[solarColumn], fileName, lineNumber, "solar");
            windMs[hour] = parseNumber(cells[windColumn], fileName, lineNumber, "wind_ms");
            for (int c = 0; c < header.length; c++) {
                if (profiles.containsKey(header[c])) {
                    profiles.get(header[c])[hour] = parseNumber(cells[c], fileName, lineNumber, header[c]);
                }
            }
        }

        return new Day(csvFile.getName(), weight, solar, windMs, profiles);
    }

    /**
     * Splits one CSV line at the commas and removes spaces around each value.
     * Also removes the invisible "BOM" character some editors put at the very
     * start of a UTF-8 file, so that "hour" is still recognised.
     */
    private static String[] splitLine(String line) {
        String[] parts = line.replace("﻿", "").split(",");
        for (int i = 0; i < parts.length; i++) {
            parts[i] = parts[i].trim();
        }
        return parts;
    }

    /**
     * Finds the position of a column by its name.
     *
     * @throws Exception if the header has no such column
     */
    private static int findColumn(String[] header, String name, String fileName) throws Exception {
        for (int i = 0; i < header.length; i++) {
            if (header[i].equals(name)) {
                return i;
            }
        }
        throw new Exception(fileName + ": missing column '" + name + "'");
    }

    /**
     * Turns text like "0.356" into a number.
     *
     * @throws Exception naming the file, line and column if the text is not a number
     */
    private static double parseNumber(String text, String fileName, int lineNumber, String column)
            throws Exception {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new Exception(fileName + ", line " + lineNumber + ", column " + column
                    + ": '" + text + "' is not a number");
        }
    }
}
