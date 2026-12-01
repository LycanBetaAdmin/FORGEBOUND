package com.forgebound.client;

import com.forgebound.Forgebound;
import com.forgebound.content.ModContent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.forgebound.client.ForgeUi.*;

/**
 * What the Rune Engraving Table's and the Forge Anvil's tabs share (340 x 262: tabs left, page, list on the right, inventory
 * below). Every tab has its own {@link Theme}: a background with its own layout, sprites and colours, drawn by
 * tools/texgen/GenStationGui.java (textures/gui/station_*.png).
 */
final class StationUi {
    static final int W = 340, H = 262, TEX_H = 340;
    static final int LIST_X = 238, LIST_W = 88, HEAD_Y = 33, MID = 156;
    static final int BTN_X = 116, BTN_Y = 134, BTN_W = 80, BTN_H = 18;

    static final class Theme {
        final ResourceLocation tex;
        /** Dark ink on a light page (bright colours are darkened). */
        final boolean light;
        final int ink, faint, ok, bad, head, accent, title, inv, tabOn, tabOff, btnOn, btnOff;
        /** ARGB: heading rule, faded-hint veil, list row / hover / selected, row frame, selected frame, box, ticked box. */
        final int rule, veil, row, rowHover, rowSel, rowFrame, selFrame, box, tick;

        Theme(String name, boolean light, int[] text, int[] paint) {
            tex = Forgebound.id("textures/gui/station_" + name + ".png");
            this.light = light;
            ink = text[0]; faint = text[1]; ok = text[2]; bad = text[3]; head = text[4]; accent = text[5];
            title = text[6]; inv = text[7]; tabOn = text[8]; tabOff = text[9]; btnOn = text[10]; btnOff = text[11];
            rule = paint[0]; veil = paint[1]; row = paint[2]; rowHover = paint[3]; rowSel = paint[4]; rowFrame = paint[5]; selFrame = paint[6]; box = paint[7]; tick = paint[8];
        }
    }

    /** Scholar's parchment. */
    static final Theme ENGRAVE = new Theme("engrave", true,
            new int[]{0x3A3026, 0x8A7F68, 0x2F7A1E, 0xB02A2A, 0x5A2E9E, 0x8F5E0C, 0x3A3026, 0xB9A6D6, 0x3A3026, 0x574C38, 0xFFF3D0, 0x938870},
            new int[]{0xFFB9AF98, 0xA8969085, 0xFFDDD1B2, 0x205A2E9E, 0x505A2E9E, 0xFFB9AF98, 0xFF5A2E9E, 0xFFF3EBD6, 0xFF5A2E9E});
    /** Twin ender gates. */
    static final Theme TRANSFER = new Theme("transfer", false,
            new int[]{0xD6F5EE, 0x6F9A96, 0x7CFF9E, 0xFF7A7A, 0x8CF5E0, 0x5FE8D0, 0x8CF5E0, 0x8CCFC4, 0xD6F5EE, 0x7FB0AA, 0xF0FFFB, 0x5F7A7C},
            new int[]{0xFF1C5A58, 0xA82C6068, 0xFF0F232B, 0x202FE0C8, 0x502FE0C8, 0xFF1C5A58, 0xFF3FD6C2, 0xFF0C2229, 0xFF3FD6C2});
    /** Amethyst ascension. */
    static final Theme ENHANCE = new Theme("enhance", false,
            new int[]{0xEBDDFF, 0x9A86C4, 0x8CFF7A, 0xFF7A8A, 0xD9B8FF, 0xFFD76A, 0xF3E6FF, 0xC9A8F5, 0xF3E6FF, 0xB79BE6, 0xFFFFFF, 0x84729E},
            new int[]{0xFF6A3DB0, 0xA86A48A0, 0xFF2A1653, 0xFF3A2070, 0xFF50309A, 0xFF5E3F96, 0xFFFFE9A8, 0xFF281450, 0xFFC792FF});
    /** Iron smithy. */
    static final Theme REFORGE = new Theme("reforge", false,
            new int[]{0xF0E6D8, 0xA39C92, 0x9BE36A, 0xFF7B5A, 0xFFC27A, 0xFF9A3C, 0xF5E9D8, 0xC8CCD6, 0xFFC27A, 0xB8BCC6, 0xFFF6E0, 0x7C7C82},
            new int[]{0xFF6A6E78, 0xA870747E, 0xFF2A2C32, 0x20FF9A3C, 0x50FF9A3C, 0xFF5A5E68, 0xFFFFB04A, 0xFF1C1D22, 0xFFFF9A3C});
    /** Fate's table. */
    static final Theme REROLL = new Theme("reroll", false,
            new int[]{0xF3EBD0, 0x8DB89A, 0x9BFF8A, 0xFF9A8A, 0xF2C14E, 0xFFE08A, 0xFFE9B0, 0xE6C48A, 0xFFE9B0, 0xE6C48A, 0xFFF0D0, 0x7C9A86},
            new int[]{0xFF9C7430, 0xA87C5A3E, 0xFF123F2A, 0x20F2C14E, 0x50F2C14E, 0xFF9C7430, 0xFFF2C14E, 0xFF0B2A1B, 0xFFD03E4C});

    private StationUi() {
    }

