package com.github.darkpred.morehitboxes.mixin;

import com.github.darkpred.morehitboxes.internal.MultiPartEntityHitResult;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThrownTrident.class)
public class ThrownTridentMixin {

    /**
     * Replace the hurt call to the parent entity
     * @see com.github.darkpred.morehitboxes.api.MultiPartEntity#partHurt
     */
    @ModifyReceiver(method = "onHitEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    public Entity attackMultiPart(Entity target, DamageSource source, float amount, @Local(argsOnly = true) EntityHitResult result) {
        if (result instanceof MultiPartEntityHitResult<?> multiResult && multiResult.moreHitboxes$getMultiPart() != null) {
            return multiResult.moreHitboxes$getMultiPart().getEntity();
        }
        return target;
    }
}
