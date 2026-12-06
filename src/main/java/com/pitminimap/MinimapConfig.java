package com.pitminimap;

import java.awt.Color;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class MinimapConfig {

    public static class Waypoint {
        public String name;
        public int x, y, z;

        public Waypoint(String name, int x, int y, int z) {
            this.name = name;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public int color() {
            float hue = (Math.abs(name.toLowerCase().hashCode()) % 360) / 360f;
            return Color.HSBtoRGB(hue, 0.65f, 1f) | 0xFF000000;
        }
    }

    public boolean enabled = true;
    public boolean rotate = true;        // rotate map with player (false = north-up)
    public boolean showCoords = true;
    public boolean pitOnly = true;       // only draw when the scoreboard says THE HYPIXEL PIT
    public boolean shade = true;         // height shading on terrain
    public boolean showWaypoints = true;
    public int size = 100;               // map size in GUI pixels
    public int corner = 1;               // 0=TL 1=TR 2=BL 3=BR
    public int zoom = 48;                // blocks visible in each direction from the player
    public float opacity = 0.85f;
    public final List<Waypoint> waypoints = new ArrayList<Waypoint>();

    private final File file;

    public MinimapConfig(File file) {
        this.file = file;
        load();
    }

    public void load() {
        if (!file.exists()) return;
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            p.load(in);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            rotate = Boolean.parseBoolean(p.getProperty("rotate", "true"));
            showCoords = Boolean.parseBoolean(p.getProperty("showCoords", "true"));
            pitOnly = Boolean.parseBoolean(p.getProperty("pitOnly", "true"));
            shade = Boolean.parseBoolean(p.getProperty("shade", "true"));
            showWaypoints = Boolean.parseBoolean(p.getProperty("showWaypoints", "true"));
            size = clamp(Integer.parseInt(p.getProperty("size", "100")), 60, 200);
            corner = clamp(Integer.parseInt(p.getProperty("corner", "1")), 0, 3);
            zoom = clamp(Integer.parseInt(p.getProperty("zoom", "48")), 12, 160);
            opacity = Math.max(0.2f, Math.min(1f, Float.parseFloat(p.getProperty("opacity", "0.85"))));
            waypoints.clear();
            for (int i = 0; p.containsKey("wp." + i); i++) {
                String[] s = p.getProperty("wp." + i).split("\\|");
                if (s.length == 4) {
                    waypoints.add(new Waypoint(s[0], Integer.parseInt(s[1]),
                            Integer.parseInt(s[2]), Integer.parseInt(s[3])));
                }
            }
        } catch (Exception e) {
            System.err.println("[PitMinimap] Failed to load config: " + e);
        }
    }

    public void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("rotate", String.valueOf(rotate));
        p.setProperty("showCoords", String.valueOf(showCoords));
        p.setProperty("pitOnly", String.valueOf(pitOnly));
        p.setProperty("shade", String.valueOf(shade));
        p.setProperty("showWaypoints", String.valueOf(showWaypoints));
        p.setProperty("size", String.valueOf(size));
        p.setProperty("corner", String.valueOf(corner));
        p.setProperty("zoom", String.valueOf(zoom));
        p.setProperty("opacity", String.valueOf(opacity));
        for (int i = 0; i < waypoints.size(); i++) {
            Waypoint w = waypoints.get(i);
            p.setProperty("wp." + i, w.name.replace("|", "") + "|" + w.x + "|" + w.y + "|" + w.z);
        }
        try {
            file.getParentFile().mkdirs();
            try (FileOutputStream out = new FileOutputStream(file)) {
                p.store(out, "Pit Minimap config");
            }
        } catch (IOException e) {
            System.err.println("[PitMinimap] Failed to save config: " + e);
        }
    }

    public Waypoint find(String name) {
        for (Waypoint w : waypoints) if (w.name.equalsIgnoreCase(name)) return w;
        return null;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
