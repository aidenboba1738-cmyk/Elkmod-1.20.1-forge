package com.example.elkmod.entity.goal;

import com.example.elkmod.entity.ElkEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import java.util.EnumSet;

// A leashed elk walks along with the player holding the lead instead of standing there until the
// rope pulls it. It keeps a little distance, and speeds up to catch up if it falls behind.
public class LeadGoal extends Goal {
    private final ElkEntity elk;
    private final double speed;
    private int recalc;

    public LeadGoal(ElkEntity elk, double speed) {
        this.elk = elk;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private Player holder() {
        Entity e = elk.getLeashHolder();
        return e instanceof Player p ? p : null;
    }

    @Override
    public boolean canUse() {
        Player p = holder();
        return elk.isLeashed() && p != null && elk.distanceToSqr(p) > 9.0;   // farther than 3 blocks
    }

    @Override
    public boolean canContinueToUse() {
        Player p = holder();
        return elk.isLeashed() && p != null && elk.distanceToSqr(p) > 4.0;    // stop about 2 blocks away
    }

    @Override
    public void start() { recalc = 0; }

    @Override
    public void stop() { elk.getNavigation().stop(); }

    @Override
    public void tick() {
        Player p = holder();
        if (p == null) return;
        elk.getLookControl().setLookAt(p, 30.0f, 30.0f);
        if (--recalc <= 0) {
            recalc = 8;
            double catchUp = elk.distanceToSqr(p) > 64.0 ? 1.4 : 1.0;   // beyond 8 blocks: hurry
            elk.getNavigation().moveTo(p, speed * catchUp);
        }
    }
}
