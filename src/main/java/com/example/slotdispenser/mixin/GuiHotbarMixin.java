package com.example.slotdispenser.mixin;

import com.example.slotdispenser.VisualConfigState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Gui.class)
public abstract class GuiHotbarMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    @ModifyVariable(
            method = "extractSlot",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0
    )
    private ItemStack slotdispenser$overrideHotbarSlotIcon(ItemStack stack, GuiGraphicsExtractor graphics, int x, int y, net.minecraft.client.DeltaTracker deltaTracker, Player player, ItemStack sameStack, int seed) {
        if (player != null && player.getInventory() != null) {
            for (int slot = 0; slot < 9; slot++) {
                if (player.getInventory().getItem(slot) == stack) {
                    ItemStack visual = VisualConfigState.getVisualInventoryOverride(player.getInventory(), slot, stack);
                    if (visual != null) {
                        return visual;
                    }
                    break;
                }
            }
        }
        return stack;
    }
}
