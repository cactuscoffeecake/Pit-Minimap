package com.pitminimap;

import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.util.BlockPos;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StringUtils;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

public class MinimapRenderer {

    private static final int N = 128;          // terrain texture resolution
    private static final int UPDATE_TICKS = 8; // how often terrain is resampled

    private final Minecraft mc = Minecraft.getMinecraft();
    private DynamicTexture texture;
    private int tickCounter = 0;
    private double texCenterX, texCenterZ, texSpan = 1;
    private boolean hasTexture = false;

    // ---------------------------------------------------------------- terrain

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !shouldRender()) return;
        if (tickCounter++ % UPDATE_TICKS != 0) return;
        updateTerrain();
    }

    private void updateTerrain() {
        MinimapConfig cfg = PitMinimap.config;
        World world = mc.theWorld;
        if (texture == null) texture = new DynamicTexture(N, N);

        // Texture covers 1.5x the visible diameter so a rotated square view is always filled.
        texSpan = cfg.zoom * 2 * 1.5;
        double scale = texSpan / N;
        texCenterX = mc.thePlayer.posX;
        texCenterZ = mc.thePlayer.posZ;

        int[] heights = new int[N * N];
        int[] pixels = texture.getTextureData();

        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int idx = j * N + i;
                int wx = MathHelper.floor_double(texCenterX + (i - N / 2 + 0.5) * scale);
                int wz = MathHelper.floor_double(texCenterZ + (j - N / 2 + 0.5) * scale);

                Chunk chunk = world.getChunkFromChunkCoords(wx >> 4, wz >> 4);
                if (chunk == null || chunk.isEmpty()) {
                    heights[idx] = -1;
                    pixels[idx] = 0;
                    continue;
                }

                int y = Math.min(chunk.getHeightValue(wx & 15, wz & 15), 255);
                MapColor color = MapColor.airColor;
                for (; y > 0; y--) {
                    IBlockState st = chunk.getBlockState(new BlockPos(wx, y, wz));
                    color = st.getBlock().getMapColor(st);
                    if (color != MapColor.airColor) break;
                }
                heights[idx] = y;

                if (color == MapColor.airColor) {
                    pixels[idx] = 0;
                    continue;
                }

                double mul = 1.0;
                if (cfg.shade && j > 0 && heights[idx - N] >= 0) {
                    int d = y - heights[idx - N];
                    if (d > 0) mul = 1.18;
                    else if (d < 0) mul = 0.78;
                }
                int rgb = color.colorValue;
                int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * mul));
                int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * mul));
                int b = Math.min(255, (int) ((rgb & 0xFF) * mul));
                pixels[idx] = 0xFF000000 | (r << 16) | (g << 8) | b;
            }
        }
        texture.updateDynamicTexture();
        hasTexture = true;
    }

    // ---------------------------------------------------------------- drawing

    @SubscribeEvent
    public void onRender(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        if (!shouldRender() || !hasTexture || mc.gameSettings.hideGUI) return;

        MinimapConfig cfg = PitMinimap.config;
        ScaledResolution sr = new ScaledResolution(mc);
        FontRenderer font = mc.fontRendererObj;

        int size = cfg.size;
        int margin = 6;
        int x = (cfg.corner % 2 == 0) ? margin : sr.getScaledWidth() - size - margin;
        int y = (cfg.corner < 2) ? margin : sr.getScaledHeight() - size - margin - 12;
        int cx = x + size / 2, cy = y + size / 2;

        float partial = e.partialTicks;
        double px = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * partial;
        double pz = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * partial;
        double py = mc.thePlayer.posY;
        float yaw = mc.thePlayer.prevRotationYaw
                + (mc.thePlayer.rotationYaw - mc.thePlayer.prevRotationYaw) * partial;

        double ppb = size / (2.0 * cfg.zoom);                       // pixels per block
        double theta = cfg.rotate ? Math.toRadians(180.0 - yaw) : 0; // map rotation
        double cos = Math.cos(theta), sin = Math.sin(theta);

        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableLighting();

        // frame + background
        Gui.drawRect(x - 1, y - 1, x + size + 1, y + size + 1, 0xFF1A1A1A);
        Gui.drawRect(x, y, x + size, y + size, ((int) (cfg.opacity * 200) << 24) | 0x0B0B0B);

        // terrain, clipped to the square
        int f = sr.getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(x * f, mc.displayHeight - (y + size) * f, size * f, size * f);

        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0);
        if (cfg.rotate) GlStateManager.rotate(180f - yaw, 0, 0, 1);
        GlStateManager.translate(-(px - texCenterX) * ppb, -(pz - texCenterZ) * ppb, 0);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, cfg.opacity);
        GlStateManager.bindTexture(texture.getGlTextureId());
        int w = (int) Math.round(texSpan * ppb);
        Gui.drawScaledCustomSizeModalRect(-w / 2, -w / 2, 0, 0, N, N, w, w, N, N);
        GlStateManager.popMatrix();

        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GlStateManager.color(1f, 1f, 1f, 1f);

        // compass letters
        drawCompass(font, cx, cy, size / 2 - 6, cos, sin);

        // waypoints
        if (cfg.showWaypoints) {
            double half = size / 2.0 - 4;
            for (MinimapConfig.Waypoint wp : cfg.waypoints) {
                double rx = (wp.x + 0.5 - px) * ppb;
                double rz = (wp.z + 0.5 - pz) * ppb;
                double sx = rx * cos - rz * sin;
                double sy = rx * sin + rz * cos;
                boolean edge = false;
                double m = Math.max(Math.abs(sx), Math.abs(sy));
                if (m > half) {
                    sx *= half / m;
                    sy *= half / m;
                    edge = true;
                }
                int mx = (int) Math.round(cx + sx), my = (int) Math.round(cy + sy);
                int col = wp.color();
                int r = edge ? 2 : 3;
                Gui.drawRect(mx - r - 1, my - r - 1, mx + r + 1, my + r + 1, 0xFF000000);
                Gui.drawRect(mx - r, my - r, mx + r, my + r, col);

                if (!edge) {
                    String label = wp.name;
                    double dy = wp.y - py;
                    if (dy > 6) label += " \u2191";
                    else if (dy < -6) label += " \u2193";
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(mx, my - 10, 0);
                    GlStateManager.scale(0.6f, 0.6f, 1f);
                    font.drawStringWithShadow(label, -font.getStringWidth(label) / 2f, 0, col);
                    GlStateManager.popMatrix();
                }
            }
        }

        drawPlayerArrow(cx, cy, cfg.rotate ? 0f : yaw + 180f);

        // coordinates
        if (cfg.showCoords) {
            String dir = EnumFacing.fromAngle(yaw).getName();
            dir = Character.toUpperCase(dir.charAt(0)) + dir.substring(1);
            String text = (int) Math.floor(px) + ", " + (int) Math.floor(py) + ", " + (int) Math.floor(pz)
                    + "  " + dir;
            int ty = (cfg.corner < 2) ? y + size + 3 : y - 10;
            font.drawStringWithShadow(text, x + size / 2f - font.getStringWidth(text) / 2f, ty, 0xFFFFFF);
        }

        GlStateManager.disableBlend();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.popMatrix();
    }

    private void drawCompass(FontRenderer font, int cx, int cy, int radius, double cos, double sin) {
        String[] letters = {"N", "E", "S", "W"};
        double[][] dirs = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int i = 0; i < 4; i++) {
            double rx = dirs[i][0], rz = dirs[i][1];
            double sx = rx * cos - rz * sin;
            double sy = rx * sin + rz * cos;
            int lx = (int) Math.round(cx + sx * radius) - font.getStringWidth(letters[i]) / 2;
            int ly = (int) Math.round(cy + sy * radius) - 4;
            font.drawStringWithShadow(letters[i], lx, ly, i == 0 ? 0xFF5555 : 0xDDDDDD);
        }
    }

    private void drawPlayerArrow(int cx, int cy, float angle) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(cx, cy, 0);
        GlStateManager.rotate(angle, 0, 0, 1);
        GlStateManager.disableTexture2D();
        GlStateManager.disableCull();

        Tessellator tess = Tessellator.getInstance();
        WorldRenderer wr = tess.getWorldRenderer();

        // dark outline
        GlStateManager.color(0f, 0f, 0f, 1f);
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION);
        wr.pos(0, -7, 0).endVertex(); wr.pos(5.5, 5, 0).endVertex(); wr.pos(0, 2.5, 0).endVertex();
        wr.pos(0, -7, 0).endVertex(); wr.pos(0, 2.5, 0).endVertex(); wr.pos(-5.5, 5, 0).endVertex();
        tess.draw();

        // white fill
        GlStateManager.color(1f, 1f, 1f, 1f);
        wr.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION);
        wr.pos(0, -5, 0).endVertex(); wr.pos(4, 4, 0).endVertex(); wr.pos(0, 2, 0).endVertex();
        wr.pos(0, -5, 0).endVertex(); wr.pos(0, 2, 0).endVertex(); wr.pos(-4, 4, 0).endVertex();
        tess.draw();

        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    // ---------------------------------------------------------------- helpers

    private boolean shouldRender() {
        MinimapConfig cfg = PitMinimap.config;
        if (cfg == null || !cfg.enabled || mc.thePlayer == null || mc.theWorld == null) return false;
        return !cfg.pitOnly || inPit();
    }

    /** Hypixel shows "THE HYPIXEL PIT" as the sidebar title while you're in the Pit. */
    private boolean inPit() {
        ScoreObjective obj = mc.theWorld.getScoreboard().getObjectiveInDisplaySlot(1);
        if (obj == null) return false;
        String title = StringUtils.stripControlCodes(obj.getDisplayName());
        return title != null && title.toUpperCase().contains("THE HYPIXEL PIT");
    }
}
