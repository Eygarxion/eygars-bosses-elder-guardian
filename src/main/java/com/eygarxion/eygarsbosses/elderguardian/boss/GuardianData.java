package com.eygarxion.eygarsbosses.elderguardian.boss;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.monster.ElderGuardian;
import org.joml.Vector3f;

/** synced data + timings of the new Elder Guardian (data registered through GuardianMixin) */
public final class GuardianData {
    private GuardianData() {}

    static {
        // ElderGuardian (and its parents) must reserve their own data ids before ours
        try {
            Class.forName(ElderGuardian.class.getName(), true, ElderGuardian.class.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    /** HOVER / SWIM (id | seq << 8) */
    public static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
    /** the clip it plays (id | seq << 8: a repeat restarts it) */
    public static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
    /** end point of the eye beam while it fires (y = NONE_Y: no beam) */
    public static final EntityDataAccessor<Vector3f> BEAM = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.VECTOR3);
    /** the server's swim velocity (blocks/tick): the swim attitude and the tail's lag are driven by it */
    public static final EntityDataAccessor<Vector3f> VEL = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.VECTOR3);
    /** entity its eye follows (-1: none) */
    public static final EntityDataAccessor<Integer> LOOK = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
    /** eye charge 0..1: the amber iris glows orange, then white, before a beam / during the ultimate */
    public static final EntityDataAccessor<Float> CHARGE = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.FLOAT);
    /** counter: the spines twitch (thorns paid back) */
    public static final EntityDataAccessor<Integer> TWITCH = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.INT);
    /** the ultimate: orb position, ticks into the 5 s lock (-1 before), and every locked target (id, visible) */
    /** the line of the spinning-lance dash (unit vector; zero when not dashing): the body is laid along it */
    public static final EntityDataAccessor<Vector3f> DASH = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.VECTOR3);
    /** extra pitch (radians, + = up) that aims a claw / tail strike at a prey above or below */
    public static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.FLOAT);
    public static final EntityDataAccessor<CompoundTag> ULT = SynchedEntityData.defineId(ElderGuardian.class, EntityDataSerializers.COMPOUND_TAG);

    public static void init() {}

    public static final float NONE_Y = -9999f;
    public static final float SCALE = 0.8f;           // model px * SCALE / 16 = blocks
    public static final double PX = SCALE / 16.0;

    public static final int HOVER = 0, SWIM = 1;

    public static final int NONE = 0, CLAW_R = 1, CLAW_L = 2, TAIL = 3, DASH_CURL = 4, DASH_BALL = 5, DASH_TURN = 6, DASH_OPEN = 7,
            TRIDENT = 8, BEAM_PREP = 9, BEAM_FIRE = 10, BEAM_END = 11, ULT_LAND = 12, ULT_RAISE = 13, ULT_HOLD = 14, ULT_END = 15;
    /** clip of each action (animation.elder_guardian.<name>) */
    public static final String[] ACTION_ANIMS = {null, "claw_r", "claw_l", "tail", "dash_aim", "dash_lance", "dash_turn", "dash_open",
            "trident_cast", "beam_prep", "beam_fire", "beam_end", "ult_land", "ult_raise", "ult_hold", "ult_end"};
    /** names for /eygarsbosses guardian action */
    public static final String[] ACTION_NAMES = {"none", "claw_r", "claw_l", "tail", "dash", "dash_ball", "dash_turn", "dash_open",
            "tridents", "beam", "beam_fire", "beam_end", "ultimate", "ult_raise", "ult_hold", "ult_end"};

    // timings (ticks)
    // hit windows are measured on the clip as it is really drawn: GeckoLib blends 4 ticks into an attack clip, so the
    // claw's sweep (0.38 - 0.56 s into the clip) passes on ticks ~12 - 16, the tail's lash (0.45 - 0.70 s) on ~13 - 18
    public static final int ACTION_BLEND_T = 4;
    public static final int T_CLAW = 30, T_CLAW_TRACK = 6, T_CLAW_A = 11, T_CLAW_B = 17;
    public static final double CLAW_STRIKE_T = 0.50;      // clip time (s) of the middle of the sweep: the point aimed at
    public static final int T_TAIL = 34, T_TAIL_A = 12, T_TAIL_B = 19;
    public static final int T_DASH_CURL = 18, T_DASH_TURN = 9, T_DASH_OPEN = 16;
    public static final int T_TRIDENT = 30, T_TRIDENT_FORM = 8, T_TRIDENT_GO = 21;
    public static final int T_BEAM_PREP = 24, T_BEAM_LOCK = 10, T_BEAM_FIRE = 50, T_BEAM_END = 16;
    public static final int T_ULT_LAND = 20, T_ULT_RAISE = 18, T_ULT_ORB = 20, T_ULT_LOCK = 200, T_ULT_END = 24;
    // death: the flip and sink (clip, 4 s), the life goes out of the eye, the corpse dissolves from the fin tips to the
    // head, the eye last; the trident appears as the last of it goes
    public static final int T_DEATH_FADE = 30, T_DISSOLVE = 100, T_DISSOLVE_END = 220, T_EYE_FLASH = 228, T_DROP = 238, T_DEATH = 250;

    public static int id(int packed) { return packed & 0xFF; }

    /** gaze weight of a clip: the head is posed by the clip itself while curled, in the ultimate and when dying */
    public static float gaze(int action) {
        return switch (action) {
            case DASH_CURL, DASH_BALL, DASH_TURN, DASH_OPEN, ULT_LAND, ULT_RAISE, ULT_HOLD, ULT_END -> 0f;
            default -> 1f;
        };
    }
}
