package com.example.elkmod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

public class ElkGenes {
    // Palmation and drop tines show if EITHER allele carries them, so the chance per allele is
    // lower than the chance per elk: 1 - (1 - p)^2 = target. These give about 30% and 50% of elk.
    public static final float PALMATION_ALLELE_CHANCE = 0.1633f;   // ~30% of elk are palmated
    public static final float DROP_TINE_ALLELE_CHANCE = 0.2929f;   // ~50% of elk have drop tines

    // Antler genetic potential (how big the rack gets at full maturity) and how common each tier is.
    //   0 low    = 4x4          25%
    //   1 medium = 6x6          50%
    //   2 high   = 7x7 to 9x9   20%
    //   3 ultra  = 10x10+        5%
    public static final float LOW_CHANCE = 0.25f, MEDIUM_CHANCE = 0.50f, HIGH_CHANCE = 0.20f; // ultra = the rest (5%)

    // Each gene stores two alleles, one from each parent.
    public int[] potential = new int[2];       // antler potential tier per allele, see above
    public float[] antlerMass = new float[2];
    public float[] antlerLength = new float[2];
    public int[] tineBonus = new int[2];
    public float[] symmetry = new float[2];
    public float[] palmation = new float[2];
    public float[] dropTine = new float[2];     // 0 = none, otherwise how long the drop tine is
    public float[] antlerColor = new float[2];
    public int[] coat = new int[2];       // 0 tan, 1 gray, 2 dark brown, 3 blonde (recessive)
    public float[] bodySize = new float[2];

    public static ElkGenes random(RandomSource r) {
        ElkGenes g = new ElkGenes();
        // A wild elk rolls its tier once, so exactly 25/50/20/5 percent show each tier.
        float roll = r.nextFloat();
        int tier = roll < LOW_CHANCE ? 0
                : roll < LOW_CHANCE + MEDIUM_CHANCE ? 1
                : roll < LOW_CHANCE + MEDIUM_CHANCE + HIGH_CHANCE ? 2 : 3;
        for (int i = 0; i < 2; i++) {
            g.potential[i] = tier;
            g.antlerMass[i] = 0.7f + r.nextFloat() * 0.7f;
            g.antlerLength[i] = 0.7f + r.nextFloat() * 0.7f;
            g.tineBonus[i] = r.nextInt(4) - 1;
            g.symmetry[i] = 0.5f + r.nextFloat() * 0.5f;
            g.palmation[i] = r.nextFloat() < PALMATION_ALLELE_CHANCE ? 0.6f + r.nextFloat() * 0.4f : 0f;
            g.dropTine[i] = r.nextFloat() < DROP_TINE_ALLELE_CHANCE ? 0.5f + r.nextFloat() * 0.5f : 0f;
            g.antlerColor[i] = r.nextFloat();
            g.coat[i] = r.nextFloat() < 0.04f ? 3 : r.nextInt(3);
            g.bodySize[i] = 0.95f + r.nextFloat() * 0.1f;
        }
        return g;
    }

    // Better alleles are a bit more likely to be passed on, so a strong bull tends to sire sons
    // that are as strong as he is (or stronger) instead of always regressing toward average.
    private static final float BEST_ALLELE_CHANCE = 0.7f;

    private static float best(float[] a, RandomSource r) {
        float hi = Math.max(a[0], a[1]), lo = Math.min(a[0], a[1]);
        return r.nextFloat() < BEST_ALLELE_CHANCE ? hi : lo;
    }

    private static int best(int[] a, RandomSource r) {
        int hi = Math.max(a[0], a[1]), lo = Math.min(a[0], a[1]);
        return r.nextFloat() < BEST_ALLELE_CHANCE ? hi : lo;
    }

    // Child gets one allele from each parent, with a small mutation chance.
    public static ElkGenes breed(ElkGenes a, ElkGenes b, RandomSource r) {
        ElkGenes c = new ElkGenes();
        c.antlerMass[0] = mutate(best(a.antlerMass, r), r, 0.7f, 1.4f);
        c.antlerMass[1] = mutate(best(b.antlerMass, r), r, 0.7f, 1.4f);
        c.antlerLength[0] = mutate(best(a.antlerLength, r), r, 0.7f, 1.4f);
        c.antlerLength[1] = mutate(best(b.antlerLength, r), r, 0.7f, 1.4f);
        c.potential[0] = mutateTier(best(a.potential, r), r);
        c.potential[1] = mutateTier(best(b.potential, r), r);
        c.tineBonus[0] = best(a.tineBonus, r);
        c.tineBonus[1] = best(b.tineBonus, r);
        if (r.nextFloat() < 0.03f) c.tineBonus[r.nextInt(2)] += 1; // rare mutation
        c.symmetry[0] = mutate(best(a.symmetry, r), r, 0f, 1f);
        c.symmetry[1] = mutate(best(b.symmetry, r), r, 0f, 1f);
        c.palmation[0] = a.palmation[r.nextInt(2)];
        c.palmation[1] = b.palmation[r.nextInt(2)];
        c.dropTine[0] = a.dropTine[r.nextInt(2)];
        c.dropTine[1] = b.dropTine[r.nextInt(2)];
        c.antlerColor[0] = mutate(a.antlerColor[r.nextInt(2)], r, 0f, 1f);
        c.antlerColor[1] = mutate(b.antlerColor[r.nextInt(2)], r, 0f, 1f);
        c.coat[0] = a.coat[r.nextInt(2)];
        c.coat[1] = b.coat[r.nextInt(2)];
        c.bodySize[0] = mutate(best(a.bodySize, r), r, 0.9f, 1.1f);
        c.bodySize[1] = mutate(best(b.bodySize, r), r, 0.9f, 1.1f);
        return c;
    }

