package com.forgebound.client;

import com.forgebound.anvil.ForgeAnvilMenu;
import com.forgebound.anvil.RerollMenu;
import com.forgebound.content.ModContent;
import com.forgebound.tier.Tier;
import com.forgebound.unique.UniqueAttribute;
import com.forgebound.unique.Uniques;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.forgebound.client.ForgeUi.*;
import static com.forgebound.client.StationUi.*;

/**
 * The Forge Anvil, Reroll tab (fate's table): the item at the hub of a wheel with Fortune Dice, Soul Essence, an optional
 * Fortune Crystal and Sealing Runes on it, an unknown card dealt beside it, the attribute pools it can draw from and the
 * Reroll button. On the right: the Unique Attributes, each with a seal box when the item holds two.
 */
public class RerollScreen extends AbstractContainerScreen<RerollMenu> {
    private static final Theme T = StationUi.REROLL;
    private static final int LIST_Y = 46, ROW_H = 37, BOX = 8;

    public RerollScreen(RerollMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = StationUi.W;
        imageHeight = StationUi.H;
        inventoryLabelX = ForgeAnvilMenu.INV_X;
        inventoryLabelY = RerollMenu.INV_Y - 10;
    }

    private boolean canSeal() {
        return !menu.gear().isEmpty() && Uniques.slots(menu.tier()) > 1;
    }

    private int rowAt(double mx, double my) {
        int x = (int) mx - leftPos, y = (int) my - topPos;
        if (x < LIST_X || x >= LIST_X + LIST_W || y < LIST_Y) return -1;
        int i = (y - LIST_Y) / ROW_H;
        return i < Uniques.get(menu.gear()).size() ? i : -1;
    }

