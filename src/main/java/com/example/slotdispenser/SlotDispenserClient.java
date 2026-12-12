package com.example.slotdispenser;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.DispenserBlock;

public class SlotDispenserClient implements ClientModInitializer {
    public static final String MOD_ID = "slotdispenser";

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));

    private static KeyMapping toggleKey;
    private static KeyMapping menuKey;

    @Override
    public void onInitializeClient() {
        toggleKey = KeyMappingHelper.registerKeyBinding(new KeyMapping(
                "key.slotdispenser.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_G,
                CATEGORY
        ));

        menuKey = KeyMappingHelper.registerKeyBinding(new KeyMapping(
                "key.slotdispenser.menu",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_H,
                CATEGORY
        ));

        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (!world.isClientSide()) {
                return InteractionResult.PASS;
            }
            BlockPos pos = hitResult.getBlockPos();
            if (!(world.getBlockState(pos).getBlock() instanceof DispenserBlock)) {
                return InteractionResult.PASS;
            }

            if (player.isShiftKeyDown()) {
                boolean selected = VisualConfigState.toggleDispenser(world.dimension(), pos);
                player.sendOverlayMessage(Component.literal(selected
                        ? "[SlotDispenser] Selected dispenser at " + pos.toShortString()
                        : "[SlotDispenser] Deselected dispenser at " + pos.toShortString()));
                return InteractionResult.SUCCESS;
            }

            VisualConfigState.recordOpenedDispenser(world.dimension(), pos);
            return InteractionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.consumeClick()) {
                boolean nowEnabled = VisualConfigState.toggleEnabled();
                if (client.player != null) {
                    client.player.sendOverlayMessage(Component.literal(
                            "[SlotDispenser] Visual Override: " + (nowEnabled ? "ON" : "OFF")
                    ));
                }
            }

            while (menuKey.consumeClick()) {
                if (client.gui.screen() instanceof DispenserVisualMenuScreen) {
                    client.gui.setScreen(null);
                } else if (client.level != null) {
                    client.gui.setScreen(new DispenserVisualMenuScreen());
                }
            }
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) ->
                VisualConfigState.resetVisualState()
        );
    }
}
