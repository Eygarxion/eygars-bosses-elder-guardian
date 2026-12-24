package com.eygarxion.eygarsbosses.elderguardian.world;

import java.util.Collection;

/** A region in which ores, plants and the like may not be placed into a monument. */
public interface GuardedRegion {
    void eygarsGuardian$guard(Collection<Monument> monuments);

    /** While the monument itself is built. */
    void eygarsGuardian$pause(boolean paused);
}
