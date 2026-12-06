package com.example.elkmod.client;

import com.example.elkmod.ElkMod;
import com.example.elkmod.entity.ElkEntity;
import com.example.elkmod.entity.ElkLook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

// Bulky vanilla-style bull elk: deep chest, thick dark neck with a throat mane, blocky head,
// sturdy legs. Features a refined trophy-grade bull elk rack with balanced forward arch and open spread.
// Texture sheet is 128x64 (see elk_*.png).
public class ElkModel extends EntityModel<ElkEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ElkMod.MOD_ID, "elk"), "main");

    private final ModelPart root, head, legFL, legFR, legBL, legBR, antlerL, antlerR;
    private final ModelPart body, tail;
    // Lower legs (knee joints): front left, front right, back left, back right.
    private final ModelPart[] lowers = new ModelPart[4];
    // Tine slots 0-9: brow, bez, trez, royal, sword, then the crown points (slots 7-9 only on 9+ point racks).
    private final ModelPart[] tinesL = new ModelPart[10];
    private final ModelPart[] tinesR = new ModelPart[10];
    // Main beam segments b..b_4 per side, so each bull's rack shape can be varied at render time.
    private final ModelPart[] beamsL = new ModelPart[5];
    private final ModelPart[] beamsR = new ModelPart[5];
    // Gene extras: the palm sits on the rear beam (tine slot 3), the drop tine hangs off the main beam.
    private final ModelPart palmL, palmR, dropL, dropR;
    private ElkLook look;

    public ElkModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.legFL = root.getChild("leg_fl");
        this.legFR = root.getChild("leg_fr");
        this.legBL = root.getChild("leg_bl");
        this.legBR = root.getChild("leg_br");
        this.body = root.getChild("body");
        this.tail = root.getChild("tail");
        this.lowers[0] = legFL.getChild("lower");
        this.lowers[1] = legFR.getChild("lower");
        this.lowers[2] = legBL.getChild("lower");
        this.lowers[3] = legBR.getChild("lower");
        this.antlerL = head.getChild("antler_l");
        this.antlerR = head.getChild("antler_r");
        bind(antlerL, tinesL, beamsL);
        bind(antlerR, tinesR, beamsR);
        this.palmL = tinesL[3].getChild("palm");
        this.palmR = tinesR[3].getChild("palm");
        this.dropL = antlerL.getChild("b").getChild("b_1").getChild("b_2").getChild("drop");
        this.dropR = antlerR.getChild("b").getChild("b_1").getChild("b_2").getChild("drop");
    }

    // Finds each tine slot in the antler's part tree.
    private static void bind(ModelPart antler, ModelPart[] tines, ModelPart[] beams) {
        ModelPart b0 = antler.getChild("b");
        ModelPart b1 = b0.getChild("b_1");
        ModelPart b2 = b1.getChild("b_2");
        ModelPart b3 = b2.getChild("b_3");
        ModelPart b4 = b3.getChild("b_4");
        beams[0] = b0; beams[1] = b1; beams[2] = b2; beams[3] = b3; beams[4] = b4;
        tines[0] = b0.getChild("tine_0");
        tines[1] = b1.getChild("tine_1");
        tines[2] = b2.getChild("tine_2");
        tines[3] = b3.getChild("tine_3");
        tines[4] = b4.getChild("tine_4");
        tines[5] = b4.getChild("tine_5");
        tines[6] = b4.getChild("tine_6");
        tines[7] = b3.getChild("tine_7");
        tines[8] = b4.getChild("tine_8");
        tines[9] = b4.getChild("tine_9");
    }

    // segs = {length, thickness, bendX, bendY, bendZ}; bendY and bendZ are mirrored by side (+1 left, -1 right).
    private static PartDefinition[] limb(PartDefinition parent, String name, PartPose first, float[][] segs, float side) {
        PartDefinition[] out = new PartDefinition[segs.length];
        PartDefinition prev = null;
        for (int i = 0; i < segs.length; i++) {
            float len = segs[i][0], t = segs[i][1];
            PartPose pose = i == 0 ? first
                    : PartPose.offsetAndRotation(0f, -segs[i - 1][0], 0f,
                            segs[i][2], segs[i][3] * side, segs[i][4] * side);
            PartDefinition p = i == 0 ? parent : prev;
            CubeListBuilder box = CubeListBuilder.create()
                    .texOffs(32, 36).addBox(-t / 2f, -len, -t / 2f, t, len, t);
            prev = p.addOrReplaceChild(i == 0 ? name : name + "_" + i, box, pose);
            out[i] = prev;
        }
        return out;
    }

    private static PartPose at(float x, float y, float z, float rx, float ry, float rz) {
        return PartPose.offsetAndRotation(x, y, z, rx, ry, rz);
    }

    // n segments adding up to `total` length, tapering from t0 to t1, bending by (bx, by, bz) per joint.
    private static float[][] chain(int n, float total, float t0, float t1, float bx, float by, float bz) {
        float[][] out = new float[n][];
        for (int i = 0; i < n; i++) {
            float f = n > 1 ? (float) i / (n - 1) : 0f;
            out[i] = new float[]{
                    total / n,
                    (t0 + (t1 - t0) * f) * 0.95f * (1f - 0.25f * f),   // tines taper to a sharp tip
                    
                    i == 0 ? 0f : bx,
                    i == 0 ? 0f : by,
                    i == 0 ? 0f : bz
            };
        }
        return out;
    }

    private static float[][] chain(int n, float total, float t0, float t1, float bx) {
        return chain(n, total, t0, t1, bx, 0f, 0f);
    }

    private static void addAntler(PartDefinition head, String name, float s) {
        // Base sits ON the skull (head top is y=-3, back of skull is z=0), not floating above it.
        PartDefinition a = head.addOrReplaceChild(name, CubeListBuilder.create(),
                PartPose.offset(2.1f * s, -2.7f, -1.0f));

        // Main beam: rises, sweeps back, then the tips curve back UP and slightly inward (lyre shape).
        // segs = {length, thickness, bendX, bendY, bendZ}
        //   bendX negative = sweep backward, bendZ positive = outward, negative = inward.
        float[][] beamSegs = new float[][]{
                {4.5f, 2.4f,  0.00f, 0.00f,  0.00f}, // b   (heavy base)
                {5.0f, 2.0f, -0.22f, 0.00f,  0.12f}, // b_1 flares out a little
                {5.2f, 1.7f, -0.20f, 0.00f,  0.00f}, // b_2 straight back sweep
                {5.0f, 1.4f, -0.05f, 0.00f, -0.28f}, // b_3 starts curving inward/up
                {4.6f, 0.8f,  0.15f, 0.00f, -0.36f}  // b_4 crown tip points up
        };
        // Base pose: -0.60 leans the beam back (head is pitched down 0.45, which this cancels),
        // 0.55 is the outward spread. Raise 0.55 for a wider rack, lower it for a narrower one.
        PartDefinition[] b = limb(a, "b", at(0f, 0f, 0f, -0.75f, 0f, 0.55f * s), beamSegs, s);

        // Burr / coronet ring at the skull base (sits inside the head width now)
        b[0].addOrReplaceChild("burr", CubeListBuilder.create()
                .texOffs(32, 36).addBox(-1.4f, -1.0f, -1.4f, 2.8f, 1.0f, 2.8f)
                .texOffs(32, 36).addBox(-1.8f, -0.5f, -1.8f, 3.6f, 0.5f, 3.6f), PartPose.ZERO);   // burr + wider coronet ring

        // 0: Brow tine — low, forward over the face, curving up
        limb(b[0], "tine_0", at(0f, -1.2f, -0.7f, 1.30f, -0.05f * s, 0.00f * s),
                chain(3, 8.0f, 1.35f, 0.70f, -0.40f, 0.05f, -0.06f), s);

        // 1: Bez tine — parallel above the brow
        limb(b[1], "tine_1", at(0f, -0.6f, -0.5f, 1.12f, -0.05f * s, 0.10f * s),
                chain(3, 9.0f, 1.30f, 0.70f, -0.30f, 0.04f, -0.08f), s);

        // 2: Trez tine — forward and up from the middle beam
        limb(b[2], "tine_2", at(0f, -0.5f, -0.4f, 1.07f, -0.05f * s, 0.20f * s),
                chain(3, 9.0f, 1.20f, 0.65f, -0.22f, 0.00f, -0.12f), s);

        // 3: Royal (4th) tine
        PartDefinition t3 = limb(b[3], "tine_3", at(0f, -0.4f, -0.2f, 0.87f, 0.05f * s, 0.35f * s),
                chain(3, 11.0f, 1.35f, 0.70f, -0.26f, 0.00f, -0.10f), s)[0];

        // 4: Sword (5th) tine
        limb(b[4], "tine_4", at(0f, -0.3f, 0f, 0.57f, 0.08f * s, 0.30f * s),
                chain(2, 9.0f, 1.10f, 0.60f, -0.18f), s);

        // 5 & 6: Crown points
        limb(b[4], "tine_5", at(0f, -1.5f, 0f, 0.42f, 0.12f * s, 0.26f * s),
                chain(2, 5.2f, 1.00f, 0.55f, -0.24f), s);
        limb(b[4], "tine_6", at(0f, -3.0f, 0f, 0.27f, -0.10f * s, -0.26f * s),
                chain(2, 4.5f, 0.90f, 0.50f, -0.20f), s);

        // 7-9: extra crown points that only grow on the biggest racks (9x9 and up)
        limb(b[3], "tine_7", at(0f, -3.2f, 0.2f, 0.25f, 0.10f * s, 0.55f * s),
                chain(2, 6.5f, 1.00f, 0.50f, -0.22f), s);
        limb(b[4], "tine_8", at(0f, -2.2f, 0f, 0.10f, 0f, -0.50f * s),
                chain(2, 5.0f, 0.95f, 0.50f, -0.18f), s);
        limb(b[4], "tine_9", at(0f, -4.0f, 0f, -0.35f, -0.10f * s, 0.40f * s),
                chain(2, 4.2f, 0.85f, 0.45f, -0.15f), s);

        // Palm on the royal tine
        t3.addOrReplaceChild("palm", CubeListBuilder.create()
                        .texOffs(32, 36).addBox(-1.8f, -3.8f, -0.6f, 3.6f, 3.8f, 1.2f)
                        .texOffs(32, 36).addBox(-2.5f, -6.0f, -0.5f, 5.0f, 2.4f, 1.0f)
                        .texOffs(32, 36).addBox(-2.2f, -7.4f, -0.4f, 1.1f, 1.5f, 0.8f)
                        .texOffs(32, 36).addBox(-0.5f, -7.8f, -0.4f, 1.0f, 2.0f, 0.8f)
                        .texOffs(32, 36).addBox(1.2f, -7.2f, -0.4f, 1.1f, 1.4f, 0.8f),
                PartPose.offset(0f, -1.2f, 0f));

        // Drop tine
        // Hangs down from the middle of the beam, well clear of the face.
        limb(b[2], "drop", at(0f, -2.0f, -0.4f, 3.00f, 0f, 0.15f * s),
                chain(2, 6.0f, 1.20f, 0.60f, -0.18f), s);
    }

    private static void addLeg(PartDefinition root, String name, float x, float y, float z) {
        PartDefinition upper = root.addOrReplaceChild(name, CubeListBuilder.create()
                .texOffs(0, 36).addBox(-2f, 0f, -2f, 4f, 7f, 4f), PartPose.offset(x, y, z));
        upper.addOrReplaceChild("lower", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-1.5f, 0f, -1.5f, 3f, 6f, 3f)
                .texOffs(0, 56).addBox(-2f, 6f, -2f, 4f, 1f, 4f), PartPose.offset(0f, 7f, 0f));
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Deep chest and brisket, raised shoulder hump, tucked-up waist, rounded rump.
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6f, -6f, -12f, 12f, 12f, 13f)      // front barrel
                        .texOffs(0, 0).addBox(-4f, -8f, -11f, 8f, 2.5f, 7f)       // shoulder hump (withers)
                        .texOffs(0, 0).addBox(-4.5f, 5.8f, -11f, 9f, 1.7f, 8f)    // deep brisket
                        .texOffs(50, 0).addBox(-5f, -5.5f, 1f, 10f, 10f, 9f)      // tucked-up rear
                        .texOffs(50, 0).addBox(-5.3f, -5.8f, 6f, 10.6f, 3f, 4f),  // hips / rump
                PartPose.offset(0f, 4f, 1f));

        // Thick neck with a dark throat mane hanging off the front.
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-3.5f, -13f, -3.5f, 7f, 13f, 7f)
                        .texOffs(50, 20).addBox(-3f, -12f, -6.5f, 6f, 10f, 3f)
                        .texOffs(50, 20).addBox(-2.5f, -3f, -7f, 5f, 7f, 2f),     // mane hanging onto the chest
                PartPose.offsetAndRotation(0f, 0f, -10f, 0.5f, 0f, 0f));

        // Blocky head: cranium plus a deep muzzle.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(68, 20).addBox(-3f, -3f, -5f, 6f, 6f, 5f)
                        .texOffs(90, 20).addBox(-2f, -1f, -11f, 4f, 5f, 6f),
                PartPose.offsetAndRotation(0f, -11.4f, -16.2f, 0.45f, 0f, 0f));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(118, 0)
                .addBox(0f, -5f, -0.5f, 3f, 5f, 1f), PartPose.offsetAndRotation(2.5f, -2f, -2f, 0f, 0f, 0.7f));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(118, 6)
                .addBox(-3f, -5f, -0.5f, 3f, 5f, 1f), PartPose.offsetAndRotation(-2.5f, -2f, -2f, 0f, 0f, -0.7f));

        addAntler(head, "antler_l", 1f);
        addAntler(head, "antler_r", -1f);

        // Legs with knee joints: thick upper leg, slim lower leg with hoof.
        addLeg(root, "leg_fl", -3.5f, 10f, -9f);
        addLeg(root, "leg_fr", 3.5f, 10f, -9f);
        addLeg(root, "leg_bl", -3.5f, 10f, 9f);
        addLeg(root, "leg_br", 3.5f, 10f, 9f);

        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(110, 20)
                .addBox(-1.5f, 0f, 0f, 3f, 4f, 2f), PartPose.offsetAndRotation(0f, 0.5f, 11f, 0.4f, 0f, 0f));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(ElkEntity elk, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.look = elk.getLook();
        // 0 = standing, 1 = lying down: the body drops and all four legs fold in under the belly.
        float lay = elk.getLyingAmount(ageInTicks - elk.tickCount);
        root.y = 10f * lay;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = 0.45f + headPitch * Mth.DEG_TO_RAD;
        float s = Mth.cos(limbSwing * 0.6662f) * 1.2f * limbSwingAmount * (1f - lay);
        float fold = 1.45f * lay;
        float hock = 0.30f * (1f - lay);          // hind legs stand with a bent hock
        legFL.xRot = s + fold;
        legFR.xRot = -s + fold;
        legBR.xRot = s - fold - hock;
        legBL.xRot = -s - fold - hock;
        // Knees: lower legs fold back while the leg swings forward, and tuck under when lying.
        lowers[0].xRot = Math.max(0f, -s) * 0.9f + fold;
        lowers[1].xRot = Math.max(0f, s) * 0.9f + fold;
        lowers[2].xRot = 0.55f * (1f - lay) + Math.max(0f, s) * 0.8f - fold;
        lowers[3].xRot = 0.55f * (1f - lay) + Math.max(0f, -s) * 0.8f - fold;
        // Slow breathing and a swishing tail.
        body.yScale = 1f + 0.015f * Mth.sin(ageInTicks * 0.1f);
        tail.zRot = Mth.cos(limbSwing * 0.3331f) * 0.25f * limbSwingAmount + Mth.sin(ageInTicks * 0.08f) * 0.04f;
    }

    // ---- Per-bull variation -------------------------------------------------------------
    // Every bull gets its own rack shape, driven by ElkLook.variation (a fixed per-elk seed).
    // Left and right antlers share the overall shape but each side has its own small differences.

    private static long seedOf(ElkLook l) {
        // Stable per elk (does not change as it ages), and the same for its trophy mount.
        return mix(1125899906842597L, l.variation);
    }

    private static long mix(long h, double v) {
        return h * 31L + Double.doubleToLongBits(v);
    }

    // Deterministic 0..1 value for (seed, salt).
    private static float rnd(long seed, int salt) {
        long x = seed ^ (salt * 0x9E3779B97F4A7C15L);
        x ^= x >>> 33; x *= 0xff51afd7ed558ccdL;
        x ^= x >>> 33; x *= 0xc4ceb9fe1a85ec53L;
        x ^= x >>> 33;
        return (float) ((x >>> 11) / (double) (1L << 53));
    }

    private static float range(long seed, int salt, float min, float max) {
        return min + (max - min) * rnd(seed, salt);
    }

    // side: +1 left, -1 right. sideSalt: 100 for left, 200 for right.
    private static void vary(ModelPart[] beams, ModelPart[] tines, ModelPart drop, long seed, float side, int sideSalt) {
        for (ModelPart p : beams) p.resetPose();
        for (ModelPart p : tines) p.resetPose();

        // Each bull gets a rack "style" for a distinct overall look; random values add variety on top.
        int style = Math.min(5, (int) (rnd(seed, 50) * 6f));
        float sSpread = 0f, sSweep = 0f, sCurve = 0f, sThick = 1f, sHeight = 1f, sCrown = 0f;
        switch (style) {
            case 1: sSpread = 0.30f; sSweep = 0.05f; break;                      // wide-spreading
            case 2: sSpread = -0.28f; sSweep = -0.10f; sHeight = 1.18f; break;   // tall and upright
            case 3: sSweep = 0.30f; sThick = 1.12f; break;                       // heavy, swept back
            case 4: sCurve = -0.25f; sCrown = -0.25f; break;                     // hooked, tips curl inward
            case 5: sSpread = 0.15f; sCrown = 0.35f; sHeight = 0.9f; break;      // open, splayed crown
            default: break;                                                      // typical rack
        }

        // Shared by both antlers
        float spread = sSpread + range(seed, 1, -0.15f, 0.18f);   // narrow <-> wide
        float sweep  = sSweep  + range(seed, 2, -0.08f, 0.14f);   // upright <-> swept back
        float curve  = sCurve  + range(seed, 3, -0.15f, 0.12f);   // tips curl inward <-> open
        float thick  = sThick  * range(seed, 4, 0.72f, 1.05f);    // spindly <-> heavy
        float lift   = range(seed, 5, -0.30f, 0.30f);             // forward-reaching tines <-> upswept
        float height = sHeight * range(seed, 6, 0.88f, 1.15f);    // short <-> tall rack
        float crown  = sCrown  + range(seed, 7, -0.15f, 0.15f);   // cupped <-> splayed crown points

        // Per-side differences
        float spreadJ = range(seed, sideSalt + 1, -0.07f, 0.07f);
        float sweepJ  = range(seed, sideSalt + 2, -0.07f, 0.07f);
        float curveJ  = range(seed, sideSalt + 3, -0.07f, 0.07f);
        float thickJ  = range(seed, sideSalt + 4, -0.06f, 0.06f);
        float kink    = range(seed, sideSalt + 5, -0.10f, 0.10f);
        float kink2   = range(seed, sideSalt + 6, -0.10f, 0.10f);
        float heightJ = range(seed, sideSalt + 7, -0.06f, 0.06f);

        beams[0].xRot -= sweep + sweepJ;
        beams[0].zRot += (spread + spreadJ) * side;
        beams[2].xRot -= kink;                                // slightly crooked beam
        beams[3].xRot -= kink2;
        beams[3].zRot += (curve + curveJ) * 0.6f * side;
        beams[4].zRot += (curve + curveJ) * 0.8f * side;
        beams[0].xScale = beams[0].zScale = thick + thickJ;   // thickness of the whole rack on this side
        beams[0].yScale = height + heightJ;                   // height of this antler

        // Drop tine: always hangs down and FORWARD/outward, never back toward the neck. Its angle is
        // corrected for how far this beam leans back (plus the 0.45 head pitch), so it stays put.
        drop.resetPose();
        float lean = beams[0].xRot + beams[1].xRot + beams[2].xRot + 0.45f;
        drop.xRot = 2.25f - lean;
        drop.zRot = -0.30f * side;

        for (int i = 0; i < tines.length; i++) {
            // Each tine gets its own length: some bulls have a long brow tine, some a stubby one, etc.
            tines[i].yScale = range(seed, sideSalt + 10 + i, 0.55f, 1.40f);
            if (i < 4) {
                tines[i].xRot -= lift + range(seed, sideSalt + 20 + i, -0.14f, 0.14f);
                tines[i].yRot -= range(seed, sideSalt + 30 + i, -0.25f, 0.25f) * side;   // swing sideways
                tines[i].y += range(seed, sideSalt + 40 + i, -0.8f, 0.8f);   // tine spacing along the beam
            }
            if (i >= 5) tines[i].zRot += crown * side;
        }
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buf, int light, int overlay,
                               float r, float g, float b, float a) {
        renderWith(look, false, pose, buf, light, overlay, r, g, b, a);
    }

    // Also used by the trophy mount, which draws only the head and antlers.
    public void renderWith(ElkLook look, boolean headOnly, PoseStack pose, VertexConsumer buf,
                           int light, int overlay, float r, float g, float b, float a) {
        antlerL.visible = false;
        antlerR.visible = false;
        if (headOnly) head.render(pose, buf, light, overlay, r, g, b, a);
        else root.render(pose, buf, light, overlay, r, g, b, a);

        if (look == null || look.points <= 0) return;
        long seed = seedOf(look);
        float shade = range(seed, 8, 0.80f, 1.0f);   // some racks are darker/older looking
        vary(beamsL, tinesL, dropL, seed, 1f, 100);
        vary(beamsR, tinesR, dropR, seed, -1f, 200);
        for (int i = 0; i < tinesL.length; i++) {
            tinesL[i].visible = i < look.tinesLeft;
            tinesR[i].visible = i < look.tinesRight;
        }
        // The palm rides on the rear beam, so it only shows when that tine does.
        palmL.visible = look.palmation > 0f;
        palmR.visible = look.palmation > 0f;
        palmL.xScale = palmR.xScale = 0.55f + 0.55f * look.palmation;   // wider palm for higher palmation
        dropL.visible = look.dropTineLeft > 0f;
        dropR.visible = look.dropTineRight > 0f;
        dropL.yScale = 0.6f + 0.8f * look.dropTineLeft;               // longer drop tine for higher value
        dropR.yScale = 0.6f + 0.8f * look.dropTineRight;
        // Grow or shrink each antler around its own base.
        // Bigger racks get longer, but only a bit thicker (otherwise big bulls get chunky planks).
        float girth = 1f + (look.lengthScale - 1f) * 0.4f;
        antlerL.yScale = antlerR.yScale = look.lengthScale;
        antlerL.xScale = antlerL.zScale = antlerR.xScale = antlerR.zScale = girth;
        pose.pushPose();
        head.translateAndRotate(pose);
        antlerL.visible = true;
        antlerR.visible = true;
        antlerL.render(pose, buf, light, overlay, r * look.tintR * shade, g * look.tintG * shade, b * look.tintB * shade, a);
        antlerR.render(pose, buf, light, overlay, r * look.tintR * shade, g * look.tintG * shade, b * look.tintB * shade, a);
        pose.popPose();
    }
}
