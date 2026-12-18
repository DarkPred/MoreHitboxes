package com.github.darkpred.morehitboxes.mixin;


import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

@Mixin(GeoEntityRenderer.class)
public abstract class GeoEntityRendererMixin<T extends Entity & GeoAnimatable> {

    /**
     * Save localMatrix for next mixin
     */
    @Inject(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/Entity;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            remap = false, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lsoftware/bernie/geckolib/cache/object/GeoBone;setModelSpaceMatrix(Lorg/joml/Matrix4f;)V"))
    private void getBonePositions(PoseStack poseStack, T animatable, GeoBone bone, RenderType renderType, MultiBufferSource bufferSource, VertexConsumer buffer,
                                  boolean isReRender, float partialTick, int packedLight, int packedOverlay, float red,
                                  float green, float blue, float alpha, CallbackInfo ci, @Local(name = "localMatrix") Matrix4f localMatrix,
                                  @Share("localMatrix") LocalRef<Matrix4f> shared) {
        shared.set(new Matrix4f(localMatrix));
    }

    /**
     * Fixes bug where original call uses translation instead of translate
     */
    @WrapOperation(method = "renderRecursively(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/Entity;Lsoftware/bernie/geckolib/cache/object/GeoBone;Lnet/minecraft/client/renderer/RenderType;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/mojang/blaze3d/vertex/VertexConsumer;ZFIIFFFF)V",
            remap = false, at = @At(value = "INVOKE",
            target = "Lorg/joml/Matrix4f;translation(Lorg/joml/Vector3fc;)Lorg/joml/Matrix4f;"))
    private Matrix4f getBonePositions(Matrix4f instance, Vector3fc offset, Operation<Matrix4f> original, @Share("localMatrix") LocalRef<Matrix4f> shared) {
        //Only if no other mod has fixed the bug. Also need to reset the value for the 2nd call
        if (instance.equals(shared.get())) {
            shared.set(new Matrix4f(instance.translate(offset)));
            return shared.get();
        }
        return instance;
    }
}
