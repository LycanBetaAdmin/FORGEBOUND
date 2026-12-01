package com.forgebound.enhance;

import com.forgebound.content.ModContent;
import com.forgebound.tier.GearType;
import com.forgebound.tier.Tier;
import com.forgebound.tier.Tiers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The Rune Engraving Table's Enhance tab: raises an enhancement already engraved on the item by one level (never
 * fails). Costs Arcane Shards, Crystal Dust and XP levels, more for each level. Button i (0..) raises the i-th engraved
 * enhancement; 100 opens the Engrave tab, 101 the Transfer tab.
 */
public class EnhanceMenu extends AbstractContainerMenu {
    public static final int GEAR = 0, SHARD = 1, DUST = 2, SIZE = 3;
    /** Socket positions (StationUi.ENHANCE). */
    public static final int GEAR_X = 148, GEAR_Y = 86, SHARD_X = 104, DUST_X = 192, RESULT_Y = 40;
    public static final int BUTTON_ENGRAVE_TAB = 100, BUTTON_TRANSFER_TAB = 101;

    private final ContainerLevelAccess access;
    private final Container container = new SimpleContainer(SIZE) {
        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };

    public EnhanceMenu(int id, Inventory inv) {
        this(id, inv, ContainerLevelAccess.NULL);
    }

    public EnhanceMenu(int id, Inventory inv, ContainerLevelAccess access) {
        super(ModContent.ENHANCE_MENU.get(), id);
        this.access = access;
        addSlot(new Slot(container, GEAR, GEAR_X, GEAR_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GearType.isGear(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addSlot(new Slot(container, SHARD, SHARD_X, GEAR_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.ARCANE_SHARD.get());
            }
        });
        addSlot(new Slot(container, DUST, DUST_X, GEAR_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModContent.CRYSTAL_DUST.get());
            }
        });
        for (int r = 0; r < 3; r++) for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c + r * 9 + 9, EngraveMenu.INV_X + c * 18, EngraveMenu.INV_Y + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, EngraveMenu.INV_X + c * 18, EngraveMenu.INV_Y + 58));
    }

    public static MenuProvider provider(Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inv, p) -> new EnhanceMenu(id, inv, ContainerLevelAccess.create(level, pos)),
                Component.translatable("block.forgebound.rune_engraving_table"));
    }

    public ItemStack gear() {
        return container.getItem(GEAR);
    }

    public Tier tier() {
        return Tiers.get(gear());
    }

    /** The enhancements on the item in the slot, in the order they were engraved. */
    public List<Enhancement> engraved() {
        return Enhancements.get(gear());
    }

    public int count(int slot) {
        return container.getItem(slot).getCount();
    }

    /** Cost of the next level: the SHARD or DUST slot's item. */
    public int need(int slot, int next) {
        return slot == SHARD ? Enhancements.upgradeShards(tier(), next) : slot == DUST ? Enhancements.upgradeDust(next) : 0;
    }

    /** Why raising this enhancement does nothing (null = it works). */
    public Component blocked(Player p, Enhancement e) {
        if (gear().isEmpty()) return Component.translatable("screen.forgebound.engrave.place");
        int level = Enhancements.level(gear(), e);
        if (level <= 0) return Component.translatable("screen.forgebound.enhance.none");
        if (level >= Enhancements.maxLevel()) return Component.translatable("screen.forgebound.enhance.max");
        int next = level + 1;
        if (count(SHARD) < need(SHARD, next)) return Component.translatable("screen.forgebound.engrave.need_shards", need(SHARD, next));
        if (count(DUST) < need(DUST, next)) return Component.translatable("screen.forgebound.enhance.need_dust", need(DUST, next));
        int xp = Enhancements.upgradeLevels(tier(), next);
        if (!p.getAbilities().instabuild && p.experienceLevel < xp) return Component.translatable("screen.forgebound.engrave.need_levels", xp);
        return null;
    }

    @Override
    public boolean clickMenuButton(Player p, int id) {
        if (!(p instanceof ServerPlayer sp)) return false;
        if (id == BUTTON_ENGRAVE_TAB || id == BUTTON_TRANSFER_TAB) {
            access.execute((level, pos) -> com.forgebound.content.MenuTabs.open(sp, id == BUTTON_ENGRAVE_TAB ? EngraveMenu.provider(level, pos) : TransferMenu.provider(level, pos)));
            return true;
        }
        List<Enhancement> list = engraved();
        if (id < 0 || id >= list.size()) return false;
        Enhancement e = list.get(id);
        if (blocked(p, e) != null) return false;
        ItemStack gear = container.getItem(GEAR);
        Map<Enhancement, Integer> levels = new LinkedHashMap<>(Enhancements.levels(gear));
        int next = levels.get(e) + 1;
        container.removeItem(SHARD, need(SHARD, next));
        container.removeItem(DUST, need(DUST, next));
        if (!p.getAbilities().instabuild) p.giveExperienceLevels(-Enhancements.upgradeLevels(tier(), next));
        levels.put(e, next);
        Enhancements.set(gear, levels);
        container.setItem(GEAR, gear);
        access.execute((level, pos) -> {
            level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.9F + next * 0.1F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 0.8F + next * 0.1F);
        });
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player p, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem(), copy = stack.copy();
        if (index < SIZE) {
            if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int target = GearType.isGear(stack) ? GEAR : stack.is(ModContent.ARCANE_SHARD.get()) ? SHARD : stack.is(ModContent.CRYSTAL_DUST.get()) ? DUST : -1;
            if (target < 0 || !moveItemStackTo(stack, target, target + 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(p, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player p) {
        return stillValid(access, p, ModContent.RUNE_TABLE.get());
    }

    @Override
    public void removed(Player p) {
        super.removed(p);
        access.execute((level, pos) -> clearContainer(p, container));
    }
}
