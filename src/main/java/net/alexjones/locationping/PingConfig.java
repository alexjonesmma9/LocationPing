package net.alexjones.locationping;

import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

public class PingConfig {
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("locationping.properties").toFile();
    private static final Properties properties = new Properties();

    public static String getServerUrl() {
        return properties.getProperty("server_url", "https://locationpingserv.onrender.com");
    }

    public static void setServerUrl(String url) {
        properties.setProperty("server_url", url);
        save();
    }

    // --- Session Data (Memory Only) ---
    private static String sessionToken = "";
    private static String sessionRole = ""; // USER or ADMIN
    public static String getSessionToken() { return sessionToken; }
    public static void setSessionToken(String t) { sessionToken = t; }
    public static String getSessionRole() { return sessionRole; }
    public static void setSessionRole(String r) { sessionRole = r; }

    // --- Configurable Settings ---

    public static int getMyPingDurationMinutes() {
         return Integer.parseInt(properties.getProperty("my_ping_duration", "5"));
    }
    public static void setMyPingDurationMinutes(int mins) {
        properties.setProperty("my_ping_duration", String.valueOf(mins));
    }

    public static int getStandardPingDurationMinutes() {
        return Integer.parseInt(properties.getProperty("standard_ping_duration", "10"));
    }
    public static void setStandardPingDurationMinutes(int mins) {
        properties.setProperty("standard_ping_duration", String.valueOf(mins));
    }

    public static int getMyPingColor() {
        return Integer.parseInt(properties.getProperty("my_ping_color", "16711935")); // 0xFF00FF
    }
    public static void setMyPingColor(int color) {
        properties.setProperty("my_ping_color", String.valueOf(color));
    }

    public static int getCoordPingColor() {
        return Integer.parseInt(properties.getProperty("coord_ping_color", "16755200")); // 0xFFAA00
    }
    public static void setCoordPingColor(int color) {
        properties.setProperty("coord_ping_color", String.valueOf(color));
    }

    // --- New Features ---
    public static boolean getReceivePings() {
        return Boolean.parseBoolean(properties.getProperty("receive_pings", "true"));
    }
    public static void setReceivePings(boolean val) {
        properties.setProperty("receive_pings", String.valueOf(val));
    }

    public static double getWaypointScale() {
        return Double.parseDouble(properties.getProperty("waypoint_scale", "1.0"));
    }
    public static void setWaypointScale(double val) {
        properties.setProperty("waypoint_scale", String.valueOf(val));
    }

    // Simple CSV list for ignored UUIDs
    public static String getIgnoredPings() {
        return properties.getProperty("ignored_pings", "");
    }
    public static void addIgnoredPing(String id) {
        if (isPingIgnored(id)) return; // Don't duplicate
        String current = getIgnoredPings();
        if (current.isEmpty()) properties.setProperty("ignored_pings", id);
        else properties.setProperty("ignored_pings", current + "," + id);
        save();
    }
    public static void removeIgnoredPing(String id) {
        String current = getIgnoredPings();
        if (current.isEmpty()) return;
        
        String[] parts = current.split(",");
        StringBuilder newString = new StringBuilder();
        boolean first = true;
        for (String p : parts) {
            if (!p.equals(id)) {
                if (!first) newString.append(",");
                newString.append(p);
                first = false;
            }
        }
        properties.setProperty("ignored_pings", newString.toString());
        save();
    }
    public static boolean isPingIgnored(String id) {
        String[] parts = getIgnoredPings().split(",");
        for (String p : parts) {
            if (p.equals(id)) return true;
        }
        return false;
    }

    public static void load() {
        if (CONFIG_FILE.exists()) {
            try (FileInputStream in = new FileInputStream(CONFIG_FILE)) {
                properties.load(in);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void save() {
        try (FileOutputStream out = new FileOutputStream(CONFIG_FILE)) {
            properties.store(out, "Location Ping Config");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
