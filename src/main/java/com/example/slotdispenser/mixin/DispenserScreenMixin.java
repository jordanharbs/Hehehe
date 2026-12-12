package com.example.slotdispenser.mixin;

import com.example.slotdispenser.VisualConfigState;
import net.minecraft.client.gui.screens.inventory.DispenserScreen;
import net.minecraft.world.inventory.DispenserMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DispenserScreen.class)
public abstract class DispenserScreenMixin {

    @Inject(method = "init", at = @At("TAIL"))
    private void slotdispenser$hideChosenItemInDispenserGui(CallbackInfo ci) {
        if (!VisualConfigState.isEnabled() || !VisualConfigState.isLastOpenedDispenserSelected()) {
            return;
        }
        int toRemove = VisualConfigState.getVisualWinsCount();
        if (toRemove <= 0) {
            return;
        }

        DispenserScreen self = (DispenserScreen) (Object) this;
        DispenserMenu menu = self.getMenu();

        for (int i = 8; i >= 0 && toRemove > 0; i--) {
            Slot slot = menu.getSlot(i);
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty() && stack.is(VisualConfigState.getWinningItem())) {
                int take = Math.min(stack.getCount(), toRemove);
                ItemStack copy = stack.copy();
                copy.shrink(take);
                slot.set(copy.isEmpty() ? ItemStack.EMPTY : copy);
                toRemove -= take;
            }
        }
    }
}
