package com.github.darkpred.morehitboxes.internal;

import com.github.darkpred.morehitboxes.api.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

/**
 * Moves hitboxes and anchors to their geckolib bones after the entity has been rendered
 */
@ApiStatus.Internal
public class GeckoLibBoneReader {
    private GeckoLibBoneReader() {
    }

    public static void readBones(Entity entity, BakedGeoModel model) {
        if (!(entity instanceof GeckoLibMultiPartEntity<?> multiPartEntity)) {
            return;
        }
        if (entity instanceof GeckoLibMultiPartMob multiPartMob && !multiPartMob.moreHitboxes$isNewRenderTick()) {
            return;
        }
        if (!canActuallyRender(entity)) {
            return;
        }
        for (GeoBone bone : model.topLevelBones()) {
            readBone(entity, multiPartEntity, bone);
        }
    }

    private static boolean canActuallyRender(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player == null || !entity.isInvisibleTo(minecraft.player) || minecraft.shouldEntityAppearGlowing(entity);
    }

    private static void readBone(Entity entity, GeckoLibMultiPartEntity<?> multiPartEntity, GeoBone bone) {
        applyBone(entity, multiPartEntity, bone);
        if (bone.isHidingChildren()) {
            return;
        }
        for (GeoBone child : bone.getChildBones()) {
            readBone(entity, multiPartEntity, child);
        }
    }

    private static void applyBone(Entity entity, GeckoLibMultiPartEntity<?> multiPartEntity, GeoBone bone) {
        EntityHitboxData<?> hitboxData = multiPartEntity.getEntityHitboxData();
        MultiPart<?> part = hitboxData.getCustomPart(bone.getName());
        if (part != null) {
            //Tick hitboxes
            Vector3d localPos = bone.getLocalPosition();
            AnimationOverride override = new AnimationOverride(new Vec3(localPos.x, localPos.y, localPos.z), bone.getScaleX(), bone.getScaleY());
            part.setOverride(override);
            //TODO: Could also update the position of the part directly but that would make separating the library from geckolib more tedious
        } else if (hitboxData.getAnchorData().isAnchor(bone.getName())) {
            Vector3d localPos = bone.getLocalPosition();
            Vec3 pos = new Vec3(localPos.x, localPos.y, localPos.z);
            hitboxData.getAnchorData().updatePosition(bone.getName(), pos);
        } else if (multiPartEntity.canSetAnchorPos(bone.getName())) {
            Vector3d localPos = bone.getLocalPosition();
            multiPartEntity.setAnchorPos(bone.getName(), new Vec3(localPos.x, localPos.y, localPos.z));
        } else {
            AttackBoxData attackBoxData = hitboxData.getAttackBoxData();
            HitboxData attackBox = attackBoxData.getAttackBox(bone.getName());
            if (attackBox != null && attackBoxData.isAttackBoxActive(attackBox)) {
                Vector3d worldPos = bone.getWorldPosition();
                attackBoxData.moveActiveAttackBox(attackBox, new Vec3(worldPos.x, worldPos.y, worldPos.z));
            }
        }
    }
}
