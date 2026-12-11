package com.example.elkmod.entity.goal;

import com.example.elkmod.entity.ElkEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import java.util.EnumSet;

public class FleeWithHerdGoal extends Goal {
    private final ElkEntity elk;
    private final double speed;
    private Vec3 fleeTo;

    public FleeWithHerdGoal(ElkEntity elk, double speed) {
        this.elk = elk;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        boolean matureBull = elk.isBull() && elk.getAgeYears() >= 3;
        if (matureBull && elk.getDuelOpponent() != null) return false;   // bulls in a duel keep fighting
        // The herd bull stands his ground while he is healthy; once he is below half health he runs too.
        if (matureBull && elk.isAlpha() && elk.getHealth() >= elk.getMaxHealth() * 0.5f) return false;
        LivingEntity threat = elk.getLastHurtByMob();
        if (threat == null || elk.tickCount - elk.getLastHurtByMobTimestamp() > 200) return false;
        if (matureBull && threat instanceof ElkEntity) return false;      // fights between bulls are not a reason to flee
        fleeTo = DefaultRandomPos.getPosAway(elk, 24, 8, threat.position());
        return fleeTo != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !elk.getNavigation().isDone();
    }

    @Override
    public void start() {
        elk.setTarget(null);   // a bull that runs stops charging
        elk.getNavigation().moveTo(fleeTo.x, fleeTo.y, fleeTo.z, speed);
    }
}
