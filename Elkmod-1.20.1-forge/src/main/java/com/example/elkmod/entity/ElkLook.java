package com.example.elkmod.entity;

import net.minecraft.util.Mth;

// Turns genes and age into what you actually see. Used by the elk and by the trophy mount,
// which is why a trophy's antlers match the elk it came from.
public class ElkLook {
    /** Antlers are twice as long as before. Change this one number to tune it. */
    public static final float ANTLER_LENGTH_MULTIPLIER = 1.0f;

    /** Palmation and drop tines only show on mature racks (4+ points per side). */
    private static final int MATURE_POINTS = 4;

    public final boolean bull;
    public final int points, tinesLeft, tinesRight, coat;
    public final float antlerScale, bodyScale, tintR, tintG, tintB;
    /** Overall antler size used by the model: antlerScale times the length multiplier. */
    public final float lengthScale;
    /** 0 = no palmation, otherwise how wide the palm is. */
    public final float palmation;
    /** 0 = no drop tine on that side, otherwise how long it is. */
    public final float dropTineLeft, dropTineRight;
    /** Fixed per-elk seed that drives the rack's shape (width, sweep, curl, thickness, tine lengths). */
    public final int variation;

    private ElkLook(boolean bull, int points, int tl, int tr, int coat,
                    float antlerScale, float lengthScale, float palmation,
                    float dropTineLeft, float dropTineRight,
                    float bodyScale, float r, float g, float b, int variation) {
        this.bull = bull; this.points = points; this.tinesLeft = tl; this.tinesRight = tr;
        this.coat = coat; this.antlerScale = antlerScale; this.lengthScale = lengthScale;
        this.palmation = palmation; this.dropTineLeft = dropTineLeft; this.dropTineRight = dropTineRight;
        this.bodyScale = bodyScale;
        this.tintR = r; this.tintG = g; this.tintB = b;
        this.variation = variation;
    }

    // Deterministic 0..1 roll for (seed, salt), so each elk always gets the same result.
    private static float roll(int seed, int salt) {
        long x = (seed & 0xffffffffL) ^ (salt * 0x9E3779B97F4A7C15L);
        x ^= x >>> 33; x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33; x *= 0xc4ceb9fe1a85ec53L;
        x ^= x >>> 33;
        return (float) ((x >>> 11) / (double) (1L << 53));
    }

    public static float ageScale(int age) {
        return 0.55f + 0.45f * Math.min(age, ElkEntity.MAX_AGE) / ElkEntity.MAX_AGE;
    }

    // Points per side. The final size comes from the bull's genetic potential (low 4, medium 6,
    // high 7-9, ultra 10-11) and it grows toward that over the years, reaching it at full maturity (6+).
    public static int antlerPoints(ElkGenes g, int age, boolean bull) {
        if (!bull || age < 1) return 0;
        int full = g.finalPoints();
        if (age == 1) return 1;                       // spike
        float frac = age == 2 ? 0.5f : age == 3 ? 0.7f : age == 4 ? 0.85f : age == 5 ? 0.95f : 1f;
        return Mth.clamp(Math.round(full * frac), 1, full);
    }

    public static ElkLook of(ElkGenes g, int age, boolean bull, int seed) {
        int pts = antlerPoints(g, age, bull);
        int left = Math.max(0, pts - 1);
        int right = left;
        int diff = Math.round((1f - g.symmetryValue()) * 3f);   // lopsided racks
        boolean rightSmaller = (seed & 1) == 0;
        if (rightSmaller) right = Math.max(0, right - diff); else left = Math.max(0, left - diff);
        float growth = 0.5f + 0.5f * Math.min(1f, age / 8f);
        float antlerScale = growth * (g.mass() + g.length()) / 2f;
        float lengthScale = antlerScale * ANTLER_LENGTH_MULTIPLIER;   // antlers sized down from the old 2.0x

        boolean mature = bull && pts >= MATURE_POINTS;
        // Palm and drop tines come straight from the genes (ElkGenes sets how common they are),
        // so they are inherited when elk breed.
        float palm = mature ? g.palmationValue() : 0f;
        float drop = mature ? g.dropTineValue() : 0f;
        boolean hasDrop = drop > 0f;
        // On a lopsided rack the drop tine is only on the fuller side.
        float dropL = drop, dropR = drop;
        if (diff > 0) {
            if (rightSmaller) dropR = 0f; else dropL = 0f;
        } else if (hasDrop && roll(seed, 303) < 0.35f) {
            // Symmetric racks sometimes still have a drop tine on one side only.
            if (roll(seed, 404) < 0.5f) dropR = 0f; else dropL = 0f;
        }

        float c = g.color();
        return new ElkLook(bull, pts, left, right, g.visibleCoat(), antlerScale, lengthScale, palm,
                dropL, dropR,
                ageScale(age) * g.size() * (bull ? 1.12f : 1f),
                1f - 0.45f * c, 1f - 0.55f * c, 1f - 0.65f * c,
                seed);
    }
}
