package com.forgebound.client;

import com.forgebound.Forgebound;
import com.forgebound.content.ModContent;
import com.forgebound.enhance.EngraveMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.forgebound.client.ForgeUi.*;

/**
 * The stations' look, shared by the Rune Engraving Table's and the Forge Anvil's tabs (340 x 262): a brick border round a parchment page with the
 * item in a rune circle, four sockets, an arrow and the result socket, and a list on the right. The background is
 * textures/gui/rune_table.png (tools/texgen/GenRuneGui.java); tabs, buttons and text are drawn here.
 */
final class RuneUi {
    static final int W = 340, H = 262;
    /** Sockets: top-left of the 16 x 16 well. */
    static final int GEAR_X = EngraveMenu.GEAR_X, GEAR_Y = EngraveMenu.GEAR_Y, TOP_Y = EngraveMenu.TOP_Y, BOTTOM_Y = EngraveMenu.BOTTOM_Y, LEFT_X = EngraveMenu.LEFT_X, RIGHT_SOCKET_X = EngraveMenu.RIGHT_X,
            RESULT_X = EngraveMenu.RESULT_X, RESULT_Y = GEAR_Y;
    static final int LIST_X = 238, LIST_W = 90, HEAD_Y = 31, MID = 156;
    static final int BTN_X = 116, BTN_Y = 134, BTN_W = 80, BTN_H = 18;
    static final int INK = 0x3A3026, FAINT = 0x8A7F68, OK = 0x2F7A1E, BAD = 0xB02A2A, GOLD_INK = 0x8F5E0C, VIOLET_INK = 0x5A2E9E;

    private static final ResourceLocation TEX = Forgebound.id("textures/gui/rune_table.png");
    static final ItemStack[] TAB_ICONS = {new ItemStack(Items.ENCHANTED_BOOK), new ItemStack(Items.ENDER_EYE), new ItemStack(Items.NETHER_STAR)};
    static final Component[] TAB_LABELS = {Component.translatable("screen.forgebound.tab.engrave.short"), Component.translatable("screen.forgebound.tab.transfer.short"), Component.translatable("screen.forgebound.tab.enhance.short")};
    static final Component[] TAB_TIPS = {Component.translatable("screen.forgebound.tab.engrave"), Component.translatable("screen.forgebound.tab.transfer"), Component.translatable("screen.forgebound.tab.enhance")};

    private RuneUi() {
    }

    /** The Rune Engraving Table's page. */
    static void background(GuiGraphics g, Font font, int x, int y, Component title, int tab, int mx, int my, boolean ready) {
        background(g, font, x, y, title, tab, mx, my, ready, TAB_ICONS, TAB_LABELS);
    }

    static void background(GuiGraphics g, Font font, int x, int y, Component title, int tab, int mx, int my, boolean ready, ItemStack[] icons, Component[] labels) {
        g.blit(TEX, x, y, 0, 0, W, H, W, 290);
        if (ready) g.blit(TEX, x + 163, y + 66, 0, 262, 26, 13, W, 290);
        int tw = font.width(title);
        fitted(g, font, title, x + W / 2 - Math.min(tw, 128) / 2, y + 8, 128, INK);
        for (int i = 0; i < icons.length; i++) {
            int tx = x + TABS_X + 3, ty = y + PANEL_Y + 4 + i * (TAB_H + 3);
            boolean on = i == tab, hover = tabAt(mx, my, x, y, icons.length) == i;
            int w = on ? 72 : TABS_W - 6;                       // the open tab runs onto the page
            g.fill(tx - 1, ty - 1, tx + (on ? 69 : w + 1), ty + TAB_H + 1, 0xFF0C090E);
            g.fill(tx, ty, tx + w, ty + TAB_H, on ? 0xFFE8DEC4 : hover ? 0xFFD3C6A0 : 0xFFB3A682);
            g.fill(tx, ty, tx + w - (on ? 3 : 0), ty + 1, on ? 0xFFC6B68F : 0xFF8F825F);
            g.fill(tx, ty + TAB_H - 1, tx + w - (on ? 3 : 0), ty + TAB_H, on ? 0xFFC6B68F : 0xFF8F825F);
            g.fill(tx, ty, tx + 1, ty + TAB_H, on ? 0xFFA8966C : 0xFF8F825F);
            g.renderItem(icons[i], tx + 3, ty + 3);
            fitted(g, font, labels[i], tx + 21, ty + 7, TABS_W - 30, on ? INK : 0x574C38);
        }
    }