    static void background(GuiGraphics g, Font font, Theme t, int x, int y, Component title, int tab, int mx, int my, ItemStack[] icons, Component[] labels) {
        g.blit(t.tex, x, y, 0, 0, W, H, W, TEX_H);
        fitted(g, font, title, x + W / 2 - Math.min(font.width(title), 120) / 2, y + 8, 120, t.title);
        for (int i = 0; i < icons.length; i++) {
            int tx = x + TABS_X + 3, ty = y + PANEL_Y + 4 + i * (TAB_H + 3);
            boolean on = i == tab, hover = tabAt(mx, my, x, y, icons.length) == i;
            g.blit(t.tex, tx - 1, ty - 1, on ? 144 : hover ? 72 : 0, 294, 72, 24, W, TEX_H);
            g.renderItem(icons[i], tx + 3, ty + 3);
            fitted(g, font, labels[i], tx + 21, ty + 7, TABS_W - 30, on ? t.tabOn : t.tabOff);
        }
    }

    /** The lit version of the page's arrow, beam or trail. */
    static void flow(GuiGraphics g, Theme t, int x, int y, int w, int h) {
        g.blit(t.tex, x, y, 0, 262, w, h, W, TEX_H);
    }

    /** A rune carved into a socket nothing goes in. */
    static void runeSocket(GuiGraphics g, Theme t, int x, int y) {
        g.blit(t.tex, x, y, 120, 262, 16, 16, W, TEX_H);
    }

    /** The XP cost in a socket. */
    static void xpSocket(GuiGraphics g, Font font, Theme t, int x, int y, int levels, boolean ok) {
        if (levels <= 0) {
            ghost(g, t, x, y, new ItemStack(Items.EXPERIENCE_BOTTLE));
            return;
        }
        g.renderItem(new ItemStack(Items.EXPERIENCE_BOTTLE), x, y);
        String s = String.valueOf(levels);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        int w = (int) Math.ceil(font.width(s) * 0.75F);
        g.fill(x + 15 - w, y + 9, x + 17, y + 17, 0xD81C1624);
        small(g, font, Component.literal(s), x + 16 - w, y + 10, ok ? 0xA8FF60 : 0xFF6B6B);
        g.pose().popPose();
    }

    /** The item's tier numeral in a socket (a rune without an item). */
    static void tierSocket(GuiGraphics g, Font font, Theme t, int x, int y, ItemStack gear, String roman, int color) {
        if (gear.isEmpty()) runeSocket(g, t, x, y);
        else g.drawString(font, roman, x + 8 - font.width(roman) / 2, y + 4, color, true);
    }

    /** A hint item faded into an empty socket. */
    static void ghost(GuiGraphics g, Theme t, int x, int y, ItemStack hint) {
        ghost(g, t.veil, x, y, hint);
    }

    static void ghost(GuiGraphics g, int veil, int x, int y, ItemStack hint) {
        g.renderFakeItem(hint, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, veil);
        g.pose().popPose();
    }

    static ItemStack shard() {
        return new ItemStack(ModContent.ARCANE_SHARD.get());
    }

    static ItemStack dust() {
        return new ItemStack(ModContent.CRYSTAL_DUST.get());
    }

    static void heading(GuiGraphics g, Font font, Theme t, Component text) {
        heading(g, font, t, text, HEAD_Y);
    }

    /** A list heading with a fine rule. */
    static void heading(GuiGraphics g, Font font, Theme t, Component text, int y) {
        int w = Math.min(font.width(text), LIST_W);
        fitted(g, font, text, LIST_X + (LIST_W - w) / 2, y, LIST_W, t.head);
        g.fill(LIST_X, y + 10, LIST_X + LIST_W, y + 11, t.rule);
        g.fill(LIST_X + LIST_W / 2 - 1, y + 9, LIST_X + LIST_W / 2 + 2, y + 12, t.rule);
    }

    static void press(GuiGraphics g, Font font, Theme t, int x, int y, Component label, boolean enabled, boolean hover) {
        g.blit(t.tex, x - 1, y - 1, enabled ? (hover ? 164 : 82) : 0, 318, 82, 20, W, TEX_H);
        g.drawString(font, label, x + (BTN_W - font.width(label)) / 2, y + 5, enabled ? t.btnOn : t.btnOff, false);
    }

    /** A material count, centred. */
    static void count(GuiGraphics g, Theme t, int have, int need, int cx, int y, boolean enough) {
        tinyCentered(g, Component.literal(have + "/" + need), cx, y, enough ? t.ok : t.bad);
    }

    /** A bright colour made readable on this theme's page. */
    static int readable(Theme t, int rgb) {
        if (!t.light) return rgb;
        int r = rgb >> 16 & 255, gr = rgb >> 8 & 255, b = rgb & 255;
        double lum = 0.3 * r + 0.59 * gr + 0.11 * b, k = lum > 95 ? 95 / lum : 1;
        return (int) (r * k) << 16 | (int) (gr * k) << 8 | (int) (b * k);
    }

    /** Text without its own colours. */
    static Component plain(Component c) {
        return Component.literal(c.getString());
    }

    /** The preview in the result socket: the item as it will be, faded while it can't be paid for. */
    static void result(GuiGraphics g, Theme t, int x, int y, ItemStack stack, boolean ready) {
        if (stack.isEmpty()) return;
        if (ready) g.renderFakeItem(stack, x, y);
        else ghost(g, t, x, y, stack);
    }
}
