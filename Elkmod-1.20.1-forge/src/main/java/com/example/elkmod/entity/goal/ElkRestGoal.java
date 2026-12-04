package com.example.elkmod.entity.goal;

import com.example.elkmod.entity.ElkEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

// Every once in a while an elk with nothing to do lies down for a rest, then gets back up.
public class ElkRestGoal extends Goal {
    private static final double START_DISTANCE = 7.0;   // won't lie down with a player this close
    private static final double WAKE_DISTANCE = 4.5;    // gets up if a player walks this close

    private final ElkEntity elk;
    private int restTicks;
    private int nextRestTick = 400;

    public ElkRestGoal(ElkEntity elk) {
        this.elk = elk;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (elk.tickCount < nextRestTick) return false;
        // Checked every other tick, so this works out to about once a minute on average.
        if (elk.getRandom().nextInt(reducedTickDelay(1200)) != 0) return false;
        return calm() && elk.level().getNearestPlayer(elk, START_DISTANCE) == null;
    }

    @Override
    public boolean canContinueToUse() {
        return restTicks > 0 && calm() && elk.level().getNearestPlayer(elk, WAKE_DISTANCE) == null;
    }

    // Nothing is going on: on the ground, dry, unhurt, not fighting, mating or being lured.
    private boolean calm() {
        return elk.onGround() && !elk.isInWaterOrBubble() && !elk.isPassenger()
                && elk.getTarget() == null && elk.getLastHurtByMob() == null && elk.hurtTime == 0
                && !elk.isInLove() && elk.getDuelOpponent() == null && elk.getLuredTicks() == 0;
    }

    @Override
    public void start() {
        elk.getNavigation().stop();
        elk.setLying(true);
        restTicks = 600 + elk.getRandom().nextInt(1200);   // 30 to 90 seconds
    }

    @Override
    public void tick() {
        restTicks--;
        elk.getNavigation().stop();
    }

    @Override
    public void stop() {
        elk.setLying(false);
        nextRestTick = elk.tickCount + 1200 + elk.getRandom().nextInt(1200);
    }
}
