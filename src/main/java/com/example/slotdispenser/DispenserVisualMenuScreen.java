package com.example.slotdispenser;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public class DispenserVisualMenuScreen extends Screen {
    private static final List<Item> PRESET_ITEMS = List.of(
            Items.MACE,
            Items.DIAMOND,
            Items.NETHERITE_INGOT,
            Items.ENCHANTED_GOLDEN_APPLE,
            Items.TOTEM_OF_UNDYING,
            Items.NETHER_STAR
    );

    private EditBox itemIdInput;
    private EditBox customNameInput;
    private Button toggleButton;
    private Button targetDispenserButton;
    private Component statusFeedback = Component.empty();

    public DispenserVisualMenuScreen() {
        super(Component.literal("Slot Dispenser - Visual Override Menu"));
    }

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int topY = this.height / 2 - 102;

        // 1. Toggle Visual Override ON/OFF
        this.toggleButton = Button.builder(getToggleLabel(), btn -> {
            VisualConfigState.toggleEnabled();
            btn.setMessage(getToggleLabel());
        }).bounds(centerX - 110, topY, 220, 20).build();
        this.addRenderableWidget(this.toggleButton);

        // 2. Select/Deselect Targeted Dispenser (crosshair)
        this.targetDispenserButton = Button.builder(getTargetDispenserLabel(), btn -> {
            toggleCrosshairDispenser();
            btn.setMessage(getTargetDispenserLabel());
        }).bounds(centerX - 110, topY + 24, 220, 20).build();
        this.addRenderableWidget(this.targetDispenserButton);

        // 3. Preset "Winning Item" buttons (Mace first, plus 5 popular items)
        for (int i = 0; i < PRESET_ITEMS.size(); i++) {
            Item preset = PRESET_ITEMS.get(i);
            int col = i % 3;
            int row = i / 3;
            int btnX = centerX - 110 + (col * 75);
            int btnY = topY + 58 + (row * 22);

            String shortLabel = preset.getName(new ItemStack(preset)).getString();
            if (shortLabel.length() > 10) {
                shortLabel = shortLabel.substring(0, 9) + "…";
            }

            this.addRenderableWidget(Button.builder(Component.literal(shortLabel), btn -> {
                VisualConfigState.setWinningItem(preset);
                if (this.itemIdInput != null) {
                    this.itemIdInput.setValue(BuiltInRegistries.ITEM.getKey(preset).toString());
                }
                this.statusFeedback = Component.literal("Set winning item: " + preset.getName(new ItemStack(preset)).getString());
            }).bounds(btnX, btnY, 70, 20).build());
        }

        // 4. Custom Item ID Input (e.g. minecraft:mace)
        this.itemIdInput = new EditBox(this.font, centerX - 110, topY + 108, 220, 20, Component.literal("Item ID"));
        this.itemIdInput.setMaxLength(128);
        this.itemIdInput.setValue(BuiltInRegistries.ITEM.getKey(VisualConfigState.getWinningItem()).toString());
        this.addRenderableWidget(this.itemIdInput);

        // 5. Optional Custom Name Input + Apply
        this.customNameInput = new EditBox(this.font, centerX - 110, topY + 144, 155, 20, Component.literal("Custom Item Name"));
        this.customNameInput.setMaxLength(64);
        this.customNameInput.setHint(Component.literal("Custom Name (blank = default)"));
        this.customNameInput.setValue(VisualConfigState.getCustomDisplayName());
        this.addRenderableWidget(this.customNameInput);

        this.addRenderableWidget(Button.builder(Component.literal("Apply"), btn -> {
            VisualConfigState.setCustomDisplayName(this.customNameInput.getValue());
            if (VisualConfigState.setWinningItemFromId(this.itemIdInput.getValue())) {
                ItemStack chosen = VisualConfigState.getWinningItemStack();
                this.statusFeedback = Component.literal("Set: " + chosen.getHoverName().getString());
            } else {
                this.statusFeedback = Component.literal("Unknown item ID! Example: minecraft:mace");
            }
        }).bounds(centerX + 50, topY + 144, 60, 20).build());

        // 6. Reset Visuals, Clear Dispensers & Done
        this.addRenderableWidget(Button.builder(Component.literal("Reset Visuals"), btn -> {
            VisualConfigState.resetVisualState();
            this.statusFeedback = Component.literal("Reset fake dispenser/inventory state.");
        }).bounds(centerX - 110, topY + 172, 72, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Clear Disp."), btn -> {
            if (this.minecraft != null && this.minecraft.level != null) {
                VisualConfigState.clearSelected(this.minecraft.level.dimension());
                this.targetDispenserButton.setMessage(getTargetDispenserLabel());
                this.statusFeedback = Component.literal("Cleared selected dispensers.");
            }
        }).bounds(centerX - 34, topY + 172, 72, 20).build());

        this.addRenderableWidget(Button.builder(Component.literal("Done"), btn -> this.onClose())
                .bounds(centerX + 42, topY + 172, 68, 20).build());
    }

    private Component getToggleLabel() {
        return Component.literal("Visual Override: " + (VisualConfigState.isEnabled() ? "ON" : "OFF"));
    }

    private Component getTargetDispenserLabel() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return Component.literal("Look at a Dispenser to Select");
        }
        HitResult hit = this.minecraft.hitResult;
        if (hit instanceof BlockHitResult blockHit) {
            BlockPos pos = blockHit.getBlockPos();
            if (this.minecraft.level.getBlockState(pos).getBlock() instanceof DispenserBlock) {
                boolean selected = VisualConfigState.isDispenserSelected(this.minecraft.level.dimension(), pos);
                return Component.literal((selected ? "Deselect" : "Select") + " Dispenser (" + pos.toShortString() + ")");
            }
        }
        int count = VisualConfigState.getSelectedCount(this.minecraft.level.dimension());
        return Component.literal("Selected Dispensers: " + count + " (Look at one to toggle)");
    }

    private void toggleCrosshairDispenser() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return;
        }
        HitResult hit = this.minecraft.hitResult;
        if (hit instanceof BlockHitResult blockHit) {
            BlockPos pos = blockHit.getBlockPos();
            if (this.minecraft.level.getBlockState(pos).getBlock() instanceof DispenserBlock) {
                boolean selected = VisualConfigState.toggleDispenser(this.minecraft.level.dimension(), pos);
                this.statusFeedback = Component.literal(
                        (selected ? "Selected" : "Deselected") + " dispenser at " + pos.toShortString()
                );
                return;
            }
        }
        this.statusFeedback = Component.literal("Aim your crosshair at a dispenser first!");
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int topY = this.height / 2 - 102;

        graphics.centeredText(this.font, this.title, centerX, topY - 16, 0xFFFFFFFF);
        graphics.centeredText(this.font, Component.literal("Choose Winning Visual Item:"), centerX, topY + 47, 0xFFCCCCCC);
        graphics.centeredText(this.font, Component.literal("Display Name in Inventory:"), centerX, topY + 132, 0xFFCCCCCC);

        if (!this.statusFeedback.getString().isEmpty()) {
            graphics.centeredText(this.font, this.statusFeedback, centerX, topY + 198, 0xFF55FF55);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
