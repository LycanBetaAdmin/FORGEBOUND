package com.forgebound.client;

import com.forgebound.content.ModContent;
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

import java.util.List;

import static com.forgebound.client.ForgeUi.*;

/**
 * The Rune Engraving Table, Enhance tab: the item in a violet rune circle, the cost of the next level (Arcane Shards,
 * Crystal Dust, XP levels) and the Enhance button. On the right: the enhancements engraved on the item with their level
 * as pips and the bonus now and after; click one to select it, then press the button.
 */
public class EnhanceScreen extends AbstractContainerScreen<EnhanceMenu> {
    private static final int BTN_X = 98, BTN_Y = 130, BTN_W = 64, BTN_H = 18;
    private static final int LIST_X = RIGHT_X + 5, LIST_W = RIGHT_W - 10, LIST_Y = 42, ROW_H = 23, ROWS = 5;
    private int selected = -1;

    public EnhanceScreen(EnhanceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = W;
        imageHeight = H;
        inventoryLabelX = INV_X;
        inventoryLabelY = INV_Y - 11;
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
            int tab = tabAt(mx, my, leftPos, topPos, EngraveScreen.TAB_ICONS.length);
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
            Enhancement e = selection();
            if (e != null && over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H) && menu.blocked(minecraft.player, e) == null) {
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

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int tab = tabAt(mx, my, leftPos, topPos, EngraveScreen.TAB_ICONS.length);
        int row = rowAt(mx, my);
        if (tab >= 0) {
            g.renderTooltip(font, EngraveScreen.TAB_TIPS[tab], mx, my);
        } else if (row >= 0) {
            Enhancement e = menu.engraved().get(row);
            g.renderTooltip(font, e.line(Enhancements.level(menu.gear(), e)), mx, my);
        } else if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)) {
            Component why = why();
            Enhancement e = selection();
            if (why != null) g.renderTooltip(font, why.copy().withColor(0xFF6B6B), mx, my);
            else if (e != null) g.renderTooltip(font, e.line(Enhancements.level(menu.gear(), e) + 1), mx, my);
        } else {
            renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LAVENDER, false);
        ItemStack gear = menu.gear();
        if (gear.isEmpty()) {
            smallCentered(g, Component.translatable("screen.forgebound.engrave.place"), 130, 72, MUTED);
        } else {
            Tier tier = menu.tier();
            smallCentered(g, Component.literal("Tier " + tier.roman() + " · ").append(tier.displayName()), 130, 69, tier.color());
            smallCentered(g, Component.translatable("screen.forgebound.engrave.count", menu.engraved().size(), Enhancements.slots(tier)), 130, 77, LAVENDER);
        }
        header(g, font, CENTER_X, CENTER_W, 86, Component.translatable("screen.forgebound.engrave.cost"));
        Enhancement sel = selection();
        int level = sel == null ? 0 : Enhancements.level(gear, sel);
        if (level > 0 && level < Enhancements.maxLevel()) {
            for (int s = EnhanceMenu.SHARD; s <= EnhanceMenu.DUST; s++) {
                Slot slot = menu.slots.get(s);
                int need = menu.need(s, level + 1);
                tinyCentered(g, Component.literal(menu.count(s) + "/" + need), slot.x + 8, slot.y + 19, menu.count(s) >= need ? GREEN : RED);
            }
            int xp = Enhancements.upgradeLevels(menu.tier(), level + 1);
            boolean ok = minecraft == null || minecraft.player == null || minecraft.player.getAbilities().instabuild || minecraft.player.experienceLevel >= xp;
            small(g, font, Component.translatable("screen.forgebound.engrave.levels", xp), 133, 105, ok ? GREEN : RED);
        } else if (level > 0) {
            small(g, font, Component.translatable("screen.forgebound.enhance.maxed"), 133, 105, GOLD_LIGHT & 0xFFFFFF);
        }
        // right: the engraved enhancements
        header(g, font, RIGHT_X, RIGHT_W, 28, Component.translatable("screen.forgebound.enhance.engraved"));
        List<Enhancement> list = menu.engraved();
        if (list.isEmpty()) {
            wrapped(g, font, Component.translatable(gear.isEmpty() ? "screen.forgebound.enhance.hint" : "screen.forgebound.enhance.none"), LIST_X + 1, 44, RIGHT_W - 12, 8, MUTED);
            return;
        }
        for (int i = 0; i < rows(); i++) {
            Enhancement e = list.get(i);
            int y = LIST_Y + i * ROW_H, lv = Enhancements.level(gear, e);
            Component roman = Component.literal(Enhancement.roman(lv));
            int rx = LIST_X + LIST_W - 3 - font.width(roman);
            g.drawString(font, roman, rx, y + 2, GOLD_LIGHT & 0xFFFFFF, false);
            fitted(g, font, e.displayName(), LIST_X + 3, y + 2, rx - LIST_X - 6, IVORY);
            boolean max = lv >= Enhancements.maxLevel();
            Component value = Component.literal(e.value(lv)).withColor(GREEN);
            if (!max) value = value.copy().append(Component.literal(" > ").withColor(MUTED)).append(Component.literal(e.value(lv + 1)).withColor(GOLD_LIGHT & 0xFFFFFF));
            int vw = (int) (font.width(value) * 0.75F);
            small(g, font, value, LIST_X + LIST_W - 3 - vw, y + 13, 0xFFFFFF);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        panel(g, font, x, y, title);
        tabs(g, font, x, y, 2, mx, my, EngraveScreen.TAB_ICONS, EngraveScreen.TAB_LABELS);
        runeCircle(g, x + 105, y + 52, 14, VIOLET);
        List<Enhancement> list = menu.engraved();
        int hover = rowAt(mx, my), max = Enhancements.maxLevel();
        for (int i = 0; i < rows(); i++) {
            int rx = x + LIST_X, ry = y + LIST_Y + i * ROW_H;
            boolean on = i == selected;
            g.fill(rx, ry, rx + LIST_W, ry + ROW_H - 2, on ? 0xFF3A2A1A : i == hover ? 0xFF2A2236 : 0xFF1C1626);
            frame(g, rx, ry, LIST_W, ROW_H - 2, on ? GOLD : STEEL_DARK);
            int lv = Enhancements.level(menu.gear(), list.get(i));
            for (int k = 0; k < Math.min(max, 8); k++) { // level pips
                int px = rx + 3 + k * 5, py = ry + 14;
                g.fill(px, py, px + 4, py + 4, k < lv ? GOLD_LIGHT : 0xFF3A3046);
                if (k < lv) g.fill(px + 1, py + 1, px + 3, py + 3, 0xFFFFF3B5);
            }
        }
        for (Slot s : menu.slots) slot(g, x + s.x - 1, y + s.y - 1, s.index == EnhanceMenu.GEAR);
        hint(g, EnhanceMenu.GEAR, new ItemStack(Items.IRON_SWORD));
        hint(g, EnhanceMenu.SHARD, new ItemStack(ModContent.ARCANE_SHARD.get()));
        hint(g, EnhanceMenu.DUST, new ItemStack(ModContent.CRYSTAL_DUST.get()));
        button(g, font, x + BTN_X, y + BTN_Y, BTN_W, BTN_H, Component.translatable("screen.forgebound.enhance.button"), why() == null,
                over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }

    private void hint(GuiGraphics g, int index, ItemStack stack) {
        Slot s = menu.slots.get(index);
        if (!s.hasItem()) ghost(g, leftPos + s.x, topPos + s.y, stack);
    }
}
