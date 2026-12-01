package com.forgebound.client;

import com.forgebound.Forgebound;
import com.forgebound.disassembly.CoreMaterials;
import com.forgebound.disassembly.CrucibleMenu;
import com.forgebound.disassembly.RuinforgedCrucibleBlockEntity;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;
import java.util.Locale;

import static com.forgebound.client.ForgeUi.*;
import static com.forgebound.client.RuneUi.BAD;
import static com.forgebound.client.RuneUi.FAINT;
import static com.forgebound.client.RuneUi.GOLD_INK;
import static com.forgebound.client.RuneUi.INK;
import static com.forgebound.client.RuneUi.VIOLET_INK;

/**
 * The Ruinforged Crucible (FORGEBOUND's Disassembly Forge) on a parchment page (textures/gui/rune_crucible.png): gear in
 * the rune circle, coal below it, a violet flame beside it, an arrow that fills as it melts and a stone plate with the 3x2
 * recovery grid. Before melting, the empty grid slots show what will come back (faded, with the expected amount).
 */
public class CrucibleScreen extends AbstractContainerScreen<CrucibleMenu> {
    private static final ResourceLocation TEX = Forgebound.id("textures/gui/rune_crucible.png");
    private static final int W = 212, H = 228, TEX_H = 246, FLAME_X = 28, FLAME_Y = 59, ARROW_X = 97, ARROW_Y = 60, ARROW_W = 25, INFO_Y = 106;

    public CrucibleScreen(CrucibleMenu menu, Inventory inv, Component name) {
        super(menu, inv, name);
        imageWidth = W;
        imageHeight = H;
        inventoryLabelX = CrucibleMenu.INV_X;
        inventoryLabelY = CrucibleMenu.INV_Y - 10;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        int tw = Math.min(font.width(title), 128);
        fitted(g, font, title, (W - tw) / 2, 8, 128, INK);
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LAVENDER, false);
        Component line1, line2 = null;
        int color1 = INK, color2 = FAINT;
        ItemStack in = menu.input();
        switch (menu.status()) {
            case RuinforgedCrucibleBlockEntity.S_UNRECOVERABLE -> {
                line1 = Component.translatable("screen.forgebound.crucible.unrecoverable");
                line2 = Component.translatable("screen.forgebound.crucible.unrecoverable2");
                color1 = BAD;
            }
            case RuinforgedCrucibleBlockEntity.S_OUTPUT_BLOCKED -> {
                line1 = Component.translatable("screen.forgebound.crucible.output_blocked");
                color1 = GOLD_INK;
            }
            case RuinforgedCrucibleBlockEntity.S_OK -> {
                int pct = (int) Math.round(CoreMaterials.condition(in) * 100);
                line1 = Component.translatable("screen.forgebound.crucible.condition", pct, Math.round(pct * CoreMaterials.MAX_SHARE));
                color1 = VIOLET_INK;
                if (!menu.lit() && !menu.hasFuel()) {
                    line2 = Component.translatable("screen.forgebound.crucible.need_fuel");
                    color2 = BAD;
                } else {
                    line2 = Component.translatable("screen.forgebound.crucible.chance");
                }
            }
            default -> {
                line1 = Component.translatable("screen.forgebound.crucible.hint");
                line2 = Component.translatable("screen.forgebound.crucible.hint2");
            }
        }
        smallCentered(g, line1, W / 2, INFO_Y, color1);
        if (line2 != null) smallCentered(g, line2, W / 2, INFO_Y + 9, color2);
        smallCentered(g, Component.translatable("screen.forgebound.crucible.output"), CrucibleMenu.OUT_X + 26, 35, VIOLET_INK);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos, y = topPos;
        g.blit(TEX, x, y, 0, 0, W, H, W, TEX_H);
        g.blit(TEX, x + 50, y + 35, 30, H, 16, 16, W, TEX_H); // carved runes in the unused sockets
        g.blit(TEX, x + 73, y + 58, 30, H, 16, 16, W, TEX_H);
        // the flame burns down as the fuel runs out
        g.blit(TEX, x + FLAME_X, y + FLAME_Y, 50, H, 14, 14, W, TEX_H);
        if (menu.lit()) {
            int fh = Math.max(1, Math.round(14 * menu.burnFraction()));
            g.blit(TEX, x + FLAME_X, y + FLAME_Y + 14 - fh, 66, H + 14 - fh, 14, fh, W, TEX_H);
        }
        int done = Math.round(ARROW_W * menu.progressFraction());
        if (done > 0) g.blit(TEX, x + ARROW_X, y + ARROW_Y, 0, H, done, 13, W, TEX_H);
        hint(g, menu.slots.get(RuinforgedCrucibleBlockEntity.INPUT), new ItemStack(Items.IRON_SWORD), null);
        hint(g, menu.slots.get(RuinforgedCrucibleBlockEntity.FUEL), new ItemStack(Items.COAL), null);
        // recovery preview in the empty output slots
        List<CrucibleMenu.Preview> preview = menu.preview();
        int p = 0;
        for (int i = 0; i < RuinforgedCrucibleBlockEntity.OUTPUTS && p < preview.size(); i++) {
            Slot s = menu.slots.get(RuinforgedCrucibleBlockEntity.OUT_FIRST + i);
            if (s.hasItem()) continue;
            CrucibleMenu.Preview pv = preview.get(p++);
            hint(g, s, new ItemStack(pv.item()), String.format(Locale.ROOT, "~%.1f", pv.expected()));
        }
    }

    private void hint(GuiGraphics g, Slot s, ItemStack stack, String amount) {
        if (s.hasItem()) return;
        RuneUi.ghost(g, leftPos + s.x, topPos + s.y, stack);
        if (amount == null) return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 210);
        g.pose().scale(0.5F, 0.5F, 1);
        g.drawString(font, amount, (int) ((leftPos + s.x + 16) / 0.5F) - font.width(amount), (int) ((topPos + s.y + 11) / 0.5F), 0xFFFFFF, true);
        g.pose().popPose();
    }
}
