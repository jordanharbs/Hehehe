package com.example.slotdispenser.mixin;

import com.example.slotdispenser.VisualConfigState;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Shadow
    protected Slot hoveredSlot;

    @Shadow
    protected abstract List<Component> getTooltipFromContainerItem(ItemStack stack);

    @ModifyVariable(
            method = "extractSlot",
            at = @At("STORE"),
            ordinal = 0
    )
    private ItemStack slotdispenser$overrideInventorySlotRender(ItemStack originalStack, GuiGraphicsExtractor graphics, Slot slot) {
        if (slot != null && slot.container instanceof Inventory inv) {
            ItemStack visual = VisualConfigState.getVisualInventoryOverride(inv, slot.getContainerSlot(), originalStack);
            if (visual != null) {
                return visual;
            }
        }
        return originalStack;
    }

    @Inject(method = "extractTooltip", at = @At("HEAD"), cancellable = true)
    private void slotdispenser$overrideInventorySlotTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (this.hoveredSlot != null && this.hoveredSlot.container instanceof Inventory inv) {
            ItemStack original = this.hoveredSlot.getItem();
            ItemStack visual = VisualConfigState.getVisualInventoryOverride(inv, this.hoveredSlot.getContainerSlot(), original);
            if (visual != null) {
                AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
                graphics.setTooltipForNextFrame(
                        self.getFont(),
                        this.getTooltipFromContainerItem(visual),
                        visual.getTooltipImage(),
                        mouseX,
                        mouseY
                );
                ci.cancel();
            }
        }
    }
}
