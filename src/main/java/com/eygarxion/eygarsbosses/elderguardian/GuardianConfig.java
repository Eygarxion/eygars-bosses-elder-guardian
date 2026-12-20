package com.eygarxion.eygarsbosses.elderguardian;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class GuardianConfig {
    private GuardianConfig() {}

    public static final ModConfigSpec COMMON_SPEC;

    public static final ModConfigSpec.BooleanValue ANIMATED_HITBOXES;
    public static final ModConfigSpec.BooleanValue TARGET_CREATIVE;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.BooleanValue MONUMENT;
    public static final ModConfigSpec.DoubleValue MAX_HEALTH;
    public static final ModConfigSpec.DoubleValue SPEED;
    public static final ModConfigSpec.DoubleValue CLAW_DAMAGE;
    public static final ModConfigSpec.DoubleValue TAIL_DAMAGE;
    public static final ModConfigSpec.DoubleValue SPIKE_DAMAGE;
    public static final ModConfigSpec.DoubleValue BEAM_DAMAGE;
    public static final ModConfigSpec.DoubleValue BEAM_RANGE;
    public static final ModConfigSpec.DoubleValue THORNS_DAMAGE;
    public static final ModConfigSpec.DoubleValue TRIDENT_DAMAGE;
    public static final ModConfigSpec.IntValue TRIDENT_COUNT;
    public static final ModConfigSpec.DoubleValue BEAM_FRACTION;
    public static final ModConfigSpec.BooleanValue ULT;
    public static final ModConfigSpec.DoubleValue ULT_FRACTION;
    public static final ModConfigSpec.DoubleValue ULT_DAMAGE;

    static {
        ModConfigSpec.Builder common = new ModConfigSpec.Builder();
        common.translation(key("general")).push("general");
        ANIMATED_HITBOXES =
                common.translation(key("general.animatedHitboxes"))
                        .comment(
                                "Hitboxes follow the animated model (head, chest, arms, hands,"
                                        + " tail). Press F3+B to see them")
                        .define("animatedHitboxes", true);
        TARGET_CREATIVE =
                common.translation(key("general.targetCreative"))
                        .comment(
                                "Creative-mode players are targeted by the Elder Guardian (useful"
                                        + " for testing)")
                        .define("targetCreative", false);
        common.pop();
        common.translation(key("elderGuardian")).push("elderGuardian");
        ENABLED =
                common.translation(key("elderGuardian.enabled"))
                        .comment("Replace the vanilla Elder Guardian")
                        .define("enabled", true);
        MONUMENT =
                common.translation(key("elderGuardian.customMonument"))
                        .comment(
                                "Generate the redesigned ocean monument (one boss, arena below)."
                                        + " Only affects newly generated monuments")
                        .define("customMonument", true);
        MAX_HEALTH =
                common.translation(key("elderGuardian.maxHealth"))
                        .comment("Maximum health of the Elder Guardian (vanilla 80)")
                        .defineInRange("maxHealth", 512.0, 1.0, 100000.0);
        SPEED =
                common.translation(key("elderGuardian.swimSpeed"))
                        .comment("Swim speed multiplier")
                        .defineInRange("swimSpeed", 1.0, 0.1, 4.0);
        CLAW_DAMAGE =
                common.translation(key("elderGuardian.clawDamage"))
                        .comment("Damage of a claw strike")
                        .defineInRange("clawDamage", 22.0, 0.0, 500.0);
        TAIL_DAMAGE =
                common.translation(key("elderGuardian.tailDamage"))
                        .comment("Damage of a tail strike")
                        .defineInRange("tailDamage", 20.0, 0.0, 500.0);
        SPIKE_DAMAGE =
                common.translation(key("elderGuardian.spikeDamage"))
                        .comment(
                                "Spinning there-and-back dash: damage of one hit (every creature at"
                                        + " most once each way)")
                        .defineInRange("spikeDamage", 16.0, 0.0, 500.0);
        BEAM_DAMAGE =
                common.translation(key("elderGuardian.beamDamage"))
                        .comment("Eye beam damage every 4 ticks")
                        .defineInRange("beamDamage", 5.0, 0.0, 500.0);
        BEAM_RANGE =
                common.translation(key("elderGuardian.beamRange"))
                        .comment("Reach of the eye beam, in blocks")
                        .defineInRange("beamRange", 40.0, 5.0, 100.0);
        THORNS_DAMAGE =
                common.translation(key("elderGuardian.thornsDamage"))
                        .comment(
                                "Thorns: damage an attacker takes when it hits the boss up close"
                                        + " (once per blow)")
                        .defineInRange("thornsDamage", 4.0, 0.0, 200.0);
        TRIDENT_DAMAGE =
                common.translation(key("elderGuardian.tridentDamage"))
                        .comment("Homing tridents: damage of one trident")
                        .defineInRange("tridentDamage", 9.0, 0.0, 200.0);
        TRIDENT_COUNT =
                common.translation(key("elderGuardian.tridentCount"))
                        .comment("Tridents summoned per cast")
                        .defineInRange("tridentCount", 4, 1, 12);
        BEAM_FRACTION =
                common.translation(key("elderGuardian.beamHealthFraction"))
                        .comment(
                                "The single-target eye beam is only used below this share of"
                                        + " health")
                        .defineInRange("beamHealthFraction", 0.7, 0.0, 1.0);
        ULT =
                common.translation(key("elderGuardian.ultimate"))
                        .comment(
                                "The ultimate: a ten-second mass lock-on from an orb above its"
                                        + " head; only cover (pillars) saves you")
                        .define("ultimate", true);
        ULT_FRACTION =
                common.translation(key("elderGuardian.ultimateHealthFraction"))
                        .comment("Health share that triggers the ultimate (once per fight)")
                        .defineInRange("ultimateHealthFraction", 0.3, 0.0, 1.0);
        ULT_DAMAGE =
                common.translation(key("elderGuardian.ultimateDamage"))
                        .comment(
                                "Ultimate strike on every target left in the open (before armour)."
                                        + " 47.75 = about 10 health (5 hearts) through a full"
                                        + " Protection IV netherite set; less armour = more")
                        .defineInRange("ultimateDamage", 47.75, 0.0, 1000.0);
        common.pop();
        COMMON_SPEC = common.build();
    }

    private static String key(String path) {
        return EygarsElderGuardian.MODID + ".configuration." + path;
    }

    public static double d(ModConfigSpec.DoubleValue v, double def) {
        // The config is not loaded yet during the first ticks of a world, use the default until
        // then.
        return COMMON_SPEC.isLoaded() ? v.get() : def;
    }

    public static int i(ModConfigSpec.IntValue v, int def) {
        return COMMON_SPEC.isLoaded() ? v.get() : def;
    }

    public static boolean b(ModConfigSpec.BooleanValue v, boolean def) {
        return COMMON_SPEC.isLoaded() ? v.get() : def;
    }
}
