package com.eygarxion.eygarsbosses.elderguardian.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.monster.ElderGuardian;

import org.joml.Vector3f;

public final class GuardianData {
    private GuardianData() {}

    public static EntityDataAccessor<Integer> STATE;

    public static EntityDataAccessor<Integer> ACTION;

    public static EntityDataAccessor<Vector3f> BEAM;

    public static EntityDataAccessor<Vector3f> VEL;

    public static EntityDataAccessor<Integer> LOOK;

    public static EntityDataAccessor<Float> CHARGE;

    public static EntityDataAccessor<Integer> TWITCH;

    public static EntityDataAccessor<Vector3f> DASH;

    public static EntityDataAccessor<Float> AIM;

    public static EntityDataAccessor<CompoundTag> ULT;

    // The accessors are created in the static block of the entity mixin, so they are defined
    // by the entity class itself (NeoForge warns otherwise) and right after the vanilla ones.
    // Loading the entity class here makes sure they exist before anyone reads them.
    public static void init() {
        try {
            Class.forName(
                    ElderGuardian.class.getName(), true, ElderGuardian.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    public static final float NONE_Y = -9999f;
    public static final float SCALE = 0.8f;
    public static final double PX = SCALE / 16.0;

    public static final int HOVER = 0, SWIM = 1;
    public static final int NONE = 0,
            CLAW_R = 1,
            CLAW_L = 2,
            TAIL = 3,
            DASH_CURL = 4,
            DASH_BALL = 5,
            DASH_TURN = 6,
            DASH_OPEN = 7,
            TRIDENT = 8,
            BEAM_PREP = 9,
            BEAM_FIRE = 10,
            BEAM_END = 11,
            ULT_LAND = 12,
            ULT_RAISE = 13,
            ULT_HOLD = 14,
            ULT_END = 15;

    public static final String[] ACTION_ANIMS = {
        null,
        "claw_r",
        "claw_l",
        "tail",
        "dash_aim",
        "dash_lance",
        "dash_turn",
        "dash_open",
        "trident_cast",
        "beam_prep",
        "beam_fire",
        "beam_end",
        "ult_land",
        "ult_raise",
        "ult_hold",
        "ult_end"
    };

    public static final String[] ACTION_NAMES = {
        "none",
        "claw_r",
        "claw_l",
        "tail",
        "dash",
        "dash_ball",
        "dash_turn",
        "dash_open",
        "tridents",
        "beam",
        "beam_fire",
        "beam_end",
        "ultimate",
        "ult_raise",
        "ult_hold",
        "ult_end"
    };

    public static final int ACTION_BLEND_T = 4;
    public static final int T_CLAW = 30, T_CLAW_TRACK = 6, T_CLAW_A = 11, T_CLAW_B = 17;
    public static final double CLAW_STRIKE_T = 0.50;
    public static final int T_TAIL = 34, T_TAIL_A = 12, T_TAIL_B = 19;
    public static final int T_DASH_CURL = 18, T_DASH_TURN = 9, T_DASH_OPEN = 16;
    public static final int T_TRIDENT = 61, T_TRIDENT_FORM = 9, T_TRIDENT_GO = 38;
    public static final int T_BEAM_PREP = 24, T_BEAM_LOCK = 10, T_BEAM_FIRE = 50, T_BEAM_END = 16;
    public static final int T_ULT_LAND = 20,
            T_ULT_RAISE = 18,
            T_ULT_ORB = 20,
            T_ULT_LOCK = 200,
            T_ULT_END = 24;
    public static final int T_DEATH_FADE = 30,
            T_DISSOLVE = 100,
            T_DISSOLVE_END = 220,
            T_EYE_FLASH = 228,
            T_DROP = 238,
            T_DEATH = 250;

    public static int id(int packed) {
        return packed & 0xFF;
    }

    public static float gaze(int action) {
        return switch (action) {
            case DASH_CURL,
                            DASH_BALL,
                            DASH_TURN,
                            DASH_OPEN,
                            ULT_LAND,
                            ULT_RAISE,
                            ULT_HOLD,
                            ULT_END ->
                    0f;
            default -> 1f;
        };
    }
}
