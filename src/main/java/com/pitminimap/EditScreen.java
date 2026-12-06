package com.pitminimap;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/**
 * Open with /pitmap edit. The live minimap is drawn behind this screen;
 * drag it to move it, scroll over it to resize it, press ESC to save.
 */
public class EditScreen extends GuiScreen {

    private boolean dragging = false;
    private int grabDX, grabDY;

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        MinimapConfig cfg = PitMinimap.config;
        int[] o = cfg.origin(width, height);
        // outline so the map is easy to see/grab
        drawRect(o[0] - 3, o[1] - 3, o[0] + cfg.size + 3, o[1] - 2, 0xFFFFFF55);
        drawRect(o[0] - 3, o[1] + cfg.size + 2, o[0] + cfg.size + 3, o[1] + cfg.size + 3, 0xFFFFFF55);
        drawRect(o[0] - 3, o[1] - 3, o[0] - 2, o[1] + cfg.size + 3, 0xFFFFFF55);
        drawRect(o[0] + cfg.size + 2, o[1] - 3, o[0] + cfg.size + 3, o[1] + cfg.size + 3, 0xFFFFFF55);

        drawCenteredString(fontRendererObj, "Drag the map to move it, scroll over it to resize", width / 2, 12, 0xFFFFFF);
        drawCenteredString(fontRendererObj, "Size: " + cfg.size + "   (ESC to save and close)", width / 2, 24, 0xAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        MinimapConfig cfg = PitMinimap.config;
        if (button == 0 && overMap(mouseX, mouseY)) {
            int[] o = cfg.origin(width, height);
            dragging = true;
            grabDX = mouseX - o[0];
            grabDY = mouseY - o[1];
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (!dragging) return;
        PitMinimap.config.setOrigin(mouseX - grabDX, mouseY - grabDY, width, height);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int mx = Mouse.getEventX() * width / mc.displayWidth;
        int my = height - Mouse.getEventY() * height / mc.displayHeight - 1;
        if (!overMap(mx, my)) return;

        MinimapConfig cfg = PitMinimap.config;
        int[] o = cfg.origin(width, height);
        int oldSize = cfg.size;
        cfg.size = MinimapConfig.clamp(cfg.size + (wheel > 0 ? 10 : -10), 60, 300);
        // keep the map's top-left where it was
        cfg.setOrigin(o[0], o[1], width, height);
    }

    @Override
    public void onGuiClosed() {
        PitMinimap.config.save();
    }

    private boolean overMap(int mx, int my) {
        MinimapConfig cfg = PitMinimap.config;
        int[] o = cfg.origin(width, height);
        return mx >= o[0] && mx <= o[0] + cfg.size && my >= o[1] && my <= o[1] + cfg.size;
    }
}
