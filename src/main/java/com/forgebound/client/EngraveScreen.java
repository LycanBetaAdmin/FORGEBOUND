package com.forgebound.client;

import com.forgebound.enhance.EngraveMenu;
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
import static com.forgebound.client.StationUi.*;

/**
 * The Rune Engraving Table, Engrave tab: the item in the rune circle with its Arcane Shards (left), XP cost (top) and tier
 * (bottom), the result after the arrow and the Engrave / Remove button. On the right a checklist of enhancements (engraved
 * ones ticked); click one to select it, then press the button.
 */
public class EngraveScreen extends AbstractContainerScreen<EngraveMenu> {
    private static final Theme T = StationUi.ENGRAVE;
    // the table's three tabs, shared with TransferScreen (1) and EnhanceScreen (2)
    static final ItemStack[] TAB_ICONS = {new ItemStack(Items.ENCHANTED_BOOK), new ItemStack(Items.ENDER_EYE), new ItemStack(Items.NETHER_STAR)};
    static final Component[] TAB_LABELS = {Component.translatable("screen.forgebound.tab.engrave.short"), Component.translatable("screen.forgebound.tab.transfer.short"), Component.translatable("screen.forgebound.tab.enhance.short")};
    static final Component[] TAB_TIPS = {Component.translatable("screen.forgebound.tab.engrave"), Component.translatable("screen.forgebound.tab.transfer"), Component.translatable("screen.forgebound.tab.enhance")};
    private static final int GEAR_X = EngraveMenu.GEAR_X, GEAR_Y = EngraveMenu.GEAR_Y, TOP_Y = EngraveMenu.TOP_Y, BOTTOM_Y = EngraveMenu.BOTTOM_Y, LEFT_X = EngraveMenu.LEFT_X, RESULT_X = EngraveMenu.RESULT_X;
    private static final int LIST_Y = 46, ROW_H = 12, BOX = 7;
    private int selected = -1;

    public EngraveScreen(EngraveMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = StationUi.W;
        imageHeight = StationUi.H;
        inventoryLabelX = EngraveMenu.INV_X;
        inventoryLabelY = EngraveMenu.INV_Y - 10;
    }

