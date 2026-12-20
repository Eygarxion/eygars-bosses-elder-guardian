package com.eygarxion.eygarsbosses.elderguardian.boss;

public interface GuardianAccess {
    GuardianBrain eygarsGuardian$brain();

    /** the pose engine (hitboxes + attack points); null if the animated hitboxes are off */
    GuardianBody eygarsGuardian$body();

    GuardianPart[] eygarsGuardian$parts();
}
