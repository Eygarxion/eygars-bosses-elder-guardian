package com.eygarxion.eygarsbosses.elderguardian.registry;

import com.eygarxion.eygarsbosses.elderguardian.EygarsElderGuardian;
import com.eygarxion.eygarsbosses.elderguardian.entity.GuardianTrident;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    private ModRegistry() {}

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EygarsElderGuardian.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GuardianTrident>>
            GUARDIAN_TRIDENT =
                    ENTITIES.register(
                            "guardian_trident",
                            () ->
                                    EntityType.Builder.<GuardianTrident>of(
                                                    GuardianTrident::new, MobCategory.MISC)
                                            .sized(0.5f, 0.5f)
                                            .clientTrackingRange(6)
                                            .updateInterval(1)
                                            .build("guardian_trident"));

    public static void register(IEventBus modBus) {
        ENTITIES.addAlias(
                EygarsElderGuardian.legacyId("guardian_trident"),
                EygarsElderGuardian.id("guardian_trident"));
        ENTITIES.register(modBus);
    }
}
