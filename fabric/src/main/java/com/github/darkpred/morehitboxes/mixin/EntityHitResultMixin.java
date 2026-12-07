package com.github.darkpred.morehitboxes.mixin;

import com.github.darkpred.morehitboxes.api.MultiPart;
import com.github.darkpred.morehitboxes.api.MultiPartEntity;
import com.github.darkpred.morehitboxes.internal.MultiPartEntityHitResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Adds a {@link MultiPart} field that is used to determine the exact part hit during an attack
 */
@Mixin(EntityHitResult.class)
public abstract class EntityHitResultMixin<T extends Mob & MultiPartEntity<T>> implements MultiPartEntityHitResult<T> {
    @Unique
    @Nullable
    @SuppressWarnings("java:S116")
    private MultiPart<T> moreHitboxes$part;

    @Override
    public void moreHitboxes$setMultiPart(@NotNull MultiPart<T> part) {
        this.moreHitboxes$part = part;
    }

    @Override
    public @Nullable MultiPart<T> moreHitboxes$getMultiPart() {
        return moreHitboxes$part;
    }
}
