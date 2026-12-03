package ps5.visuals;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public class PS5Hud {
    // PS5 palette
    static final int BG      = 0xB0101828;
    static final int BG_EDGE = 0x40FFFFFF;
    static final int WHITE   = 0xFFFFFFFF;
    static final int GRAY    = 0xFFA0AEC0;
    static final int BLUE    = 0xFF0070D1;
    static final int CYAN    = 0xFF4FC3FF;
    static final int RED     = 0xFFFF3B4F;

    private static int swingTicks = 0;
    private static float lastHealth = -1;
    private static int hitFlash = 0;

    static float wave(double speed) {
        return (float) ((Math.sin(System.currentTimeMillis() / speed) + 1.0) * 0.5);
    }

    static int alpha(int color, float a) {
        int al = Mth.clamp((int) (a * 255f), 0, 255);
        return (al << 24) | (color & 0xFFFFFF);
    }

    static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) { lastHealth = -1; return; }
        if (p.swinging && swingTicks == 0) swingTicks = 8;
        else if (swingTicks > 0) swingTicks--;
        if (lastHealth >= 0 && p.getHealth() < lastHealth) hitFlash = 12;
        else if (hitFlash > 0) hitFlash--;
        lastHealth = p.getHealth();
    }

    static void roundRect(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1 + 2, y1, x2 - 2, y2, c);
        g.fill(x1, y1 + 2, x1 + 2, y2 - 2, c);
        g.fill(x2 - 2, y1 + 2, x2, y2 - 2, c);
        g.fill(x1 + 1, y1 + 1, x1 + 2, y1 + 2, c);
        g.fill(x2 - 2, y1 + 1, x2 - 1, y1 + 2, c);
        g.fill(x1 + 1, y2 - 2, x1 + 2, y2 - 1, c);
        g.fill(x2 - 2, y2 - 2, x2 - 1, y2 - 1, c);
    }

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui || !PS5VisualsClient.enabled) return;

        int w = g.guiWidth(), h = g.guiHeight();
        float pulse = PS5VisualsClient.pulse ? wave(450) : 0.5f;

        // ---------- Info panel (top-left) ----------
        int x = 8, y = 8, pw = 118, ph = 56;
        roundRect(g, x - 1, y - 1, x + pw + 1, y + ph + 1, BG_EDGE);
        roundRect(g, x, y, x + pw, y + ph, BG);
        // glowing accent bar
        g.fill(x + 4, y + 4, x + 6, y + ph - 4, alpha(CYAN, 0.55f + 0.45f * pulse));
        g.drawString(mc.font, "FPS  " + mc.getFps(), x + 12, y + 7, WHITE, true);
        g.drawString(mc.font, String.format("X %.1f", p.getX()), x + 12, y + 20, GRAY, true);
        g.drawString(mc.font, String.format("Y %.1f", p.getY()), x + 12, y + 31, GRAY, true);
        g.drawString(mc.font, String.format("Z %.1f", p.getZ()), x + 12, y + 42, GRAY, true);

        // ---------- Health pill (bottom-center above hotbar) ----------
        float hp = p.getHealth(), max = Math.max(1f, p.getMaxHealth());
        float ratio = Mth.clamp(hp / max, 0f, 1f);
        boolean low = ratio <= 0.3f;
        int bw = 100, bx = w / 2 - bw / 2, by = h - 62;
        roundRect(g, bx - 1, by - 1, bx + bw + 1, by + 7, BG_EDGE);
        roundRect(g, bx, by, bx + bw, by + 6, 0xC0101828);
        int fillColor = low ? alpha(RED, 0.6f + 0.4f * wave(180)) : alpha(CYAN, 0.8f + 0.2f * pulse);
        int fw = (int) (bw * ratio);
        if (fw > 0) g.fill(bx + 1, by + 1, bx + Math.max(1, fw - 1), by + 5, fillColor);
        // soft glow under the bar
        if (fw > 0) g.fill(bx + 1, by + 6, bx + Math.max(1, fw - 1), by + 8, alpha(low ? RED : BLUE, 0.25f * (0.5f + pulse)));
        g.drawCenteredString(mc.font, String.format("%.0f", hp), w / 2, by - 11, low ? RED : WHITE);

        // ---------- Crosshair pulse ring ----------
        if (swingTicks > 0) {
            float t = 1f - swingTicks / 8f;
            int r = 4 + (int) (t * 9);
            int cx = w / 2, cy = h / 2;
            int c = alpha(CYAN, 1f - t);
            g.fill(cx - r, cy - r, cx + r, cy - r + 1, c);
            g.fill(cx - r, cy + r - 1, cx + r, cy + r, c);
            g.fill(cx - r, cy - r, cx - r + 1, cy + r, c);
            g.fill(cx + r - 1, cy - r, cx + r, cy + r, c);
        }

        // ---------- Low-health / damage vignette ----------
        float v = 0f;
        if (low && PS5VisualsClient.pulse) v = 0.10f + 0.22f * wave(220);
        if (hitFlash > 0) v = Math.max(v, 0.35f * hitFlash / 12f);
        if (v > 0f) {
            int e = 40;
            int c1 = alpha(RED, v), c0 = alpha(RED, 0f);
            g.fillGradient(0, 0, w, e, c1, c0);
            g.fillGradient(0, h - e, w, h, c0, c1);
            // sides
            for (int i = 0; i < e; i++) {
                int a = alpha(RED, v * (1f - i / (float) e));
                g.fill(i, e, i + 1, h - e, a);
                g.fill(w - i - 1, e, w - i, h - e, a);
            }
        }

        // ---------- Subtle PS5 blue edge glow ----------
        if (PS5VisualsClient.pulse) {
            int a = alpha(BLUE, 0.05f + 0.07f * pulse);
            g.fill(0, h - 2, w, h, a);
        }
    }
}
