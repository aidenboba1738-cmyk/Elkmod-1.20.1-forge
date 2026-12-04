package com.example.elkmod.entity.goal;

import com.example.elkmod.entity.ElkEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/** Calves stay close to their mother, hurrying to catch up if they fall behind. */
public class CalfFollowMotherGoal extends Goal {
    private final ElkEntity calf;
    private final double speed;
    private ElkEntity mother;
    private int recalcDelay;

    public CalfFollowMotherGoal(ElkEntity calf, double speed) {
        this.calf = calf;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!calf.isCalf()) return false;
        // Only look for mom every half second, and only act once the calf has drifted off.
        if ((calf.tickCount + calf.getId()) % 10 != 0) return false;
        ElkEntity m = calf.findMother();
        if (m == null || calf.distanceToSqr(m) < 16.0) return false;   // within 4 blocks is fine
        this.mother = m;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return calf.isCalf() && mother != null && mother.isAlive()
                && calf.distanceToSqr(mother) > 6.25;                   // stop once about 2.5 blocks away
    }

    @Override
    public void start() {
        this.recalcDelay = 0;
    }

    @Override
    public void stop() {
        this.mother = null;
        calf.getNavigation().stop();
    }

    @Override
    public void tick() {
        calf.getLookControl().setLookAt(mother, 10.0f, calf.getMaxHeadXRot());
        if (--recalcDelay <= 0) {
            recalcDelay = this.adjustedTickDelay(10);
            // Run if mom is far ahead, walk if close.
            double s = calf.distanceToSqr(mother) > 144.0 ? speed * 1.4 : speed;
            calf.getNavigation().moveTo(mother, s);
        }
    }
}
