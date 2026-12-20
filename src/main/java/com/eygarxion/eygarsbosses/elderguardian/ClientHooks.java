package com.eygarxion.eygarsbosses.elderguardian;

import net.minecraft.world.entity.monster.ElderGuardian;

import java.util.function.Consumer;

public final class ClientHooks {
    private ClientHooks() {}

    public static Consumer<ElderGuardian> guardianTick = null;
}
