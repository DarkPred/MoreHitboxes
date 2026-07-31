package com.github.darkpred.morehitboxes.internal;

import com.github.darkpred.morehitboxes.api.AttackBoxData;
import com.github.darkpred.morehitboxes.api.HitboxData;
import com.github.darkpred.morehitboxes.api.MultiPartEntity;
import com.github.darkpred.morehitboxes.platform.Services;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

@ApiStatus.Internal
public class AttackBoxDataInternal<T extends Mob & MultiPartEntity<T>> implements AttackBoxData {
    private final Map<String, HitboxData> attackBoxes = new Object2ObjectOpenHashMap<>();
    private final Map<HitboxData, Vec3> activeAttackBoxes = new Object2ObjectOpenHashMap<>();
    private long attackBoxEndTime;
    private final T entity;

    public AttackBoxDataInternal(T entity) {
        this.entity = entity;
    }

    @Override
    public void addAttackBox(@NotNull String ref, @NotNull HitboxData hitboxData) {
        attackBoxes.put(ref, hitboxData);
    }

    @Override
    public HitboxData getAttackBox(@NotNull String ref) {
        return attackBoxes.get(ref);
    }

    @Override
    public void moveActiveAttackBox(@NotNull HitboxData attackBox, @NotNull Vec3 worldPos) {
        activeAttackBoxes.put(attackBox, worldPos);
    }

    @Override
    public boolean isAttackBoxActive(@NotNull HitboxData attackBox) {
        return activeAttackBoxes.containsKey(attackBox);
    }

    @Override
    public void activateAttackBoxes(@NotNull Level level, double attackDuration) {
        attackBoxes.values().forEach(hitbox -> activeAttackBoxes.put(hitbox, Vec3.ZERO));
        attackBoxEndTime = (long) (level.getGameTime() + attackDuration);
    }

    @Override
    public void clientTick(@NotNull Level level) {
        if (level.getGameTime() > attackBoxEndTime) {
            activeAttackBoxes.clear();
        }
        for (Map.Entry<HitboxData, Vec3> entry : activeAttackBoxes.entrySet()) {
            HitboxData hitbox = entry.getKey();
            EntityDimensions size = EntityDimensions.scalable(hitbox.width(), hitbox.height()).scale(entity.getScale());
            AABB aabb = size.makeBoundingBox(entry.getValue());
            Player player = DistUtilFactory.DIST_UTIL.handleIntersect(aabb);
            if (player != null) {
                if (entity.attackBoxHit(player)) {
                    activeAttackBoxes.clear();
                }
                break;
            }
        }
    }

    @Override
    public @NotNull Map<HitboxData, Vec3> getActiveBoxes() {
        return activeAttackBoxes;
    }

    @Override
    public long attackBoxEndTime() {
        return attackBoxEndTime;
    }

    @ApiStatus.Internal
    public interface DistUtilFactory {
        DistUtilFactory DIST_UTIL = Services.load(DistUtilFactory.class);

        Player handleIntersect(AABB aabb);
    }
}
