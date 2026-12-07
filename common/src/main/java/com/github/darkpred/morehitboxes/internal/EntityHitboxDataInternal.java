package com.github.darkpred.morehitboxes.internal;

import com.github.darkpred.morehitboxes.api.*;
import com.github.darkpred.morehitboxes.platform.Services;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

@ApiStatus.Internal
public class EntityHitboxDataInternal<T extends Mob & MultiPartEntity<T>> implements EntityHitboxData<T> {
    private final List<MultiPart<T>> parts = new ObjectArrayList<>();
    private final Map<String, MultiPart<T>> partsByRef = new Object2ObjectOpenHashMap<>();
    private final T entity;
    private final AttackBoxData attackBoxData;
    private final AnchorData anchorData;
    private final boolean fixPosOnRefresh;
    private final boolean usesAttackBounds;
    private AABB attackBounds = new AABB(0, 0, 0, 0, 0, 0);
    private AABB cullingBounds = new AABB(0, 0, 0, 0, 0, 0);
    private float headRadius;
    private float length;
    private float frustumWidthRadius;
    private float frustumHeight;

    public EntityHitboxDataInternal(@NotNull T entity, boolean fixPosOnRefresh, boolean usesAttackBounds) {
        this.entity = entity;
        this.attackBoxData = new AttackBoxDataInternal<>(entity);
        this.anchorData = new AnchorDataInternal<>(entity);
        this.fixPosOnRefresh = fixPosOnRefresh;
        this.usesAttackBounds = usesAttackBounds;
        List<HitboxData> hitboxData = HitboxDataLoader.HITBOX_DATA.getHitboxes(EntityType.getKey(entity.getType()));
        float halfWidth = entity.getType().getDimensions().width() / 2;
        length = halfWidth * 2;
        if (hitboxData != null && !hitboxData.isEmpty()) {
            spawnHitBoxes(hitboxData, halfWidth);
        }
        makeAttackBounds();
        makeBoundingBoxForCulling();
    }

    private void spawnHitBoxes(@NotNull List<HitboxData> hitboxesData, float halfWidth) {
        float maxFrustumWidthRadius = 0;
        float maxFrustumHeight = 0;
        double front = halfWidth;
        double back = -halfWidth;
        for (HitboxData hitboxData : hitboxesData) {
            if (hitboxData.isAttackBox()) {
                attackBoxData.addAttackBox(hitboxData.ref(), hitboxData);
            } else if (hitboxData.isAnchor()) {
                anchorData.addAnchor(hitboxData.ref(), hitboxData);
            } else {
                MultiPart<T> part = Services.MULTI_PART.create(entity, hitboxData);
                parts.add(part);
                if (!hitboxData.ref().isBlank()) {
                    partsByRef.put(hitboxData.ref(), part);
                }
                float w = hitboxData.getFrustumWidthRadius();
                if (hitboxData.name().contains("head") && (headRadius == 0 || w > maxFrustumWidthRadius)) {
                    headRadius = w;
                }
                if (w > maxFrustumWidthRadius) {
                    maxFrustumWidthRadius = w;
                }
                float h = hitboxData.getFrustumHeight();
                if (h > maxFrustumHeight) {
                    maxFrustumHeight = h;
                }
                front = Math.max(front, hitboxData.pos().z + hitboxData.width() / 2);
                back = Math.min(back, hitboxData.pos().z - hitboxData.width() / 2);
            }
        }
        frustumWidthRadius = maxFrustumWidthRadius;
        frustumHeight = maxFrustumHeight;
        length = (float) (front - back);
    }

    @Override
    public @NotNull AttackBoxData getAttackBoxData() {
        return attackBoxData;
    }

    @Override
    public @NotNull AnchorData getAnchorData() {
        return anchorData;
    }

    @Override
    public void makeBoundingBoxForCulling() {
        if (hasCustomParts()) {
            cullingBounds = entity.makeBoundingBoxForCulling(frustumWidthRadius, frustumHeight);
        }
    }

    @Override
    public @NotNull AABB getCullingBounds() {
        return cullingBounds;
    }

    @Override
    public void makeAttackBounds() {
        if (!usesAttackBounds) {
            return;
        }
        attackBounds = entity.makeAttackBoundingBox(getHeadRadius() * entity.getScale());
    }

    @Override
    public @NotNull AABB getAttackBounds() {
        return attackBounds;
    }

    @Override
    public float getHeadRadius() {
        return headRadius;
    }

    @Override
    public float getLength() {
        return length;
    }

    @Override
    public boolean hasCustomParts() {
        return !parts.isEmpty();
    }

    @Override
    public @NotNull List<MultiPart<T>> getCustomParts() {
        return parts;
    }

    @Override
    public @Nullable MultiPart<T> getCustomPart(String ref) {
        return partsByRef.get(ref);
    }

    @Override
    public boolean fixPosOnRefresh() {
        return fixPosOnRefresh;
    }
}
