package com.github.darkpred.morehitboxes.internal;

import com.github.darkpred.morehitboxes.api.MultiPart;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;

public class ProjectileUtilOverride {

    /**
     * Uses {@link MultiPartEntityHitResult} to add the correct part to the EntityHitResult
     */
    @Contract("null -> null")
    public static EntityHitResult modifyPartEntity(@Nullable EntityHitResult original) {
        if (original == null) {
            return null;
        }
        if (original.getEntity() instanceof MultiPart<?> part) {
            EntityHitResult hitResult = new EntityHitResult(part.getParent(), original.getLocation());
            ((MultiPartEntityHitResult) hitResult).moreHitboxes$setMultiPart(part);
            return hitResult;
        }
        return original;
    }
}