    /** A rune carved into a socket nothing goes in. */
    static void runeSocket(GuiGraphics g, int x, int y) {
        g.blit(TEX, x, y, 30, 262, 16, 16, W, 290);
    }

    /** The XP cost in the top socket. */
    static void xpSocket(GuiGraphics g, Font font, int x, int y, int levels, boolean ok) {
        if (levels <= 0) {
            ghost(g, x, y, new ItemStack(Items.EXPERIENCE_BOTTLE));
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

    /** The item's tier numeral in the bottom socket (a rune without an item). */
    static void tierSocket(GuiGraphics g, Font font, int x, int y, ItemStack gear, String roman, int color) {
        if (gear.isEmpty()) runeSocket(g, x, y);
        else g.drawString(font, roman, x + 8 - font.width(roman) / 2, y + 4, color, true);
    }

    /** A hint item pressed faintly into an empty socket. */
    static void ghost(GuiGraphics g, int x, int y, ItemStack hint) {
        g.renderFakeItem(hint, x, y);
        g.pose().pushPose();
        g.pose().translate(0, 0, 200);
        g.fill(x, y, x + 16, y + 16, 0xA8969085);
        g.pose().popPose();
    }

    static ItemStack shard() {
        return new ItemStack(ModContent.ARCANE_SHARD.get());
    }

    static ItemStack dust() {
        return new ItemStack(ModContent.CRYSTAL_DUST.get());
    }

    /** List heading in ink with a fine rule. */
    static void heading(GuiGraphics g, Font font, Component text) {
        heading(g, font, text, HEAD_Y);
    }

    static void heading(GuiGraphics g, Font font, Component text, int y) {
        int w = Math.min(font.width(text), LIST_W);
        fitted(g, font, text, LIST_X + (LIST_W - w) / 2, y, LIST_W, VIOLET_INK);
        g.fill(LIST_X, y + 10, LIST_X + LIST_W, y + 11, 0xFFB9AF98);
        g.fill(LIST_X + LIST_W / 2 - 1, y + 9, LIST_X + LIST_W / 2 + 2, y + 12, 0xFF9C937F);
    }

    static void press(GuiGraphics g, Font font, int x, int y, Component label, boolean enabled, boolean hover) {
        g.fill(x - 1, y - 1, x + BTN_W + 1, y + BTN_H + 1, enabled ? 0xFF1C1230 : 0xFF9C937F);
        g.fill(x, y, x + BTN_W, y + BTN_H, enabled ? (hover ? 0xFF7A48C4 : 0xFF5A2E9E) : 0xFFC9BEA0);
        g.fill(x, y, x + BTN_W, y + 1, enabled ? 0xFFA878F0 : 0xFFDDD3B8);
        g.fill(x, y + BTN_H - 1, x + BTN_W, y + BTN_H, enabled ? 0xFF3A1C6C : 0xFFB3A682);
        int tw = font.width(label);
        g.drawString(font, label, x + (BTN_W - tw) / 2, y + 5, enabled ? 0xFFF3D0 : 0x938870, false);
    }

    /** A material count on the outer side of its socket. */
    static void socketCount(GuiGraphics g, Component text, int sx, int sy, int color) {
        if (sy == TOP_Y) tinyCentered(g, text, sx + 8, sy - 8, color);
        else if (sy == BOTTOM_Y) tinyCentered(g, text, sx + 8, sy + 20, color);
        else tinyCentered(g, text, sx + (sx == LEFT_X ? 4 : 12), sy + 20, color);
    }

    /** A colour dark enough to read on parchment. */
    static int onPaper(int rgb) {
        int r = rgb >> 16 & 255, gr = rgb >> 8 & 255, b = rgb & 255;
        double lum = 0.3 * r + 0.59 * gr + 0.11 * b, k = lum > 95 ? 95 / lum : 1;
        return (int) (r * k) << 16 | (int) (gr * k) << 8 | (int) (b * k);
    }

    /** Text without its own colours (bright ones don't read on parchment). */
    static Component plain(Component c) {
        return Component.literal(c.getString()).withStyle(Style.EMPTY);
    }

    static boolean onResult(double mx, double my, int left, int top) {
        return over(mx, my, left + RESULT_X, top + RESULT_Y, 16, 16);
    }

    /** The preview in the result socket: the item as it will be, faded while it can't be paid for. */
    static void result(GuiGraphics g, int x, int y, ItemStack stack, boolean ready) {
        if (stack.isEmpty()) return;
        if (ready) g.renderFakeItem(stack, x, y);
        else ghost(g, x, y, stack);
    }
}
