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
import static com.forgebound.client.StationUi.*;

/**
 * The Rune Engraving Table, Transfer tab (twin ender gates): the source in one gate and the target in the other, the beam
 * between them fed by Arcane Shards and Crystal Dust, and the Transfer button. On the right: what will move and the target's free slots.
 */
public class TransferScreen extends AbstractContainerScreen<TransferMenu> {
    private static final Theme T = StationUi.TRANSFER;
    public TransferScreen(TransferMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = StationUi.W;
        imageHeight = StationUi.H;
        inventoryLabelX = EngraveMenu.INV_X;
        inventoryLabelY = EngraveMenu.INV_Y - 10;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && minecraft != null && minecraft.gameMode != null) {
            int tab = tabAt(mx, my, leftPos, topPos, EngraveScreen.TAB_ICONS.length);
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
        int tab = tabAt(mx, my, leftPos, topPos, EngraveScreen.TAB_ICONS.length);
        if (tab >= 0) {
            g.renderTooltip(font, EngraveScreen.TAB_TIPS[tab], mx, my);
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
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, T.inv, false);
        smallCentered(g, Component.translatable("screen.forgebound.transfer.from"), TransferMenu.SOURCE_X + 8, 99, T.ink);
        smallCentered(g, Component.translatable("screen.forgebound.transfer.to"), TransferMenu.TARGET_X + 8, 99, T.ink);
        for (int s = TransferMenu.SHARD; s <= TransferMenu.DUST; s++) {
            Slot slot = menu.slots.get(s);
            int need = s == TransferMenu.SHARD ? menu.needShards() : menu.needDust();
            if (need > 0) count(g, T, slot.getItem().getCount(), need, slot.x + 8, slot.y + 21, menu.has(s));
        }
        heading(g, font, T, Component.translatable("screen.forgebound.transfer.moving"));
        if (menu.source().isEmpty() || menu.target().isEmpty()) {
            wrapped(g, font, Component.translatable("screen.forgebound.transfer.hint"), LIST_X, 47, LIST_W, 8, T.faint);
            return;
        }
        List<Enhancement> move = menu.moving();
        int y = 47;
        for (Enhancement e : move.subList(0, Math.min(6, move.size()))) {
            fitted(g, font, Component.literal("◇ ").append(plain(e.line(Enhancements.level(menu.source(), e)))), LIST_X, y, LIST_W, T.head);
            y += 11;
        }
        int free = Enhancements.free(menu.target());
        small(g, font, Component.translatable("screen.forgebound.transfer.free", free), LIST_X, 118, free >= move.size() ? T.ink : T.bad);
        Component why = menu.blocked();
        if (why != null) wrapped(g, font, why, LIST_X, 129, LIST_W, 4, T.bad);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = leftPos, y = topPos;
        boolean ready = menu.blocked() == null;
        background(g, font, T, x, y, title, 1, mx, my, EngraveScreen.TAB_ICONS, EngraveScreen.TAB_LABELS);
        if (ready) flow(g, T, x + 140, y + 60, 32, 13);
        hint(g, TransferMenu.SOURCE, new ItemStack(Items.IRON_SWORD));
        hint(g, TransferMenu.TARGET, new ItemStack(Items.DIAMOND_SWORD));
        hint(g, TransferMenu.SHARD, shard());
        hint(g, TransferMenu.DUST, dust());
        press(g, font, T, x + BTN_X, y + BTN_Y, Component.translatable("screen.forgebound.transfer.button"), ready, over(mx, my, x + BTN_X, y + BTN_Y, BTN_W, BTN_H));
    }

    private void hint(GuiGraphics g, int index, ItemStack stack) {
        Slot s = menu.slots.get(index);
        if (!s.hasItem()) StationUi.ghost(g, T, leftPos + s.x, topPos + s.y, stack);
    }
}
