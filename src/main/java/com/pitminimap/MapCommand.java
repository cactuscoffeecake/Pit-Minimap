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
        Minecraft mc = Minecraft.getMinecraft();

        if (a.length == 0 || a[0].equalsIgnoreCase("help")) {
            PitMinimap.msg("\u00a7fLayout:\u00a77 edit | size <60-300> | pos <x%> <y%> | corner <tl|tr|bl|br> | opacity <20-100>");
            PitMinimap.msg("\u00a7fZoom:\u00a77 zoom <12-300> | zoom full | center [x z] | area <20-300> (full-map size)");
            PitMinimap.msg("\u00a7fToggles:\u00a77 toggle | coords | shade | pitonly | waypoints | rotate (zoomed-in only)");
            PitMinimap.msg("\u00a7fWaypoints:\u00a77 wp add <name> | wp remove <name> | wp list | wp clear");
            return;
        }

        String cmd = a[0].toLowerCase();
        switch (cmd) {
            case "edit":
                PitMinimap.openEditor = true; // opened on the next tick, after chat closes
                return;
            case "toggle":
                c.enabled = !c.enabled;
                PitMinimap.msg("Minimap " + onOff(c.enabled));
                break;
            case "center":
                if (a.length >= 3) {
                    c.centerX = num(a, 1, c.centerX);
                    c.centerZ = num(a, 2, c.centerZ);
                } else {
                    c.centerX = (int) Math.floor(mc.thePlayer.posX);
                    c.centerZ = (int) Math.floor(mc.thePlayer.posZ);
                }
                c.hasCenter = true;
                PitMinimap.msg("Map center set to " + c.centerX + ", " + c.centerZ);
                break;
            case "area":
                boolean wasFull = c.isFull();
                c.radius = MinimapConfig.clamp(num(a, 1, c.radius), 20, 300);
                if (wasFull) c.zoom = c.radius; // stay on the full map
                PitMinimap.msg("Map covers " + (c.radius * 2) + " x " + (c.radius * 2) + " blocks");
                break;
            case "rotate":
                c.rotate = !c.rotate;
                PitMinimap.msg("Rotation (zoomed-in only) " + onOff(c.rotate));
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
                if (a.length > 1 && a[1].equalsIgnoreCase("full")) c.zoom = c.radius;
                else c.zoom = MinimapConfig.clamp(num(a, 1, c.zoom), 12, 300);
                PitMinimap.msg(c.isFull() ? "Full map (arrow moves, map is fixed)"
                        : "Zoomed in: " + c.zoom + " blocks (arrow centered)");
                break;
            case "size":
                c.size = MinimapConfig.clamp(num(a, 1, c.size), 60, 300);
                PitMinimap.msg("Size: " + c.size);
                break;
            case "opacity":
                c.opacity = MinimapConfig.clamp(num(a, 1, (int) (c.opacity * 100)), 20, 100) / 100f;
                PitMinimap.msg("Opacity: " + (int) (c.opacity * 100) + "%");
                break;
            case "pos":
                if (a.length < 3) {
                    PitMinimap.msg("Usage: /pitmap pos <x%> <y%>  (0 0 = top-left, 100 100 = bottom-right)");
                    return;
                }
                c.posX = MinimapConfig.clamp(num(a, 1, 100), 0, 100) / 100f;
                c.posY = MinimapConfig.clamp(num(a, 2, 0), 0, 100) / 100f;
                PitMinimap.msg("Position set");
                break;
            case "corner":
                if (a.length < 2) {
                    PitMinimap.msg("Usage: /pitmap corner <tl|tr|bl|br>");
                    return;
                }
                String s = a[1].toLowerCase();
                c.posX = (s.equals("tr") || s.equals("br")) ? 1f : 0f;
                c.posY = (s.equals("bl") || s.equals("br")) ? 1f : 0f;
                PitMinimap.msg("Moved to corner");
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
}
