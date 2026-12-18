package com.github.darkpred.morehitboxes.internal;

import software.bernie.geckolib.event.GeoRenderEvent;

public class GeckoLibEvents {

    public static void init() {
        GeoRenderEvent.Entity.Post.EVENT.register(event -> {
            GeckoLibBoneReader.readBones(event.getEntity(), event.getModel());
            if (event.getEntity() instanceof GeckoLibMultiPartMob multiPartMob) {
                multiPartMob.moreHitboxes$updateRenderTick();
            }
        });
    }
}
