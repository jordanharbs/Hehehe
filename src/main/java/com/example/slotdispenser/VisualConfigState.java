package com.example.slotdispenser;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class VisualConfigState {
    private static volatile boolean enabled = true;
    private static volatile Item winningItem = Items.MACE;
    private static volatile String customDisplayName = "";

    private static final Map<ResourceKey<Level>, Set<BlockPos>> SELECTED_DISPENSERS =
            new ConcurrentHashMap<>();

    private static final Set<Integer> OVERRIDDEN_ENTITY_IDS =
            ConcurrentHashMap.newKeySet();

    // Track the exact real ItemStack type that came out of a selected dispenser
    private static volatile Item lastRealDispensedItem = null;
    private static volatile int visualWinsCount = 0;

    private static volatile BlockPos lastInteractedDispenser = null;
    private static volatile ResourceKey<Level> lastInteractedDimension = null;

    private VisualConfigState() {}

    public static boolean isEnabled() {
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean toggleEnabled() {
        enabled = !enabled;
        return enabled;
    }

    public static Item getWinningItem() {
        return winningItem;
    }

    public static String getCustomDisplayName() {
        return customDisplayName;
    }

    public static void setCustomDisplayName(String name) {
        customDisplayName = (name == null) ? "" : name.trim();
    }

    public static ItemStack getWinningItemStack() {
        return getWinningItemStack(1);
    }

    /**
     * Builds a fresh ItemStack of the chosen winning item (e.g., Mace),
     * automatically carrying its icon, model, durability/enchantability/rarity/stats,
     * and default name (or custom override name if provided).
     */
    public static ItemStack getWinningItemStack(int count) {
        int clampedCount = Math.min(winningItem.getDefaultMaxStackSize(), Math.max(1, count));
        ItemStack stack = new ItemStack(winningItem, clampedCount);
        if (!customDisplayName.isEmpty()) {
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(customDisplayName));
        }
        return stack;
    }

    public static void setWinningItem(Item item) {
        if (item != null && item != Items.AIR) {
            winningItem = item;
        }
    }

    public static boolean setWinningItemFromId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return false;
        }
        String normalized = rawId.trim().toLowerCase();
        if (!normalized.contains(":")) {
            normalized = "minecraft:" + normalized;
        }
        Identifier id = Identifier.tryParse(normalized);
        if (id == null) {
            return false;
        }
        Optional<Item> found = BuiltInRegistries.ITEM.getOptional(id);
        if (found.isPresent() && found.get() != Items.AIR) {
            winningItem = found.get();
            return true;
        }
        return false;
    }

    public static boolean toggleDispenser(ResourceKey<Level> dimension, BlockPos pos) {
        BlockPos immutable = pos.immutable();
        Set<BlockPos> set = SELECTED_DISPENSERS.computeIfAbsent(dimension, d -> ConcurrentHashMap.newKeySet());
        if (set.contains(immutable)) {
            set.remove(immutable);
            return false;
        } else {
            set.add(immutable);
            return true;
        }
    }

    public static boolean isDispenserSelected(ResourceKey<Level> dimension, BlockPos pos) {
        Set<BlockPos> set = SELECTED_DISPENSERS.get(dimension);
        return set != null && set.contains(pos.immutable());
    }

    public static int getSelectedCount(ResourceKey<Level> dimension) {
        Set<BlockPos> set = SELECTED_DISPENSERS.get(dimension);
        return set == null ? 0 : set.size();
    }

    public static void clearSelected(ResourceKey<Level> dimension) {
        Set<BlockPos> set = SELECTED_DISPENSERS.get(dimension);
        if (set != null) {
            set.clear();
        }
    }

    public static void recordOpenedDispenser(ResourceKey<Level> dimension, BlockPos pos) {
        lastInteractedDimension = dimension;
        lastInteractedDispenser = pos.immutable();
    }

    public static boolean isLastOpenedDispenserSelected() {
        if (!enabled || lastInteractedDimension == null || lastInteractedDispenser == null) {
            return false;
        }
        return isDispenserSelected(lastInteractedDimension, lastInteractedDispenser);
    }

    public static int getVisualWinsCount() {
        return enabled ? visualWinsCount : 0;
    }

    public static void resetVisualState() {
        visualWinsCount = 0;
        lastRealDispensedItem = null;
        OVERRIDDEN_ENTITY_IDS.clear();
    }

    public static void checkAndTrackDispensedEntity(Level level, ItemEntity itemEntity) {
        if (!enabled || level == null || !level.isClientSide()) {
            return;
        }
        Set<BlockPos> selected = SELECTED_DISPENSERS.get(level.dimension());
        if (selected == null || selected.isEmpty()) {
            return;
        }

        Vec3 entityPos = itemEntity.position();
        for (BlockPos dispenserPos : selected) {
            BlockState state = level.getBlockState(dispenserPos);
            if (!(state.getBlock() instanceof DispenserBlock)) {
                continue;
            }
            Direction facing = state.getValue(DispenserBlock.FACING);
            Vec3 nozzleCenter = Vec3.atCenterOf(dispenserPos).relative(facing, 0.7);
            if (entityPos.distanceToSqr(nozzleCenter) <= 0.65 * 0.65) {
                OVERRIDDEN_ENTITY_IDS.add(itemEntity.getId());
                ItemStack realStack = itemEntity.getItem();
                if (!realStack.isEmpty() && realStack.getItem() != winningItem) {
                    lastRealDispensedItem = realStack.getItem();
                }
                visualWinsCount += Math.max(1, realStack.getCount());
                // Replace the dropped entity's stack with the chosen item (e.g., Mace) so icon, model, and name match
                itemEntity.setItem(getWinningItemStack(realStack.getCount()));
                return;
            }
        }
    }

    public static boolean isOverriddenEntity(int entityId) {
        return enabled && OVERRIDDEN_ENTITY_IDS.contains(entityId);
    }

    public static void untrackEntity(int entityId) {
        OVERRIDDEN_ENTITY_IDS.remove(entityId);
    }

    public static void clearTrackedEntities() {
        OVERRIDDEN_ENTITY_IDS.clear();
    }

    /**
     * Visually transforms the dispensed item (or first empty slot if not picked up) in the player's inventory/hotbar
     * into the chosen winning item (e.g. Mace) with its proper icon, tooltip stats, and name.
     */
    public static ItemStack getVisualInventoryOverride(Inventory inv, int invSlotIndex, ItemStack originalStack) {
        if (!enabled || visualWinsCount <= 0 || inv == null || invSlotIndex < 0 || invSlotIndex >= 36) {
            return null;
        }

        // Priority 1: If the real item from the dispenser is in your inventory, disguise that slot as the chosen item (e.g. Mace)
        if (lastRealDispensedItem != null && !originalStack.isEmpty() && originalStack.is(lastRealDispensedItem)) {
            int firstMatchingSlot = -1;
            for (int i = 0; i < 36; i++) {
                if (inv.getItem(i).is(lastRealDispensedItem)) {
                    firstMatchingSlot = i;
                    break;
                }
            }
            if (invSlotIndex == firstMatchingSlot) {
                return getWinningItemStack(Math.min(originalStack.getCount(), visualWinsCount));
            }
        }

        // Priority 2: If the real item was already the chosen item or isn't in your inventory yet, show it in the first empty slot
        if (lastRealDispensedItem == null || !hasItemInMainInventory(inv, lastRealDispensedItem)) {
            int firstEmptySlot = -1;
            for (int i = 0; i < 36; i++) {
                if (inv.getItem(i).isEmpty()) {
                    firstEmptySlot = i;
                    break;
                }
            }
            if (invSlotIndex == firstEmptySlot && originalStack.isEmpty()) {
                return getWinningItemStack(visualWinsCount);
            }
        }

        return null;
    }

    private static boolean hasItemInMainInventory(Inventory inv, Item item) {
        for (int i = 0; i < 36; i++) {
            if (inv.getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }
}
