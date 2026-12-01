package com.forgebound.client;

import com.forgebound.enhance.EngraveMenu;
import com.forgebound.enhance.EnhanceMenu;
import com.forgebound.enhance.Enhancement;
import com.forgebound.enhance.Enhancements;
import com.forgebound.tier.Tier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.forgebound.client.ForgeUi.*;
import static com.forgebound.client.RuneUi.*;

/**
 * The Rune Engraving Table, Enhance tab: the item in the rune circle with its Arcane Shards (left), Crystal Dust (right),
 * XP cost (top) and tier (bottom), the result after the arrow and the Enhance button. On the right the enhancements
 * engraved on the item with their level as pips and the bonus now and after; click one to select it.
 */
public class EnhanceScreen extends AbstractContainerScreen<EnhanceMenu> {
    private static final int LIST_Y = 45, ROW_H = 23, ROWS = 5;
    private int selected = -1;

    public EnhanceScreen(EnhanceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = RuneUi.W;
        imageHeight = RuneUi.H;
        inventoryLabelX = EngraveMenu.INV_X;
        inventoryLabelY = EngraveMenu.INV_Y - 10;
    }

    private int rows() {
        return Math.min(ROWS, menu.engraved().size());
    }

    private int rowAt(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x < LIST_X || x >= LIST_X + LIST_W || y < LIST_Y) return -1;
        int i = (y - LIST_Y) / ROW_H;
        return i < rows() ? i : -1;
    }

    private Enhancement selection() {
        List<Enhancement> list = menu.engraved();
        return selected >= 0 && selected < list.size() ? list.get(selected) : null;
    }

    /** Level the selection would be raised to (0 = none selected or already at the top). */
    private int next() {
        Enhancement e = selection();
        int level = e == null ? 0 : Enhancements.level(menu.gear(), e);
        return level > 0 && level < Enhancements.maxLevel() ? level + 1 : 0;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int n = rows();
        if (selected >= n) selected = -1;
        if (selected < 0 && n == 1) selected = 0; // only one choice
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null && minecraft.player != null) {
            int tab = tabAt(mx, my, leftPos, topPos, TAB_ICONS.length);
            if (tab == 0 || tab == 1) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, tab == 0 ? EnhanceMenu.BUTTON_ENGRAVE_TAB : EnhanceMenu.BUTTON_TRANSFER_TAB);
                return true;
            }
            int row = rowAt(mx, my);
            if (row >= 0) {
                selected = row;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.8F));
                return true;
            }
            if (why() == null && over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    /** Why the button does nothing right now (null = it works). */
    private Component why() {
        if (menu.gear().isEmpty()) return Component.translatable("screen.forgebound.engrave.place");
        if (menu.engraved().isEmpty()) return Component.translatable("screen.forgebound.enhance.none");
        Enhancement e = selection();
        if (e == null) return Component.translatable("screen.forgebound.engrave.select");
        return minecraft == null || minecraft.player == null ? null : menu.blocked(minecraft.player, e);
    }

    private ItemStack preview() {
        int next = next();
        if (next == 0) return ItemStack.EMPTY;
        ItemStack out = menu.gear().copy();
        Map<Enhancement, Integer> m = new LinkedHashMap<>(Enhancements.levels(out));
        m.put(selection(), next);
        Enhancements.set(out, m);
        return out;
    }

    private int levels() {
        return next() == 0 ? 0 : Enhancements.upgradeLevels(menu.tier(), next());
    }

    private boolean canPayLevels(int n) {
        return minecraft == null || minecraft.player == null || minecraft.player.getAbilities().instabuild || minecraft.player.experienceLevel >= n;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int tab = tabAt(mx, my, leftPos, topPos, TAB_ICONS.length);
        int row = rowAt(mx, my);
        if (tab >= 0) {
            g.renderTooltip(font, TAB_TIPS[tab], mx, my);
        } else if (row >= 0) {
            Enhancement e = menu.engraved().get(row);
            g.renderTooltip(font, e.line(Enhancements.level(menu.gear(), e)), mx, my);
        } else if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)) {
            Component why = why();
            if (why != null) g.renderTooltip(font, why.copy().withColor(0xFF6B6B), mx, my);
            else g.renderTooltip(font, selection().line(next()), mx, my);
        } else if (onResult(mx, my, leftPos, topPos) && !preview().isEmpty()) {
            g.renderTooltip(font, preview(), mx, my);
        } else if (levels() > 0 && over(mx, my, leftPos + GEAR_X, topPos + TOP_Y, 16, 16)) {
            g.renderTooltip(font, Component.translatable("screen.forgebound.engrave.levels", levels()), mx, my);
        } else {
            renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LAVENDER, false);
        ItemStack gear = menu.gear();
        if (gear.isEmpty()) {
            smallCentered(g, Component.translatable("screen.forgebound.engrave.place"), MID, 119, FAINT);
        } else {
            Tier tier = menu.tier();
            smallCentered(g, Component.literal("Tier " + tier.roman() + " · " + tier.displayName().getString()), MID, 114, onPaper(tier.color()));
            boolean maxed = selection() != null && next() == 0;
            smallCentered(g, maxed ? Component.translatable("screen.forgebound.enhance.maxed")
                    : Component.translatable("screen.forgebound.engrave.count", menu.engraved().size(), Enhancements.slots(tier)), MID, 123, maxed ? GOLD_INK : INK);
        }
        if (next() > 0) {
            for (int s = EnhanceMenu.SHARD; s <= EnhanceMenu.DUST; s++) {
                Slot slot = menu.slots.get(s);
                int need = menu.need(s, next());
                tinyCentered(g, Component.literal(menu.count(s) + "/" + need), slot.x + (s == EnhanceMenu.SHARD ? 4 : 12), slot.y + 20, menu.count(s) >= need ? OK : BAD);
            }
        }
        heading(g, font, Component.translatable("screen.forgebound.enhance.engraved"));
        List<Enhancement> list = menu.engraved();
        if (list.isEmpty()) {
            wrapped(g, font, Component.translatable(gear.isEmpty() ? "screen.forgebound.enhance.hint" : "screen.forgebound.enhance.none"), LIST_X, LIST_Y + 2, LIST_W, 8, FAINT);
            return;
        }
        for (int i = 0; i < rows(); i++) {
            Enhancement e = list.get(i);
            int y = LIST_Y + i * ROW_H, lv = Enhancements.level(gear, e);
            Component roman = Component.literal(Enhancement.roman(lv));
            int rx = LIST_X + LIST_W - 3 - font.width(roman);
            g.drawString(font, roman, rx, y + 2, GOLD_INK, false);
            fitted(g, font, e.displayName(), LIST_X + 3, y + 2, rx - LIST_X - 6, INK);
            Component value = Component.literal(e.value(lv)).withColor(OK);
            if (lv < Enhancements.maxLevel()) value = value.copy().append(Component.literal(" > ").withColor(FAINT)).append(Component.literal(e.value(lv + 1)).withColor(VIOLET_INK));
            int vw = (int) (font.width(value) * 0.75F);
            small(g, font, value, LIST_X + LIST_W - 3 - vw, y + 13, 0xFFFFFF);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean ready = why() == null;
        background(g, font, x, y, title, 2, mx, my, ready);
        List<Enhancement> list = menu.engraved();
        int hover = rowAt(mx, my), max = Enhancements.maxLevel();
        for (int i = 0; i < rows(); i++) {
            int rx = x + LIST_X, ry = y + LIST_Y + i * ROW_H;
            boolean on = i == selected;
            g.fill(rx, ry, rx + LIST_W, ry + ROW_H - 2, on ? 0xFFDCCBEE : i == hover ? 0xFFF3EBD6 : 0xFFDDD1B2);
            frame(g, rx, ry, LIST_W, ROW_H - 2, on ? 0xFF5A2E9E : 0xFFB9AF98);
            int lv = Enhancements.level(menu.gear(), list.get(i));
            for (int k = 0; k < Math.min(max, 6); k++) { // level pips
                int px = rx + 3 + k * 5, py = ry + 14;
                g.fill(px, py, px + 4, py + 4, k < lv ? 0xFF5A2E9E : 0xFFB9AF98);
                if (k < lv) g.fill(px + 1, py + 1, px + 3, py + 3, 0xFFB06BFF);
            }
        }
        hint(g, EnhanceMenu.GEAR, new ItemStack(Items.IRON_SWORD));
        hint(g, EnhanceMenu.SHARD, shard());
        hint(g, EnhanceMenu.DUST, dust());
        xpSocket(g, font, x + GEAR_X, y + TOP_Y, levels(), canPayLevels(levels()));
        tierSocket(g, font, x + GEAR_X, y + BOTTOM_Y, menu.gear(), menu.tier().roman(), menu.tier().color());
        result(g, x + RESULT_X, y + RESULT_Y, preview(), ready);
        press(g, font, x + BTN_X, y + BTN_Y, Component.translatable("screen.forgebound.enhance.button"), ready, over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }

    private void hint(GuiGraphics g, int index, ItemStack stack) {
        Slot s = menu.slots.get(index);
        if (!s.hasItem()) RuneUi.ghost(g, leftPos + s.x, topPos + s.y, stack);
    }
}
