package com.example.slotdispenser.mixin;

import com.example.slotdispenser.VisualConfigState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class ClientLevelEntityMixin {

    @Inject(method = "addEntity", at = @At("TAIL"))
    private void slotdispenser$onClientAddEntity(Entity entity, CallbackInfo ci) {
        if (entity instanceof ItemEntity itemEntity) {
            VisualConfigState.checkAndTrackDispensedEntity((ClientLevel) (Object) this, itemEntity);
        }
    }

    @Inject(method = "removeEntity", at = @At("HEAD"))
    private void slotdispenser$onClientRemoveEntity(int entityId, Entity.RemovalReason reason, CallbackInfo ci) {
        VisualConfigState.untrackEntity(entityId);
    }
}
