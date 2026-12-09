package com.github.darkpred.morehitboxes;

import com.github.darkpred.morehitboxes.internal.ForgeNetworking;
import com.github.darkpred.morehitboxes.internal.GeckoLibEvents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLLoader;
import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
@Mod(MoreHitboxesMod.MOD_ID)
public class ForgeMoreHitboxesMod {

    public ForgeMoreHitboxesMod() {
        MoreHitboxesMod.init();
        if (ModList.get().isLoaded("geckolib") && FMLLoader.getDist() == Dist.CLIENT) {
            MinecraftForge.EVENT_BUS.addListener(GeckoLibEvents::incrementCurrentRenderTick);
        }
        ForgeNetworking.init();
        MinecraftForge.EVENT_BUS.addListener(ForgeNetworking::onDatapackSync);
    }
}