    // Small chance for a calf to land one tier above or below what it inherited.
    private static int mutateTier(int t, RandomSource r) {
        if (r.nextFloat() < 0.05f) t += r.nextBoolean() ? 1 : -1;
        return Math.max(0, Math.min(3, t));
    }

    private static float mutate(float v, RandomSource r, float min, float max) {
        if (r.nextFloat() < 0.08f) v += (r.nextFloat() - 0.5f) * 0.2f;
        return Math.max(min, Math.min(max, v));
    }

    // Expressed (visible) values: average the two alleles.
    // Expressed antler potential tier: average of the two alleles.
    public int potential() { return (potential[0] + potential[1] + 1) / 2; }   // rounds up: high x medium = high

    // Points per side at full maturity: low 4, medium 6, high 7-9, ultra 10-11.
    // tineBonus decides where inside the high / ultra tiers a bull lands.
    public int finalPoints() {
        switch (potential()) {
            case 0: return 4;
            case 1: return 6;
            case 2: return Math.max(7, Math.min(9, 8 + tines()));
            default: return tines() >= 1 ? 11 : 10;
        }
    }

    public String potentialName() {
        switch (potential()) {
            case 0: return "Low";
            case 1: return "Medium";
            case 2: return "High";
            default: return "Ultra";
        }
    }

    public float mass() { return (antlerMass[0] + antlerMass[1]) / 2f; }
    public float length() { return (antlerLength[0] + antlerLength[1]) / 2f; }
    public int tines() { return Math.round((tineBonus[0] + tineBonus[1]) / 2f); }
    public float symmetryValue() { return (symmetry[0] + symmetry[1]) / 2f; }
    public float palmationValue() { return Math.max(palmation[0], palmation[1]); }
    public float dropTineValue() { return Math.max(dropTine[0], dropTine[1]); }
    public boolean hasPalmation() { return palmationValue() > 0f; }
    public boolean hasDropTines() { return dropTineValue() > 0f; }
    public float color() { return (antlerColor[0] + antlerColor[1]) / 2f; }
    public float size() { return (bodySize[0] + bodySize[1]) / 2f; }

    // Used by the spyglass: higher means better antler genetics.
    public float antlerRating() { return (mass() + length()) / 2f + potential() * 0.15f + tines() * 0.04f; }

    // Blonde only shows when both alleles are blonde; otherwise the darker one wins.
    public int visibleCoat() {
        if (coat[0] == 3 && coat[1] == 3) return 3;
        if (coat[0] == 3) return coat[1];
        if (coat[1] == 3) return coat[0];
        return Math.max(coat[0], coat[1]) == 2 ? 2 : Math.min(coat[0], coat[1]);
    }

    public void save(CompoundTag t) {
        for (int i = 0; i < 2; i++) {
            t.putFloat("Mass" + i, antlerMass[i]);
            t.putFloat("Length" + i, antlerLength[i]);
            t.putInt("Tine" + i, tineBonus[i]);
            t.putInt("Pot" + i, potential[i]);
            t.putFloat("Sym" + i, symmetry[i]);
            t.putFloat("Palm" + i, palmation[i]);
            t.putFloat("Drop" + i, dropTine[i]);
            t.putFloat("AColor" + i, antlerColor[i]);
            t.putInt("Coat" + i, coat[i]);
            t.putFloat("Size" + i, bodySize[i]);
        }
    }

    // Elk saved before drop tines existed load with none (missing floats read as 0).
    public static ElkGenes load(CompoundTag t) {
        ElkGenes g = new ElkGenes();
        for (int i = 0; i < 2; i++) {
            g.antlerMass[i] = t.getFloat("Mass" + i);
            g.antlerLength[i] = t.getFloat("Length" + i);
            g.tineBonus[i] = t.getInt("Tine" + i);
            // Elk saved before potential existed count as medium (6x6).
            g.potential[i] = t.contains("Pot" + i) ? t.getInt("Pot" + i) : 1;
            g.symmetry[i] = t.getFloat("Sym" + i);
            g.palmation[i] = t.getFloat("Palm" + i);
            g.dropTine[i] = t.getFloat("Drop" + i);
            g.antlerColor[i] = t.getFloat("AColor" + i);
            g.coat[i] = t.getInt("Coat" + i);
            g.bodySize[i] = t.getFloat("Size" + i);
        }
        return g;
    }
}
