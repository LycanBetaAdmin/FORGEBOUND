package com.forgebound.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Small drawing helpers shared by the FORGEBOUND screens and tooltips: frames, tab hit boxes, scaled and fitted text. */
public final class ForgeUi {
    public static final int TABS_X = 8, TABS_W = 66, PANEL_Y = 24, TAB_H = 22;
    public static final int GOLD_LIGHT = 0xFFFFD15C, LAVENDER = 0xB9A6D6;
    private ForgeUi() {
    }

    public static void frame(GuiGraphics g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    public static int darker(int argb, double f) {
        int r = (int) (((argb >> 16) & 255) * f), gg = (int) (((argb >> 8) & 255) * f), b = (int) ((argb & 255) * f);
        return 0xFF000000 | (r << 16) | (gg << 8) | b;
    }

    // ------------------------------------------------------------------ tabs

    /** Tab index under the mouse, or -1. */
    public static int tabAt(double mx, double my, int left, int top, int count) {
        for (int i = 0; i < count; i++) {
            int x = left + TABS_X + 3, y = top + PANEL_Y + 4 + i * (TAB_H + 3);
            if (mx >= x && mx < x + TABS_W - 6 && my >= y && my < y + TAB_H) return i;
        }
        return -1;
    }

    // ------------------------------------------------------------------ text

    public static boolean over(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Text shrunk to fit {@code maxW} when wider; returns the width drawn. */
    public static int fitted(GuiGraphics g, Font font, Component text, int x, int y, int maxW, int color) {
        int w = font.width(text);
        if (w <= maxW) {
            g.drawString(font, text, x, y, color, false);
            return w;
        }
        float s = Math.max(0.5F, (float) maxW / w);
        g.pose().pushPose();
        g.pose().translate(x, y + (1 - s) * 4, 0);
        g.pose().scale(s, s, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
        return (int) (w * s);
    }

    /** Small text (scale 0.75). */
    public static void small(GuiGraphics g, Font font, Component text, int x, int y, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.75F, 0.75F, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Small text centred on cx. */
    public static void smallCentered(GuiGraphics g, Font font, Component text, int cx, int y, int color) {
        small(g, font, text, cx - (int) (font.width(text) * 0.75F / 2), y, color);
    }

    /** Tiny text (scale 0.65) centred on cx: material counts under slots. */
    public static void tinyCentered(GuiGraphics g, Component text, int cx, int y, int color) {
        Font font = net.minecraft.client.Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(cx - font.width(text) * 0.65F / 2, y, 0);
        g.pose().scale(0.65F, 0.65F, 1);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    /** Small text centred on cx, with the game font. */
    public static void smallCentered(GuiGraphics g, Component text, int cx, int y, int color) {
        smallCentered(g, net.minecraft.client.Minecraft.getInstance().font, text, cx, y, color);
    }

    /** Small wrapped text, up to {@code lines} lines. */
    public static void wrapped(GuiGraphics g, Font font, Component text, int x, int y, int w, int lines, int color) {
        var split = font.split(text, (int) (w / 0.75F));
        for (int i = 0; i < Math.min(lines, split.size()); i++) {
            g.pose().pushPose();
            g.pose().translate(x, y + i * 7, 0);
            g.pose().scale(0.75F, 0.75F, 1);
            g.drawString(font, split.get(i), 0, 0, color, false);
            g.pose().popPose();
        }
    }
}
