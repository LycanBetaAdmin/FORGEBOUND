package com.forgebound.client;

import com.forgebound.enhance.EngraveMenu;
import com.forgebound.enhance.Enhancement;
import com.forgebound.enhance.Enhancements;
import com.forgebound.enhance.TransferMenu;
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
import static com.forgebound.client.RuneUi.*;

/**
 * The Rune Engraving Table, Transfer tab: the source in the rune circle with Arcane Shards (left) and Crystal Dust (right),
 * the target after the arrow and the Transfer button. On the right: what will move and the target's free slots.
 */
public class TransferScreen extends AbstractContainerScreen<TransferMenu> {
    public TransferScreen(TransferMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = RuneUi.W;
        imageHeight = RuneUi.H;
        inventoryLabelX = EngraveMenu.INV_X;
        inventoryLabelY = EngraveMenu.INV_Y - 10;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            int tab = tabAt(mx, my, leftPos, topPos, TAB_ICONS.length);
            if (tab == 0 || tab == 2) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, tab == 0 ? TransferMenu.BUTTON_ENGRAVE_TAB : TransferMenu.BUTTON_ENHANCE_TAB);
                return true;
            }
            if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H) && menu.blocked() == null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, TransferMenu.BUTTON_TRANSFER);
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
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
            g.renderTooltip(font, TAB_TIPS[tab], mx, my);
        } else if (over(mx, my, leftPos + BTN_X, topPos + BTN_Y, BTN_W, BTN_H)) {
            Component why = menu.blocked();
            g.renderTooltip(font, why == null ? Component.translatable("screen.forgebound.transfer.go", menu.moving().size()).withColor(0xFFD15C)
                    : why.copy().withColor(0xFF6B6B), mx, my);
        } else {
            renderTooltip(g, mx, my);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LAVENDER, false);
        smallCentered(g, Component.translatable("screen.forgebound.transfer.from"), GEAR_X + 8, 112, INK);
        smallCentered(g, Component.translatable("screen.forgebound.transfer.to"), RESULT_X + 8, 112, INK);
        for (int s = TransferMenu.SHARD; s <= TransferMenu.DUST; s++) {
            Slot slot = menu.slots.get(s);
            int need = s == TransferMenu.SHARD ? menu.needShards() : menu.needDust();
            if (need > 0) tinyCentered(g, Component.literal(slot.getItem().getCount() + "/" + need), slot.x + (s == TransferMenu.SHARD ? 4 : 12), slot.y + 20, menu.has(s) ? OK : BAD);
        }
        heading(g, font, Component.translatable("screen.forgebound.transfer.moving"));
        if (menu.source().isEmpty() || menu.target().isEmpty()) {
            wrapped(g, font, Component.translatable("screen.forgebound.transfer.hint"), LIST_X, 47, LIST_W, 8, FAINT);
            return;
        }
        List<Enhancement> move = menu.moving();
        int y = 47;
        for (Enhancement e : move.subList(0, Math.min(6, move.size()))) {
            fitted(g, font, Component.literal("◇ ").append(plain(e.line(Enhancements.level(menu.source(), e)))), LIST_X, y, LIST_W, VIOLET_INK);
            y += 11;
        }
        int free = Enhancements.free(menu.target());
        small(g, font, Component.translatable("screen.forgebound.transfer.free", free), LIST_X, 118, free >= move.size() ? INK : BAD);
        Component why = menu.blocked();
        if (why != null) wrapped(g, font, why, LIST_X, 129, LIST_W, 4, BAD);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean ready = menu.blocked() == null;
        background(g, font, x, y, title, 1, mx, my, ready);
        hint(g, TransferMenu.SOURCE, new ItemStack(Items.IRON_SWORD));
        hint(g, TransferMenu.TARGET, new ItemStack(Items.DIAMOND_SWORD));
        hint(g, TransferMenu.SHARD, shard());
        hint(g, TransferMenu.DUST, dust());
        runeSocket(g, x + GEAR_X, y + TOP_Y);
        runeSocket(g, x + GEAR_X, y + BOTTOM_Y);
        press(g, font, x + BTN_X, y + BTN_Y, Component.translatable("screen.forgebound.transfer.button"), ready, over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }

    private void hint(GuiGraphics g, int index, ItemStack stack) {
        Slot s = menu.slots.get(index);
        if (!s.hasItem()) RuneUi.ghost(g, leftPos + s.x, topPos + s.y, stack);
    }
}
