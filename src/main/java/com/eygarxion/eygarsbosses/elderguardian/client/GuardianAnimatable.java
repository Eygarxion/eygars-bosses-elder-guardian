package com.eygarxion.eygarsbosses.elderguardian.client;

import com.eygarxion.eygarsbosses.elderguardian.boss.GuardianBody;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.ElderGuardian;
import software.bernie.geckolib.animatable.GeoReplacedEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * ONE controller plays every clip of the Elder Guardian (swimming, treading water, every attack): whenever the clip
 * changes GeckoLib blends from the pose on screen into the new one, so an attack never ends by jumping to the first
 * frame of the swim stroke. Action clips hold their last frame until the server moves on.
 */
public final class GuardianAnimatable implements GeoReplacedEntity {
    public static final GuardianAnimatable INSTANCE = new GuardianAnimatable();
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    static final String P = "animation.elder_guardian.";
    private final Map<String, RawAnimation> raw = new HashMap<>();
    private final Int2IntOpenHashMap last = new Int2IntOpenHashMap();

    private GuardianAnimatable() {}

    @Override public EntityType<?> getReplacingEntityType() { return EntityType.ELDER_GUARDIAN; }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar c) {
        c.add(new SmoothController<>(this, "move", 8, this::main));
    }

    private RawAnimation anim(int clip) {
        String n = GuardianBody.clipName(clip);
        return raw.computeIfAbsent(n, k -> {
            boolean loop = k.equals("swim") || k.equals("hover") || k.equals("dash_lance") || k.equals("beam_fire") || k.equals("ult_hold");
            return loop ? RawAnimation.begin().thenLoop(P + k) : RawAnimation.begin().thenPlayAndHold(P + k);
        });
    }

    private PlayState main(AnimationState<GuardianAnimatable> s) {
        Entity e = s.getData(DataTickets.ENTITY);
        if (!(e instanceof ElderGuardian g)) return PlayState.STOP;
        int clip = GuardianBody.clip(g);
        int packed = clip >= 0 && clip < 100 ? g.getEntityData().get(com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData.ACTION) : clip;
        if (last.getOrDefault(g.getId(), Integer.MIN_VALUE) != packed) {
            int prev = last.getOrDefault(g.getId(), Integer.MIN_VALUE);
            last.put(g.getId(), packed);
            // swimming <-> treading water: a long, soft blend; into an attack: quick; out of an attack: medium
            int len = clip >= 100 && (prev >= 100 || prev == Integer.MIN_VALUE) ? 8 : clip >= 100 ? 6 : 4;
            s.getController().transitionLength(len);
            s.getController().forceAnimationReset();
        }
        s.getController().setAnimationSpeed(clip == 100 + com.eygarxion.eygarsbosses.elderguardian.boss.GuardianData.SWIM ? GuardianBody.swimSpeed(g) : 1.0);
        return s.setAndContinue(anim(clip));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
