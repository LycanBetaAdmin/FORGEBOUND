package com.forgebound.content;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;

/** Switching between the tabs of a station (each tab is its own menu). */
public final class MenuTabs {
    private MenuTabs() {
    }

    /**
     * Opens another tab. The current menu is closed on the server only (its items go back to the player), without the
     * close packet openMenu would send: the client then swaps one screen for the next instead of dropping back into the
     * game for a moment, which would grab the mouse and move the cursor to the middle of the window.
     */
    public static void open(ServerPlayer player, MenuProvider provider) {
        if (player.containerMenu != player.inventoryMenu) player.doCloseContainer();
        player.openMenu(provider);
    }
}
