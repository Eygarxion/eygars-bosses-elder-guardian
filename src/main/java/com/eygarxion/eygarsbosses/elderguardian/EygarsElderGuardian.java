package com.eygarxion.eygarsbosses.elderguardian;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData;
import com.eygarxion.eygarsbosses.elderguardian.client.ClientInit;
import com.eygarxion.eygarsbosses.elderguardian.registry.ModRegistry;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Eygar's Bosses - Elder Guardian.
 * <p>
 * The vanilla ElderGuardian entity is kept; ElderGuardianMixin hands its AI to
 * {@link com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBrain}. MonumentBuildingMixin replaces the ocean
 * monument with {@link com.eygarxion.eygarsbosses.elderguardian.world.MonumentShape}.
 */
@Mod(EygarsElderGuardian.MODID)
public final class EygarsElderGuardian {
    public static final String MODID = "eygars_elder_guardian";
    /** namespace of the combined Return to New Bosses mod: only used to map old registry names in existing worlds */
    public static final String LEGACY_NAMESPACE = "returntonewbosses";
    public static final Logger LOG = LogUtils.getLogger();

    public EygarsElderGuardian(IEventBus modBus, ModContainer container) {
        GuardianData.init();
        ModRegistry.register(modBus);
        container.registerConfig(ModConfig.Type.COMMON, GuardianConfig.COMMON_SPEC);
        NeoForge.EVENT_BUS.addListener(GuardianCommands::register);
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
