package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.ClientHooks;
import com.eygarxion.eygarsbosses.elderguardian.rig.AnimObserver;
import com.eygarxion.eygarsbosses.elderguardian.registry.ModRegistry;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientInit {
    private ClientInit() {}

    public static void init(IEventBus modBus, ModContainer container) {
        // the mod list's "Config" button opens NeoForge's configuration screen (texts come from the language files)
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ClientInit::renderers);
        NeoForge.EVENT_BUS.addListener(BossBarRenderer::onBossProgress);
        NeoForge.EVENT_BUS.addListener(BossHitboxFrame::onFrame);
        ClientHooks.guardianTick = GuardianClientFx::tick;
        AnimObserver.client = AnimObserverImpl::read;
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(EntityType.ELDER_GUARDIAN, GuardianRenderer::new);
        e.registerEntityRenderer(ModRegistry.GUARDIAN_TRIDENT.get(), GuardianTridentRenderer::new);
    }
}
