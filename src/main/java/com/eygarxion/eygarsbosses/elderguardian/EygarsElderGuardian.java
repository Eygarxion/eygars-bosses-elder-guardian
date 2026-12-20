package com.eygarxion.eygarsbosses.elderguardian;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBody;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBrain;
import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.eygarxion.eygarsbosses.elderguardian.client.ClientInit;
import com.eygarxion.eygarsbosses.elderguardian.registry.ModRegistry;
import com.eygarxion.eygarsbosses.elderguardian.rig.Rig;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;

import org.slf4j.Logger;

import java.util.concurrent.CompletableFuture;

@Mod(EygarsElderGuardian.MODID)
public final class EygarsElderGuardian {
    public static final String MODID = "eygars_elder_guardian";

    public static final String LEGACY_NAMESPACE = "returntonewbosses";

    public static final Logger LOG = LogUtils.getLogger();

    public EygarsElderGuardian(IEventBus modBus, ModContainer container) {
        GuardianData.init();

        // Load the rig off-thread at startup, the first guardian would otherwise stall a frame.
        modBus.addListener(
                (FMLCommonSetupEvent e) ->
                        CompletableFuture.runAsync(
                                () -> Rig.get(GuardianBody.RIG, GuardianBody.ANIM_FILE)));
        ModRegistry.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, GuardianConfig.COMMON_SPEC);
        NeoForge.EVENT_BUS.addListener(GuardianCommands::register);
        NeoForge.EVENT_BUS.addListener(GuardianBrain::sweepBars);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ClientInit.init(modBus, container);
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    public static ResourceLocation legacyId(String path) {
        return ResourceLocation.fromNamespaceAndPath(LEGACY_NAMESPACE, path);
    }
}
