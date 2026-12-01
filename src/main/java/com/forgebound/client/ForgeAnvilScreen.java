package com.forgebound.client;

import com.forgebound.ForgeboundConfig;
import com.forgebound.anvil.ForgeAnvilMenu;
import com.forgebound.content.ModContent;
import com.forgebound.tier.Tier;
import com.forgebound.tier.Tiers;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.Locale;

import static com.forgebound.client.ForgeUi.*;
import static com.forgebound.client.StationUi.*;

/**
 * The Forge Anvil, Reforge tab (iron smithy): the item on the anvil, its four materials chained in a row below, the
 * reforged result over the quench trough and the Reforge button. On
 * the right: Preview (After) with each stat old ▸ new and the Tier Progression track.
 */
public class ForgeAnvilScreen extends AbstractContainerScreen<ForgeAnvilMenu> {
    private static final Theme T = StationUi.REFORGE;
    static final ItemStack[] TAB_ICONS = {new ItemStack(Items.ANVIL), new ItemStack(Items.ENDER_EYE)};
    static final Component[] TAB_LABELS = {Component.translatable("screen.forgebound.tab.reforge.short"), Component.translatable("screen.forgebound.tab.reroll.short")};

    public ForgeAnvilScreen(ForgeAnvilMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = StationUi.W;
        imageHeight = StationUi.H;
        inventoryLabelX = ForgeAnvilMenu.INV_X;
        inventoryLabelY = ForgeAnvilMenu.INV_Y - 10;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            if (tabAt(mx, my, leftPos, topPos, TAB_ICONS.length) == 1) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ForgeAnvilMenu.BUTTON_REROLL_TAB);
                return true;
            }
            if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H) && menu.blocked() == null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.SMITHING_TABLE_USE, 1.0F));
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int tab = tabAt(mx, my, leftPos, topPos, TAB_ICONS.length);
        if (tab >= 0) {
            g.renderTooltip(font, Component.translatable(tab == 0 ? "screen.forgebound.tab.reforge" : "screen.forgebound.tab.reroll"), mx, my);
        } else if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)) {
            Component why = menu.blocked();
            if (why != null) g.renderTooltip(font, why.copy().withColor(0xFF6B6B), mx, my);
            else g.renderTooltip(font, Component.translatable("screen.forgebound.anvil.reforge_to", menu.cost().to().label()), mx, my);
        } else if (over(mx, my, leftPos + ForgeAnvilMenu.RESULT_X, topPos + ForgeAnvilMenu.GEAR_Y, 16, 16) && menu.cost() != null) {
            g.renderTooltip(font, preview(), mx, my);
        } else {
            renderTooltip(g, mx, my);
        }
    }

    /** The item as it will be after reforging (empty when there is nothing to reforge). */
    private ItemStack preview() {
        ForgeAnvilMenu.Cost c = menu.cost();
        if (c == null) return ItemStack.EMPTY;
        ItemStack s = menu.gear().copy();
        Tiers.set(s, c.to());
        return s;
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, T.inv, false);
        ItemStack gear = menu.gear();
        ForgeAnvilMenu.Cost cost = menu.cost();
        Tier cur = gear.isEmpty() ? null : Tiers.get(gear);
        Tier next = cost == null ? cur : cost.to();
        if (cur == null) {
            smallCentered(g, Component.translatable("screen.forgebound.anvil.place_short"), MID, 119, T.faint);
        } else if (cost == null) {
            smallCentered(g, Component.literal("Tier " + cur.roman() + " · ").append(Component.translatable("screen.forgebound.anvil.max_short")), MID, 119, T.accent);
        } else {
            smallCentered(g, Component.literal("Tier " + cur.roman() + " ▸ " + next.roman() + " · ").append(next.displayName()), MID, 119, T.ink);
        }
        if (cost != null) {
            for (int s = ForgeAnvilMenu.SHARD; s <= ForgeAnvilMenu.CORE; s++) {
                int need = cost.need(s);
                if (need <= 0) continue;
                Slot slot = menu.slots.get(s);
                StationUi.count(g, T, count(s, cost), need, slot.x + 8, slot.y + 19, menu.hasMaterial(cost, s));
            }
        }
        // right: preview and progression
        heading(g, font, T, Component.translatable("screen.forgebound.anvil.preview"));
        if (cur != null) {
            ForgeboundConfig cfg = ForgeboundConfig.get();
            int y = 47;
            double dmg = sum(gear, true), armor = sum(gear, false);
            if (dmg > 0) y = stat(g, y, "ATK", 1 + dmg * (1 + cfg.power(cur.level())), 1 + dmg * (1 + cfg.power(next.level())), "%.1f");
            if (armor > 0) y = stat(g, y, "DEF", armor * (1 + cfg.power(cur.level())), armor * (1 + cfg.power(next.level())), "%.1f");
            int dur = Tiers.maxDurability(gear, cur), durNext = Tiers.maxDurability(gear, next);
            if (dur > 0) y = stat(g, y, "DUR", dur, durNext, "%.0f");
            stat(g, y, "PWR", cfg.power(cur.level()) * 100, cfg.power(next.level()) * 100, "+%.0f%%");
        } else {
            wrapped(g, font, Component.translatable("screen.forgebound.anvil.hint"), LIST_X, 47, LIST_W, 5, T.faint);
        }
        heading(g, font, T, Component.translatable("screen.forgebound.anvil.progression"), 92);
        for (int i = 0; i < Tier.MAX; i++) {
            Tier t = Tier.of(i + 1);
            int x = LIST_X - 1 + i * 13, y = 107, w = 12;
            boolean isCur = cur == t, isNext = cost != null && next == t;
            boolean beyond = cur != null && menu.cap() > 0 && t.level() > menu.cap();
            int c = 0xFF000000 | t.color();
            g.fill(x, y, x + w, y + 12, isCur ? darker(c, 0.55) : beyond ? 0xFF1C1D22 : 0xFF32343A);
            frame(g, x, y, w, 12, isNext ? GOLD_LIGHT : isCur ? c : 0xFF5A5E68);
            String r = t.roman();
            g.pose().pushPose();
            g.pose().translate(x + w / 2F - font.width(r) * 0.65F / 2, y + 3.5F, 0);
            g.pose().scale(0.65F, 0.65F, 1);
            g.drawString(font, r, 0, 0, beyond ? 0x55585F : isCur ? 0xFFFFFF : t.color(), false);
            g.pose().popPose();
        }
        if (cur != null) {
            Component why = menu.blocked();
            Component note = why != null ? why : menu.multiplier() > 1 ? Component.translatable("screen.forgebound.anvil.non_smith_cost", menu.multiplier())
                    : Component.translatable("screen.forgebound.anvil.ready");
            wrapped(g, font, note, LIST_X, 124, LIST_W, 4, why != null ? T.bad : menu.multiplier() > 1 ? T.accent : T.ok);
        }
    }

    private int count(int slot, ForgeAnvilMenu.Cost cost) {
        ItemStack s = menu.slots.get(slot).getItem();
        if (slot == ForgeAnvilMenu.METAL && !s.is(cost.metal())) return 0;
        return s.getCount();
    }

    private int stat(GuiGraphics g, int y, String name, double from, double to, String fmt) {
        String a = String.format(Locale.ROOT, fmt, from), b = String.format(Locale.ROOT, fmt, to);
        small(g, font, Component.literal(name), LIST_X, y, T.faint);
        small(g, font, Component.literal(a), LIST_X + 22, y, T.ink);
        if (Math.abs(to - from) > 1e-6) small(g, font, Component.literal("▸ " + b), LIST_X + 24 + (int) (font.width(a) * 0.75F), y, T.ok);
        return y + 10;
    }

    /** The item's own flat attack damage (true) or armor (false). */
    static double sum(ItemStack stack, boolean damage) {
        double total = 0;
        ItemAttributeModifiers own = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
        if (own.modifiers().isEmpty()) own = stack.getItem().getDefaultAttributeModifiers(stack); // armor keeps its values here
        for (ItemAttributeModifiers.Entry e : own.modifiers()) {
            if (e.modifier().operation() != AttributeModifier.Operation.ADD_VALUE) continue;
            if (damage ? e.attribute().equals(Attributes.ATTACK_DAMAGE) : e.attribute().equals(Attributes.ARMOR)) total += e.modifier().amount();
        }
        return total;
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean ready = menu.blocked() == null;
        background(g, font, T, x, y, title, 0, mx, my, TAB_ICONS, TAB_LABELS);
        if (ready) flow(g, T, x + 131, y + 52, 48, 13);
        ForgeAnvilMenu.Cost cost = menu.cost();
        hint(g, ForgeAnvilMenu.GEAR, new ItemStack(Items.IRON_SWORD));
        hint(g, ForgeAnvilMenu.SHARD, shard());
        hint(g, ForgeAnvilMenu.METAL, new ItemStack(cost != null && cost.metal() != Items.AIR ? cost.metal() : ModContent.VERDANTITE_INGOT.get()));
        hint(g, ForgeAnvilMenu.DUST, dust());
        hint(g, ForgeAnvilMenu.CORE, new ItemStack(ModContent.ASCENSION_CORE.get()));
        result(g, T, x + ForgeAnvilMenu.RESULT_X, y + ForgeAnvilMenu.GEAR_Y, preview(), ready);
        press(g, font, T, x + BTN_X, y + BTN_Y, Component.translatable("screen.forgebound.anvil.reforge"), ready, over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }

    private void hint(GuiGraphics g, int index, ItemStack stack) {
        Slot s = menu.slots.get(index);
        if (!s.hasItem()) StationUi.ghost(g, T, leftPos + s.x, topPos + s.y, stack);
    }
}
