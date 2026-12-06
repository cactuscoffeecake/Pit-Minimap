package com.pitminimap;

import java.awt.Color;
import java.io.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class MinimapConfig {

    public static final int MARGIN = 6;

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
    public boolean showCoords = true;
    public boolean pitOnly = true;       // only draw when the scoreboard says THE HYPIXEL PIT
    public boolean shade = true;         // height shading on terrain
    public boolean showWaypoints = true;
    public float opacity = 0.9f;

    // --- size & position ---
    public int size = 130;               // map size in GUI pixels (60-300)
    public float posX = 1f;              // 0 = left edge, 1 = right edge
    public float posY = 0f;              // 0 = top edge,  1 = bottom edge

    // --- full map: when zoom >= radius the whole Pit is shown, fixed and north-up ---
    public boolean hasCenter = false;
    public int centerX = 0, centerZ = 0; // middle of the Pit map
    public int radius = 100;             // blocks from center to the map edge (20-300)

    // --- zoom: blocks shown from the map edge to the center. Below `radius` the map follows you
    //     (arrow centered); at or above `radius` the whole Pit is shown and the arrow moves. ---
    public boolean rotate = false;
    public int zoom = 100;

    public boolean isFull() {
        return zoom >= radius;
    }

    public final List<Waypoint> waypoints = new ArrayList<Waypoint>();

    private final File file;

    public MinimapConfig(File file) {
        this.file = file;
        load();
    }

    /** Top-left GUI-pixel position of the map for the given scaled screen size. */
    public int[] origin(int screenW, int screenH) {
        int rangeX = Math.max(0, screenW - size - 2 * MARGIN);
        int rangeY = Math.max(0, screenH - size - 2 * MARGIN);
        return new int[]{MARGIN + Math.round(posX * rangeX), MARGIN + Math.round(posY * rangeY)};
    }

    /** Set position from a top-left GUI-pixel location (used by the drag editor). */
    public void setOrigin(int x, int y, int screenW, int screenH) {
        int rangeX = Math.max(1, screenW - size - 2 * MARGIN);
        int rangeY = Math.max(1, screenH - size - 2 * MARGIN);
        posX = clampF((x - MARGIN) / (float) rangeX, 0f, 1f);
        posY = clampF((y - MARGIN) / (float) rangeY, 0f, 1f);
    }

    public void load() {
        if (!file.exists()) return;
        Properties p = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            p.load(in);
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            showCoords = Boolean.parseBoolean(p.getProperty("showCoords", "true"));
            pitOnly = Boolean.parseBoolean(p.getProperty("pitOnly", "true"));
            shade = Boolean.parseBoolean(p.getProperty("shade", "true"));
            showWaypoints = Boolean.parseBoolean(p.getProperty("showWaypoints", "true"));
            opacity = clampF(Float.parseFloat(p.getProperty("opacity", "0.9")), 0.2f, 1f);
            size = clamp(Integer.parseInt(p.getProperty("size", "130")), 60, 300);
            posX = clampF(Float.parseFloat(p.getProperty("posX", "1")), 0f, 1f);
            posY = clampF(Float.parseFloat(p.getProperty("posY", "0")), 0f, 1f);
            hasCenter = Boolean.parseBoolean(p.getProperty("hasCenter", "false"));
            centerX = Integer.parseInt(p.getProperty("centerX", "0"));
            centerZ = Integer.parseInt(p.getProperty("centerZ", "0"));
            radius = clamp(Integer.parseInt(p.getProperty("radius", "100")), 20, 300);
            rotate = Boolean.parseBoolean(p.getProperty("rotate", "false"));
            zoom = clamp(Integer.parseInt(p.getProperty("zoom", "100")), 12, 300);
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
        p.setProperty("showCoords", String.valueOf(showCoords));
        p.setProperty("pitOnly", String.valueOf(pitOnly));
        p.setProperty("shade", String.valueOf(shade));
        p.setProperty("showWaypoints", String.valueOf(showWaypoints));
        p.setProperty("opacity", String.valueOf(opacity));
        p.setProperty("size", String.valueOf(size));
        p.setProperty("posX", String.valueOf(posX));
        p.setProperty("posY", String.valueOf(posY));
        p.setProperty("hasCenter", String.valueOf(hasCenter));
        p.setProperty("centerX", String.valueOf(centerX));
        p.setProperty("centerZ", String.valueOf(centerZ));
        p.setProperty("radius", String.valueOf(radius));
        p.setProperty("rotate", String.valueOf(rotate));
        p.setProperty("zoom", String.valueOf(zoom));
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

    public static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static float clampF(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
