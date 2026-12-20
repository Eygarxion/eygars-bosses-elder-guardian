package com.eygarxion.eygarsbosses.elderguardian;

import net.minecraft.world.entity.monster.ElderGuardian;

import java.util.function.Consumer;

/** Side bridge: client code installs its hooks here, so common code never loads client classes. */
public final class ClientHooks {
    private ClientHooks() {}

    /** per-tick client effects of an elder guardian; null on a dedicated server */
    public static Consumer<ElderGuardian> guardianTick = null;
}
