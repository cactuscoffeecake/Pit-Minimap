package com.pitminimap;

import net.minecraft.client.Minecraft;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;

import java.util.Arrays;
import java.util.List;

public class MapCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "pitmap";
    }

    @Override
    public List<String> getCommandAliases() {
        return Arrays.asList("pmap");
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/pitmap help";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender sender) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] a) throws CommandException {
        MinimapConfig c = PitMinimap.config;
        if (a.length == 0 || a[0].equalsIgnoreCase("help")) {
            PitMinimap.msg("Commands:");
            PitMinimap.msg("toggle | rotate | coords | shade | pitonly | waypoints");
            PitMinimap.msg("zoom <12-160> | size <60-200> | opacity <20-100> | corner <tl|tr|bl|br>");
            PitMinimap.msg("wp add <name> | wp remove <name> | wp list | wp clear");
            return;
        }

        String cmd = a[0].toLowerCase();
        switch (cmd) {
            case "toggle":
                c.enabled = !c.enabled;
                PitMinimap.msg("Minimap " + onOff(c.enabled));
                break;
            case "rotate":
                c.rotate = !c.rotate;
                PitMinimap.msg(c.rotate ? "Map rotates with you" : "Map is north-up");
                break;
            case "coords":
                c.showCoords = !c.showCoords;
                PitMinimap.msg("Coordinates " + onOff(c.showCoords));
                break;
            case "shade":
                c.shade = !c.shade;
                PitMinimap.msg("Height shading " + onOff(c.shade));
                break;
            case "waypoints":
                c.showWaypoints = !c.showWaypoints;
                PitMinimap.msg("Waypoints " + onOff(c.showWaypoints));
                break;
            case "pitonly":
                c.pitOnly = !c.pitOnly;
                PitMinimap.msg("Pit-only mode " + onOff(c.pitOnly));
                break;
            case "zoom":
                c.zoom = clamp(num(a, 1, c.zoom), 12, 160);
                PitMinimap.msg("Zoom: " + c.zoom + " blocks");
                break;
            case "size":
                c.size = clamp(num(a, 1, c.size), 60, 200);
                PitMinimap.msg("Size: " + c.size);
                break;
            case "opacity":
                c.opacity = clamp(num(a, 1, (int) (c.opacity * 100)), 20, 100) / 100f;
                PitMinimap.msg("Opacity: " + (int) (c.opacity * 100) + "%");
                break;
            case "corner":
                if (a.length < 2) {
                    PitMinimap.msg("Usage: /pitmap corner <tl|tr|bl|br>");
                    return;
                }
                String s = a[1].toLowerCase();
                c.corner = s.equals("tl") ? 0 : s.equals("tr") ? 1 : s.equals("bl") ? 2 : 3;
                PitMinimap.msg("Corner set");
                break;
            case "wp":
            case "waypoint":
                waypoint(a, c);
                break;
            default:
                PitMinimap.msg("Unknown option. Try /pitmap help");
                return;
        }
        c.save();
    }

    private void waypoint(String[] a, MinimapConfig c) {
        Minecraft mc = Minecraft.getMinecraft();
        String sub = a.length > 1 ? a[1].toLowerCase() : "list";
        switch (sub) {
            case "add":
                if (a.length < 3) {
                    PitMinimap.msg("Usage: /pitmap wp add <name>");
                    return;
                }
                String name = a[2];
                MinimapConfig.Waypoint existing = c.find(name);
                if (existing != null) c.waypoints.remove(existing);
                c.waypoints.add(new MinimapConfig.Waypoint(name,
                        (int) Math.floor(mc.thePlayer.posX),
                        (int) Math.floor(mc.thePlayer.posY),
                        (int) Math.floor(mc.thePlayer.posZ)));
                PitMinimap.msg("Waypoint '" + name + "' set at your position");
                break;
            case "remove":
                if (a.length < 3) {
                    PitMinimap.msg("Usage: /pitmap wp remove <name>");
                    return;
                }
                MinimapConfig.Waypoint w = c.find(a[2]);
                if (w == null) PitMinimap.msg("No waypoint named '" + a[2] + "'");
                else {
                    c.waypoints.remove(w);
                    PitMinimap.msg("Removed '" + w.name + "'");
                }
                break;
            case "clear":
                c.waypoints.clear();
                PitMinimap.msg("All waypoints cleared");
                break;
            default:
                if (c.waypoints.isEmpty()) PitMinimap.msg("No waypoints set");
                for (MinimapConfig.Waypoint p : c.waypoints) {
                    PitMinimap.msg(p.name + ": " + p.x + ", " + p.y + ", " + p.z);
                }
        }
    }

    private static String onOff(boolean b) {
        return b ? "on" : "off";
    }

    private static int num(String[] a, int i, int fallback) {
        try {
            return Integer.parseInt(a[i]);
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