    private int rowAt(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x < LIST_X || x >= LIST_X + LIST_W || y < LIST_Y - 2) return -1;
        int i = (y - LIST_Y + 2) / ROW_H;
        return i < menu.offered().size() ? i : -1;
    }

    private Enhancement selection() {
        List<Enhancement> offered = menu.offered();
        return selected >= 0 && selected < offered.size() ? offered.get(selected) : null;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (selected >= menu.offered().size()) selected = -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null && minecraft.player != null) {
            int tab = tabAt(mx, my, leftPos, topPos, TAB_ICONS.length);
            if (tab == 1 || tab == 2) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, tab == 1 ? EngraveMenu.BUTTON_TRANSFER_TAB : EngraveMenu.BUTTON_ENHANCE_TAB);
                return true;
            }
            int row = rowAt(mx, my);
            if (row >= 0) {
                selected = row;
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 0.8F));
                return true;
            }
            if (ready() && over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    private boolean engraved(Enhancement e) {
        return e != null && Enhancements.get(menu.gear()).contains(e);
    }

    private boolean ready() {
        Enhancement e = selection();
        return e != null && minecraft != null && minecraft.player != null && menu.blocked(minecraft.player, e) == null;
    }

    /** The item after the selected engraving or removal. */
    private ItemStack preview() {
        Enhancement e = selection();
        if (e == null || menu.gear().isEmpty() || (!engraved(e) && Enhancements.free(menu.gear()) <= 0)) return ItemStack.EMPTY;
        ItemStack out = menu.gear().copy();
        Map<Enhancement, Integer> m = new LinkedHashMap<>(Enhancements.levels(out));
        if (m.remove(e) == null) m.put(e, 1);
        Enhancements.set(out, m);
        return out;
    }

    private int levels() {
        return menu.gear().isEmpty() || engraved(selection()) ? 0 : Enhancements.applyLevels(menu.tier());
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
            Enhancement e = menu.offered().get(row);
            g.renderTooltip(font, e.line(Math.max(1, Enhancements.level(menu.gear(), e))), mx, my);
        } else if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H) && minecraft != null && minecraft.player != null) {
            Enhancement e = selection();
            Component why = menu.gear().isEmpty() ? Component.translatable("screen.forgebound.engrave.place")
                    : e == null ? Component.translatable("screen.forgebound.engrave.select") : menu.blocked(minecraft.player, e);
            if (why != null) g.renderTooltip(font, why.copy().withColor(0xFF6B6B), mx, my);
            else g.renderTooltip(font, e.line(Math.max(1, Enhancements.level(menu.gear(), e))), mx, my);
        } else if (over(mx, my, leftPos + RESULT_X, topPos + GEAR_Y, 16, 16) && !preview().isEmpty()) {
            g.renderTooltip(font, preview(), mx, my);
        } else if (levels() > 0 && over(mx, my, leftPos + GEAR_X, topPos + TOP_Y, 16, 16)) {
            g.renderTooltip(font, Component.translatable("screen.forgebound.engrave.levels", levels()), mx, my);
        } else {
            renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, T.inv, false);
        ItemStack gear = menu.gear();
        if (gear.isEmpty()) {
            smallCentered(g, Component.translatable("screen.forgebound.engrave.place"), MID, 119, T.faint);
        } else {
            Tier tier = menu.tier();
            smallCentered(g, Component.literal("Tier " + tier.roman() + " · " + tier.displayName().getString()), MID, 114, readable(T, tier.color()));
            int have = Enhancements.get(gear).size(), max = Enhancements.slots(tier);
            smallCentered(g, Component.translatable("screen.forgebound.engrave.count", have, max), MID, 123, have >= max ? T.accent : T.ink);
            int shards = engraved(selection()) ? Enhancements.removeShards(tier) : Enhancements.applyShards(tier);
            count(g, T, menu.shards(), shards, LEFT_X + 4, GEAR_Y + 20, menu.shards() >= shards);
        }
        heading(g, font, T, Component.translatable("screen.forgebound.engrave.available"));
        List<Enhancement> offered = menu.offered();
        if (offered.isEmpty()) {
            wrapped(g, font, Component.translatable("screen.forgebound.engrave.hint"), LIST_X, LIST_Y + 1, LIST_W, 8, T.faint);
            return;
        }
        List<Enhancement> have = Enhancements.get(gear);
        for (int i = 0; i < offered.size(); i++) {
            Enhancement e = offered.get(i);
            int y = LIST_Y + i * ROW_H;
            boolean on = have.contains(e);
            String v = e.value(Math.max(1, Enhancements.level(gear, e)));
            int vx = LIST_X + LIST_W - 1 - (int) (font.width(v) * 0.75F);
            fitted(g, font, e.displayName(), LIST_X + BOX + 4, y, vx - (LIST_X + BOX + 6), on ? T.head : T.ink);
            small(g, font, Component.literal(v), vx, y + 1, on ? T.ok : T.accent);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean ready = ready();
        background(g, font, T, x, y, title, 0, mx, my, TAB_ICONS, TAB_LABELS);
        if (ready) flow(g, T, x + 163, y + 66, 26, 13);
        List<Enhancement> have = Enhancements.get(menu.gear()), offered = menu.offered();
        int hover = rowAt(mx, my);
        for (int i = 0; i < offered.size(); i++) {
            int bx = x + LIST_X + 1, by = y + LIST_Y + i * ROW_H;
            if (i == selected || i == hover) g.fill(x + LIST_X - 1, by - 2, x + LIST_X + LIST_W + 1, by + ROW_H - 2, i == selected ? T.rowSel : T.rowHover);
            boolean on = have.contains(offered.get(i));
            g.fill(bx, by, bx + BOX, by + BOX, T.box);
            frame(g, bx, by, BOX, BOX, on ? T.tick : T.rowFrame);
            if (on) g.fill(bx + 2, by + 2, bx + BOX - 2, by + BOX - 2, T.tick);
        }
        Slot shard = menu.slots.get(EngraveMenu.SHARD);
        if (menu.gear().isEmpty()) StationUi.ghost(g, T, x + GEAR_X, y + GEAR_Y, new ItemStack(Items.IRON_SWORD));
        if (!shard.hasItem()) StationUi.ghost(g, T, x + shard.x, y + shard.y, shard());
        runeSocket(g, T, x + EngraveMenu.RIGHT_X, y + GEAR_Y);
        xpSocket(g, font, T, x + GEAR_X, y + TOP_Y, levels(), canPayLevels(levels()));
        tierSocket(g, font, T, x + GEAR_X, y + BOTTOM_Y, menu.gear(), menu.tier().roman(), menu.tier().color());
        result(g, T, x + RESULT_X, y + GEAR_Y, preview(), ready);
        press(g, font, T, x + BTN_X, y + BTN_Y, Component.translatable(engraved(selection()) ? "screen.forgebound.engrave.remove_btn" : "screen.forgebound.engrave.apply_btn"), ready,
                over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }
}
