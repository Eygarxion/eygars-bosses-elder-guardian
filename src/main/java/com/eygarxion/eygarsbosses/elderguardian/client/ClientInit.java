package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.ClientHooks;
import com.eygarxion.eygarsbosses.elderguardian.registry.ModRegistry;
import com.eygarxion.eygarsbosses.elderguardian.rig.AnimObserver;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

public final class ClientInit {
    private ClientInit() {}

    public static void init(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ClientInit::renderers);
        NeoForge.EVENT_BUS.addListener(BossBarRenderer::onBossProgress);
        NeoForge.EVENT_BUS.addListener(BossHitboxFrame::onFrame);
        NeoForge.EVENT_BUS.addListener(ClientInit::dropGone);
        NeoForge.EVENT_BUS.addListener(ClientInit::onLogout);
        ClientHooks.guardianTick = GuardianClientFx::tick;
        AnimObserver.client = AnimObserverImpl::read;
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(EntityType.ELDER_GUARDIAN, GuardianRenderer::new);
        e.registerEntityRenderer(ModRegistry.GUARDIAN_TRIDENT.get(), GuardianTridentRenderer::new);
    }

    // Forget state of guardians that are no longer around.
    private static void dropGone(ClientTickEvent.Post e) {
        Level lv = Minecraft.getInstance().level;
        if (lv == null) return;
        GuardianClientFx.TRACK.keySet().removeIf(id -> lv.getEntity(id) == null);
        GuardianProcedural.EYE.keySet().removeIf(id -> lv.getEntity(id) == null);
    }

    // Entity ids start over in the next world, so per-entity state must not outlive this one.
    private static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        GuardianClientFx.TRACK.clear();
        GuardianProcedural.EYE.clear();
        AnimObserverImpl.DRAWN.clear();
        BossBarRenderer.LAG.clear();
    }
}
