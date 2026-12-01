package com.forgebound.enhance;

import com.forgebound.Forgebound;
import com.forgebound.ForgeboundConfig;
import com.forgebound.tier.GearType;
import com.forgebound.tier.Tier;
import com.forgebound.tier.Tiers;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Enhancements on an item ({@code forgebound:enhancements}, a list of ids; "id:level" once raised above level 1). How many
 * fit depends on the tier ({@code enhancement_slots}); each is an attribute modifier while the item is used in its slot.
 */
public final class Enhancements {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Forgebound.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> ENHANCEMENTS = COMPONENTS.registerComponentType("enhancements",
            b -> b.persistent(Codec.STRING.listOf()).networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(16))));

    private Enhancements() {
    }

    public static void register(IEventBus modBus) {
        COMPONENTS.register(modBus);
    }

    public static Enhancement.Kind kind(ItemStack stack) {
        return Enhancement.Kind.of(GearType.of(stack));
    }

    public static int slots(Tier tier) {
        int[] s = ForgeboundConfig.get().enhancementSlots;
        int i = tier.level() - 1;
        return s != null && i < s.length ? s[i] : 1;
    }

    /** The item's enhancements and their levels, in the order they were engraved. */
    public static Map<Enhancement, Integer> levels(ItemStack stack) {
        List<String> ids = stack.get(ENHANCEMENTS.get());
        if (ids == null || ids.isEmpty()) return Map.of();
        Map<Enhancement, Integer> out = new LinkedHashMap<>();
        for (String id : ids) {
            int k = id.indexOf(':'), level = 1;
            if (k >= 0) {
                try {
                    level = Math.max(1, Integer.parseInt(id.substring(k + 1)));
                } catch (NumberFormatException ignored) {
                    // a damaged entry counts as level 1
                }
            }
            Enhancement e = Enhancement.byId(k < 0 ? id : id.substring(0, k));
            if (e != null) out.put(e, level);
        }
        return out;
    }

    public static List<Enhancement> get(ItemStack stack) {
        return new ArrayList<>(levels(stack).keySet());
    }

    /** 0 = not on the item. */
    public static int level(ItemStack stack, Enhancement e) {
        return levels(stack).getOrDefault(e, 0);
    }

    public static void set(ItemStack stack, Map<Enhancement, Integer> levels) {
        if (levels.isEmpty()) {
            stack.remove(ENHANCEMENTS.get());
            return;
        }
        List<String> ids = new ArrayList<>(levels.size());
        levels.forEach((e, level) -> ids.add(level > 1 ? e.id() + ":" + level : e.id()));
        stack.set(ENHANCEMENTS.get(), List.copyOf(ids));
    }

    public static int maxLevel() {
        return ForgeboundConfig.get().enhanceMaxLevel;
    }

    public static int free(ItemStack stack) {
        return Math.max(0, slots(Tiers.get(stack)) - get(stack).size());
    }

    // ---- costs (config)

    public static int applyShards(Tier tier) {
        return ForgeboundConfig.get().enhanceShardsPerTier * tier.level();
    }

    public static int applyLevels(Tier tier) {
        return ForgeboundConfig.get().enhanceLevelsBase + tier.level();
    }

    public static int removeShards(Tier tier) {
        return Math.max(1, applyShards(tier) / 2);
    }

    /** Raising an enhancement to level {@code next} (2..). Never more than one stack. */
    public static int upgradeShards(Tier tier, int next) {
        return Math.min(64, applyShards(tier) * (next - 1));
    }

    public static int upgradeDust(int next) {
        return Math.min(64, ForgeboundConfig.get().enhanceDustPerLevel * (next - 1));
    }

    public static int upgradeLevels(Tier tier, int next) {
        return applyLevels(tier) + next;
    }

    // ---- the bonuses

    private static EquipmentSlotGroup group(ItemStack stack) {
        if (stack.getItem() instanceof ArmorItem armor) return EquipmentSlotGroup.bySlot(armor.getEquipmentSlot());
        GearType type = GearType.of(stack);
        if (type == GearType.ARMOR) return EquipmentSlotGroup.CHEST; // elytra
        if (type == GearType.SHIELD) return EquipmentSlotGroup.HAND;
        return EquipmentSlotGroup.MAINHAND;
    }

    @SubscribeEvent
    public static void onAttributes(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.has(ENHANCEMENTS.get())) return;
        EquipmentSlotGroup slot = group(stack);
        levels(stack).forEach((e, level) -> e.holder().ifPresent(h -> event.addModifier(h,
                new AttributeModifier(Forgebound.id("enh_" + e.id()), e.amount(level), e.operation), slot)));
    }
}
