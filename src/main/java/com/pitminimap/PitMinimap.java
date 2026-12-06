package com.pitminimap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

import java.io.File;

@Mod(modid = PitMinimap.MODID, name = "Pit Minimap", version = "1.0.0",
        clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class PitMinimap {

    public static final String MODID = "pitminimap";
    public static MinimapConfig config;
    public static boolean openEditor = false;

    private KeyBinding keyToggle, keyZoomIn, keyZoomOut, keyWaypoint;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        config = new MinimapConfig(new File(mc.mcDataDir, "config/pitminimap.cfg"));

        keyToggle = new KeyBinding("Toggle minimap", Keyboard.KEY_M, "Pit Minimap");
        keyZoomIn = new KeyBinding("Zoom in", Keyboard.KEY_ADD, "Pit Minimap");
        keyZoomOut = new KeyBinding("Zoom out", Keyboard.KEY_SUBTRACT, "Pit Minimap");
        keyWaypoint = new KeyBinding("Quick waypoint here", Keyboard.KEY_B, "Pit Minimap");
        ClientRegistry.registerKeyBinding(keyToggle);
        ClientRegistry.registerKeyBinding(keyZoomIn);
        ClientRegistry.registerKeyBinding(keyZoomOut);
        ClientRegistry.registerKeyBinding(keyWaypoint);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new MinimapRenderer());
        ClientCommandHandler.instance.registerCommand(new MapCommand());
    }

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null) return;

        while (keyToggle.isPressed()) {
            config.enabled = !config.enabled;
            config.save();
            msg("Minimap " + (config.enabled ? "enabled" : "disabled"));
        }
        // Zoom in = arrow centered and map scrolls. Zoom all the way out = fixed full map.
        while (keyZoomIn.isPressed()) {
            config.zoom = Math.max(12, (int) Math.round(Math.min(config.zoom, config.radius) * 0.75));
            config.save();
        }
        while (keyZoomOut.isPressed()) {
            int nz = (int) Math.round(config.zoom * 1.33);
            config.zoom = (nz >= config.radius * 0.85) ? config.radius : nz; // snap to the full map
            config.save();
        }
        while (keyWaypoint.isPressed()) {
            int n = config.waypoints.size() + 1;
            String name = "WP" + n;
            while (config.find(name) != null) name = "WP" + (++n);
            config.waypoints.add(new MinimapConfig.Waypoint(name,
                    (int) Math.floor(mc.thePlayer.posX),
                    (int) Math.floor(mc.thePlayer.posY),
                    (int) Math.floor(mc.thePlayer.posZ)));
            config.save();
            msg("Added waypoint " + name);
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END && openEditor) {
            openEditor = false;
            Minecraft.getMinecraft().displayGuiScreen(new EditScreen());
        }
    }

    public static void msg(String text) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != null) {
            mc.thePlayer.addChatMessage(new ChatComponentText("\u00a78[\u00a7bPitMap\u00a78] \u00a77" + text));
        }
    }
}