    private boolean overBox(double mx, double my, int row) {
        return over(mx, my, leftPos + LIST_X, topPos + LIST_Y + row * ROW_H, BOX, BOX);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            if (tabAt(mx, my, leftPos, topPos, ForgeAnvilScreen.TAB_ICONS.length) == 0) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RerollMenu.BUTTON_REFORGE_TAB);
                return true;
            }
            int row = rowAt(mx, my);
            if (row >= 0 && canSeal() && overBox(mx, my, row)) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RerollMenu.BUTTON_SEAL + row);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
            if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H) && menu.blocked() == null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, RerollMenu.BUTTON_REROLL);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        List<Component> tip = new ArrayList<>();
        int tab = tabAt(mx, my, leftPos, topPos, ForgeAnvilScreen.TAB_ICONS.length);
        int row = rowAt(mx, my);
        if (tab >= 0) {
            tip.add(Component.translatable(tab == 0 ? "screen.forgebound.tab.reforge" : "screen.forgebound.tab.reroll"));
        } else if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H) || over(mx, my, leftPos + RerollMenu.RESULT_X, topPos + RerollMenu.RESULT_Y, 16, 16)) {
            Component why = menu.blocked();
            tip.add(why == null ? Component.translatable("screen.forgebound.reroll.go").withColor(0xFFD15C) : why.copy().withColor(0xFF6B6B));
            if (why == null && menu.premium()) tip.add(Component.translatable("screen.forgebound.reroll.premium").withColor(0xE3B8FF));
        } else if (row >= 0) {
            UniqueAttribute a = Uniques.get(menu.gear()).get(row);
            tip.add(a.displayName());
            tip.add(a.description(menu.tier().level()));
            if (canSeal()) tip.add(Component.translatable(menu.sealed(row) ? "screen.forgebound.reroll.unseal" : "screen.forgebound.reroll.seal").withColor(0x9C88BC));
        }
        if (!tip.isEmpty()) g.renderComponentTooltip(font, tip, mx, my);
        else renderTooltip(g, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, T.inv, false);
        ItemStack gear = menu.gear();
        if (gear.isEmpty()) {
            smallCentered(g, Component.translatable("screen.forgebound.anvil.place_short"), MID, 121, T.faint);
        } else {
            Tier tier = menu.tier();
            smallCentered(g, Component.literal("Tier " + tier.roman() + " · " + tier.displayName().getString()), MID, 119, readable(T, tier.color()));
            // the pools this tier can draw from
            UniqueAttribute.Pool[] pools = UniqueAttribute.Pool.values();
            float total = 0;
            for (UniqueAttribute.Pool p : pools) total += font.width(pool(p)) * 0.65F + 5;
            float px = MID - (total - 5) / 2;
            for (UniqueAttribute.Pool p : pools) {
                boolean open = tier.level() >= p.minTier && !(menu.premium() && p == UniqueAttribute.Pool.BASE && tier.level() >= UniqueAttribute.Pool.RARE.minTier);
                float pw = font.width(pool(p)) * 0.65F;
                tinyCentered(g, pool(p), (int) (px + pw / 2), 127, open ? T.ok : T.faint);
                px += pw + 5;
            }
        }
        for (int s = RerollMenu.DICE; s <= RerollMenu.RUNE; s++) {
            Slot slot = menu.slots.get(s);
            int need = menu.need(s);
            boolean optional = s == RerollMenu.CRYSTAL || s == RerollMenu.RUNE;
            if (need <= 0 && !optional) continue;
            tinyCentered(g, Component.literal(need <= 0 ? "opt" : slot.getItem().getCount() + "/" + need), slot.x + 8, slot.y == RerollMenu.TOP_Y ? slot.y - 9 : slot.y + 21,
                    need <= 0 ? T.faint : menu.has(s) ? T.ok : T.bad);
        }
        g.drawString(font, "?", RerollMenu.RESULT_X + 8 - font.width("?") / 2, RerollMenu.RESULT_Y + 4, menu.blocked() == null ? 0xFFE08A : 0xC86A70, false);
        // right: the attributes
        heading(g, font, T, Component.translatable("screen.forgebound.section.unique"));
        if (gear.isEmpty()) {
            wrapped(g, font, Component.translatable("screen.forgebound.reroll.hint"), LIST_X, LIST_Y, LIST_W, 6, T.faint);
            return;
        }
        Tier tier = menu.tier();
        List<UniqueAttribute> attrs = Uniques.get(gear);
        int slots = Uniques.slots(tier);
        for (int i = 0; i < slots; i++) {
            int ry = LIST_Y + i * ROW_H, tx = LIST_X + (slots > 1 ? BOX + 3 : 0), tw = LIST_X + LIST_W - tx;
            if (i < attrs.size()) {
                UniqueAttribute a = attrs.get(i);
                fitted(g, font, a.displayName(), tx, ry, tw, T.accent);
                wrapped(g, font, plain(a.description(tier.level())), tx, ry + 10, tw, 3, T.ink);
            } else {
                small(g, font, Component.translatable("screen.forgebound.reroll.empty"), tx, ry + 2, T.faint);
            }
        }
        Component why = menu.blocked();
        wrapped(g, font, why != null ? why : Component.translatable(slots > 1 ? "screen.forgebound.reroll.seal_hint" : "screen.forgebound.reroll.ready"),
                LIST_X, 120, LIST_W, 5, why != null ? T.bad : T.faint);
    }

    private static Component pool(UniqueAttribute.Pool p) {
        return Component.translatable("screen.forgebound.reroll.pool." + p.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean ready = menu.blocked() == null;
        background(g, font, T, x, y, title, 1, mx, my, ForgeAnvilScreen.TAB_ICONS, ForgeAnvilScreen.TAB_LABELS);
        if (ready) flow(g, T, x + 169, y + 69, 9, 3);
        if (canSeal()) {
            int n = Uniques.get(menu.gear()).size();
            for (int i = 0; i < n; i++) {
                int bx = x + LIST_X, by = y + LIST_Y + i * ROW_H;
                boolean on = menu.sealed(i);
                g.fill(bx, by, bx + BOX, by + BOX, T.box);
                frame(g, bx, by, BOX, BOX, on ? T.selFrame : T.rowFrame);
                if (on) g.fill(bx + 2, by + 2, bx + BOX - 2, by + BOX - 2, T.tick);
            }
        }
        hint(g, RerollMenu.GEAR, new ItemStack(Items.IRON_SWORD));
        hint(g, RerollMenu.DICE, new ItemStack(ModContent.FORTUNE_DICE.get()));
        hint(g, RerollMenu.ESSENCE, new ItemStack(ModContent.SOUL_ESSENCE.get()));
        hint(g, RerollMenu.CRYSTAL, new ItemStack(ModContent.FORTUNE_CRYSTAL.get()));
        hint(g, RerollMenu.RUNE, new ItemStack(ModContent.SEALING_RUNE.get()));
        press(g, font, T, x + BTN_X, y + BTN_Y, Component.translatable("screen.forgebound.reroll.button"), ready, over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }

    private void hint(GuiGraphics g, int index, ItemStack stack) {
        Slot s = menu.slots.get(index);
        if (!s.hasItem()) StationUi.ghost(g, T, leftPos + s.x, topPos + s.y, stack);
    }
}
