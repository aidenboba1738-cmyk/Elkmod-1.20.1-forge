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
    // Second half of beam segments 0-3 (each beam segment is built from two halves for a smoother curve).
    private final ModelPart[] halvesL = new ModelPart[4];
    private final ModelPart[] halvesR = new ModelPart[4];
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
        // Elk have long legs: stretch each leg 15% (the part pivots sit 2 higher to keep the hooves on the ground).
        legFL.yScale = legFR.yScale = legBL.yScale = legBR.yScale = 1.15f;
        this.antlerL = head.getChild("antler_l");
        this.antlerR = head.getChild("antler_r");
        bind(antlerL, tinesL, beamsL, halvesL);
        bind(antlerR, tinesR, beamsR, halvesR);
        this.palmL = tinesL[3].getChild("palm");
        this.palmR = tinesR[3].getChild("palm");
        this.dropL = beamsL[2].getChild("drop");
        this.dropR = beamsR[2].getChild("drop");
    }

    // Finds each tine slot in the antler's part tree.
    private static void bind(ModelPart antler, ModelPart[] tines, ModelPart[] beams, ModelPart[] halves) {
        ModelPart b0 = antler.getChild("b");
        halves[0] = b0.getChild("bh_0");
        ModelPart b1 = halves[0].getChild("b_1");
        halves[1] = b1.getChild("bh_1");
        ModelPart b2 = halves[1].getChild("b_2");
        halves[2] = b2.getChild("bh_2");
        ModelPart b3 = halves[2].getChild("b_3");
        halves[3] = b3.getChild("bh_3");
        ModelPart b4 = halves[3].getChild("b_4");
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
        int m = n * 2;                                    // twice as many pieces = smoother curve
        float k = n > 1 ? (float) (n - 1) / (m - 1) : 1f; // same total bend, shared over more joints
        float[][] out = new float[m][];
        for (int i = 0; i < m; i++) {
            float f = m > 1 ? (float) i / (m - 1) : 0f;
            out[i] = new float[]{
                    total / m,
                    (t0 + (t1 - t0) * f) * 0.95f * (1f - 0.25f * f),   // tines taper to a sharp tip
                    i == 0 ? 0f : bx * k,
                    i == 0 ? 0f : by * k,
                    i == 0 ? 0f : bz * k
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

        // Main beam (reference drawing): leaves the burr rising steeply, then sweeps back in a long
        // curve that flattens out toward the tip, which turns slightly up again.
        // segs = {length, thickness, bendX, bendY, bendZ}
        //   bendX negative = sweep further back, bendZ = sideways bend (positive outward, negative inward).
        float[][] beamSegs = new float[][]{
                {4.5f, 2.40f,  0.00f, 0.00f,  0.00f}, // b   (heavy base)
                {5.0f, 2.00f, -0.15f, 0.00f,  0.30f}, // b_1 flares out a little
                {5.2f, 1.60f, -0.15f, 0.00f,  0.05f}, // b_2
                {5.0f, 1.25f, -0.15f, 0.00f, -0.45f}, // b_3 starts curving inward
                {4.6f, 0.95f, -0.10f, 0.00f, -0.60f}  // b_4 tip, flattening out
        };
        // Base pose: xRot -1.25 lays the beam back (the head is pitched down 0.45, so in the world it rises
        // about 40 degrees). yRot 0.42 swings it outward - raise it for a wider rack, lower it for narrower.
        // Each beam segment is two half-pieces with the next joint's bend shared between them, so the
        // beam curves smoothly instead of kinking. b[i] is the first half (tines attach to it);
        // the second half "bh_i" carries on to the next segment.
        PartDefinition[] b = new PartDefinition[beamSegs.length];
        PartDefinition parent = a;
        float prevHalf = 0f;
        for (int i = 0; i < beamSegs.length; i++) {
            float len = beamSegs[i][0], t = beamSegs[i][1];
            float tNext = i + 1 < beamSegs.length ? beamSegs[i + 1][1] : t * 0.85f;
            float tMid = (t + tNext) / 2f;
            PartPose pose = i == 0 ? at(0f, 0f, 0f, -1.25f, 0.42f * s, 0f)
                    : at(0f, -prevHalf, 0f, beamSegs[i][2] / 2f, beamSegs[i][3] * s / 2f, beamSegs[i][4] * s / 2f);
            PartDefinition first = parent.addOrReplaceChild(i == 0 ? "b" : "b_" + i,
                    CubeListBuilder.create().texOffs(32, 36)
                            .addBox(-t / 2f, -len / 2f, -t / 2f, t, len / 2f, t), pose);
            float nx = 0f, ny = 0f, nz = 0f;
            if (i + 1 < beamSegs.length) {
                nx = beamSegs[i + 1][2] / 2f; ny = beamSegs[i + 1][3] * s / 2f; nz = beamSegs[i + 1][4] * s / 2f;
            } else {
                nx = 0.30f;   // the very tip turns slightly back up
            }
            parent = first.addOrReplaceChild("bh_" + i,
                    CubeListBuilder.create().texOffs(32, 36)
                            .addBox(-tMid / 2f, -len / 2f, -tMid / 2f, tMid, len / 2f, tMid),
                    at(0f, -len / 2f, 0f, nx, ny, nz));
            if (i == beamSegs.length - 1) {
                // Fine pointed tip so the beam ends in a point instead of a blunt pipe end.
                parent.addOrReplaceChild("b_tip", CubeListBuilder.create().texOffs(32, 36)
                        .addBox(-0.3f, -2.4f, -0.3f, 0.6f, 2.4f, 0.6f), at(0f, -len / 2f, 0f, 0.25f, 0f, 0f));
            }
            b[i] = first;
            prevHalf = len / 2f;
        }

        // Burr / coronet ring at the skull base (sits inside the head width now)
        b[0].addOrReplaceChild("burr", CubeListBuilder.create()
                .texOffs(32, 36).addBox(-1.4f, -1.0f, -1.4f, 2.8f, 1.0f, 2.8f)
                .texOffs(32, 36).addBox(-1.8f, -0.5f, -1.8f, 3.6f, 0.5f, 3.6f), PartPose.ZERO);   // burr + wider coronet ring

        // Tine angles: each start angle = (angle from vertical in the world, forward positive) plus how far
        // that part of the beam leans back, so the tines stand roughly UPRIGHT even though the beam lies
        // back almost flat. The bends then curve each tine like the reference drawing. Sideways swing
        // uses yRot (negative = outward).

        // 0: Brow tine (G1) - starts forward off the burr, then hooks up
        limb(b[0], "tine_0", at(0f, -1.2f, -0.7f, 2.50f, -0.10f * s, 0f),
                chain(3, 10.0f, 1.45f, 0.70f, -0.78f), s);

        // 1: Bez tine (G2) - up and a little forward, tip leans back
        limb(b[1], "tine_1", at(0f, -0.6f, -0.5f, 1.35f, -0.10f * s, 0f),
                chain(3, 10.0f, 1.35f, 0.70f, -0.25f), s);

        // 2: Trez tine (G3) - upright, tip bows forward
        limb(b[2], "tine_2", at(0f, -0.5f, -0.4f, 1.30f, -0.10f * s, 0f),
                chain(3, 8.5f, 1.25f, 0.65f, 0.15f), s);

        // 3: Royal tine (G4) - the tallest, nearly vertical
        PartDefinition t3 = limb(b[3], "tine_3", at(0f, -0.4f, -0.2f, 1.35f, -0.08f * s, 0f),
                chain(3, 11.0f, 1.45f, 0.70f, 0.05f), s)[0];

        // 4: Sword tine (G5)
        limb(b[4], "tine_4", at(0f, -0.3f, 0f, 1.38f, -0.05f * s, 0f),
                chain(2, 8.0f, 1.15f, 0.60f, 0.10f), s);

        // 5 & 6: Crown points (G6, G7) - short, leaning back along the beam tip
        limb(b[4], "tine_5", at(0f, -1.5f, 0f, 1.13f, -0.10f * s, 0f),
                chain(2, 5.0f, 1.00f, 0.55f, -0.25f), s);
        limb(b[4], "tine_6", at(0f, -3.0f, 0f, 0.88f, 0.15f * s, 0f),
                chain(2, 4.0f, 0.90f, 0.50f, -0.35f), s);

        // 7-9: extra crown points that only grow on the biggest racks (9x9 and up)
        limb(b[3], "tine_7", at(0f, -3.2f, 0.2f, 1.25f, -0.20f * s, 0f),
                chain(2, 6.0f, 1.00f, 0.50f, -0.10f), s);
        limb(b[4], "tine_8", at(0f, -2.2f, 0f, 0.98f, 0.20f * s, 0f),
                chain(2, 4.5f, 0.95f, 0.50f, -0.30f), s);
        limb(b[4], "tine_9", at(0f, -4.0f, 0f, 0.68f, -0.10f * s, 0f),
                chain(2, 3.8f, 0.85f, 0.45f, -0.30f), s);

        // Palm: a thin web of antler filling the gap between the royal tine and the sword tine
        // (only shown on 6+ point racks). Built from small tiles so every tile stays inside the
        // antler's texture patch. In the tine's own frame the sword tine sits ~4.9 px along +z.
        CubeListBuilder web = CubeListBuilder.create();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 2; col++) {
                web.texOffs(32, 36).addBox(-0.5f, -2.4f * (row + 1), 2.45f * col, 1.0f, 2.45f, 2.5f);
            }
        }
        t3.addOrReplaceChild("palm", web, PartPose.ZERO);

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
                        .texOffs(10, 6).addBox(-4f, -8f, -11f, 8f, 2.5f, 7f)      // shoulder hump (withers)
                        .texOffs(8, 5).addBox(-4.5f, 5.8f, -11f, 9f, 1.7f, 8f)     // deep brisket
                        .texOffs(53, 2).addBox(-5f, -5.5f, 1f, 10f, 10f, 7f)      // tucked-up, compact rear
                        .texOffs(55, 5).addBox(-5.3f, -5.8f, 4f, 10.6f, 3f, 4f),   // hips / rump
                PartPose.offset(0f, 2f, 1f));

        // Thick neck with a dark throat mane hanging off the front.
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-3.5f, -13f, -3.5f, 7f, 13f, 7f)
                        .texOffs(50, 20).addBox(-3f, -12f, -6.5f, 6f, 10f, 3f)
                        .texOffs(52, 21).addBox(-2.5f, -3f, -7f, 5f, 7f, 2f),     // mane hanging onto the chest
                PartPose.offsetAndRotation(0f, -2f, -10f, 0.5f, 0f, 0f));

        // Blocky head: cranium plus a deep muzzle.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(68, 20).addBox(-3f, -3f, -5f, 6f, 6f, 5f)
                        .texOffs(90, 20).addBox(-2f, -1f, -11f, 4f, 5f, 6f),
                PartPose.offsetAndRotation(0f, -13.4f, -16.2f, 0.45f, 0f, 0f));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(118, 0)
                .addBox(0f, -5f, -0.5f, 3f, 5f, 1f), PartPose.offsetAndRotation(2.5f, -2f, -2f, 0f, 0f, 0.7f));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(118, 6)
                .addBox(-3f, -5f, -0.5f, 3f, 5f, 1f), PartPose.offsetAndRotation(-2.5f, -2f, -2f, 0f, 0f, -0.7f));

        addAntler(head, "antler_l", 1f);
        addAntler(head, "antler_r", -1f);

        // Legs with knee joints: thick upper leg, slim lower leg with hoof.
        addLeg(root, "leg_fl", -3.5f, 8f, -9f);
        addLeg(root, "leg_fr", 3.5f, 8f, -9f);
        addLeg(root, "leg_bl", -3.5f, 8f, 6.5f);
        addLeg(root, "leg_br", 3.5f, 8f, 6.5f);

        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(110, 20)
                .addBox(-1.5f, 0f, 0f, 3f, 4f, 2f), PartPose.offsetAndRotation(0f, -1.5f, 9f, 0.4f, 0f, 0f));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(ElkEntity elk, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.look = elk.getLook();
        // 0 = standing, 1 = lying down: the body drops and all four legs fold in under the belly.
        float lay = elk.getLyingAmount(ageInTicks - elk.tickCount);
        root.y = 12f * lay;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = 0.45f + headPitch * Mth.DEG_TO_RAD;
        float s = Mth.cos(limbSwing * 0.6662f) * 1.2f * limbSwingAmount * (1f - lay);
        float fold = 1.45f * lay;
        float hock = 0.20f * (1f - lay);          // hind legs stand with a bent hock
        legFL.xRot = s + fold;
        legFR.xRot = -s + fold;
        legBR.xRot = s - fold - hock;
        legBL.xRot = -s - fold - hock;
        // Knees: lower legs fold back while the leg swings forward, and tuck under when lying.
        lowers[0].xRot = Math.max(0f, -s) * 0.9f + fold;
        lowers[1].xRot = Math.max(0f, s) * 0.9f + fold;
        lowers[2].xRot = 0.35f * (1f - lay) + Math.max(0f, s) * 0.8f - fold;
        lowers[3].xRot = 0.35f * (1f - lay) + Math.max(0f, -s) * 0.8f - fold;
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

    // ---- Drop tine aiming ----------------------------------------------------------------------
    // Works out the exact rotation that makes the drop tine point at a chosen direction in the world,
    // by multiplying the rotations of every beam piece it hangs from (same order as ModelPart: Z*Y*X).

    private static float[] rotZYX(float rx, float ry, float rz) {
        float cx = Mth.cos(rx), sx = Mth.sin(rx), cy = Mth.cos(ry), sy = Mth.sin(ry), cz = Mth.cos(rz), sz = Mth.sin(rz);
        return new float[]{
                cz * cy, cz * sy * sx - sz * cx, cz * sy * cx + sz * sx,
                sz * cy, sz * sy * sx + cz * cx, sz * sy * cx - cz * sx,
                -sy,     cy * sx,                cy * cx};
    }

    private static float[] mul3(float[] a, float[] b) {
        float[] o = new float[9];
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 3; c++)
                o[r * 3 + c] = a[r * 3] * b[c] + a[r * 3 + 1] * b[3 + c] + a[r * 3 + 2] * b[6 + c];
        return o;
    }

    private static void aimDrop(ModelPart drop, ModelPart[] parents, float side, float tilt, float pitch) {
        float[] r = rotZYX(tilt, 0f, 0f);   // the antler root may be tilted on trophy mounts
        for (ModelPart p : parents) r = mul3(r, rotZYX(p.xRot, p.yRot, p.zRot));
        // Wanted direction in the body frame: down, a little forward (-z) and outward (+x is the left side).
        float dx = 0.35f * side, dy = 0.90f, dz = -0.25f;
        float inv = 1f / Mth.sqrt(dx * dx + dy * dy + dz * dz);
        dx *= inv; dy *= inv; dz *= inv;
        // Body frame -> head frame (the head is pitched down by `pitch`).
        float c = Mth.cos(pitch), sn = Mth.sin(pitch);
        float hx = dx, hy = dy * c + dz * sn, hz = -dy * sn + dz * c;
        // Head frame -> the beam piece's own frame (multiply by the transpose).
        float vx = r[0] * hx + r[3] * hy + r[6] * hz;
        float vy = r[1] * hx + r[4] * hy + r[7] * hz;
        float vz = r[2] * hx + r[5] * hy + r[8] * hz;
        // A tine points along its local -y axis, so solve for the rotation that sends -y to (vx, vy, vz).
        drop.xRot = (float) Math.asin(Mth.clamp(-vz, -1f, 1f));
        drop.yRot = 0f;
        drop.zRot = (float) Math.atan2(vx, -vy);
    }

    // side: +1 left, -1 right. sideSalt: 100 for left, 200 for right.
    private static float vary(ModelPart[] beams, ModelPart[] halves, ModelPart[] tines, ModelPart drop, long seed, float side, int sideSalt, int points, int mount, float pitch) {
        for (ModelPart p : beams) p.resetPose();
        for (ModelPart p : halves) p.resetPose();
        for (ModelPart p : tines) p.resetPose();

        // Each bull gets a rack "style" for a distinct overall look; random values add variety on top.
        int style = Math.min(5, (int) (rnd(seed, 50) * 6f));
        float sSpread = 0f, sSweep = 0f, sCurve = 0f, sThick = 1f, sHeight = 1f, sCrown = 0f;
        switch (style) {
            case 1: sSpread = 0.30f; sSweep = 0.05f; break;                      // wide-spreading
            case 2: sSpread = -0.28f; sSweep = -0.10f; sHeight = 1.18f; break;   // tall and upright
            case 3: sSweep = 0.15f; sThick = 1.12f; break;                       // heavy, swept back
            case 4: sCurve = -0.25f; sCrown = -0.25f; break;                     // hooked, tips curl inward
            case 5: sSpread = 0.15f; sCrown = 0.35f; sHeight = 0.9f; break;      // open, splayed crown
            default: break;                                                      // typical rack
        }

        // Shared by both antlers
        float spread = sSpread + range(seed, 1, -0.15f, 0.18f);   // narrow <-> wide
        float sweep  = sSweep  + range(seed, 2, -0.10f, 0.08f);   // upright <-> swept back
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
        beams[0].yRot += (spread + spreadJ) * side;   // swing outward
        // Bends are shared between a joint and the half-joint before it, so the curve stays smooth.
        halves[1].xRot -= kink * 0.5f;  beams[2].xRot -= kink * 0.5f;      // slightly crooked beam
        halves[2].xRot -= kink2 * 0.5f; beams[3].xRot -= kink2 * 0.5f;
        float c3 = (curve + curveJ) * 0.6f * side * 0.5f;
        halves[2].zRot += c3; beams[3].zRot += c3;
        float c4 = (curve + curveJ) * 0.8f * side * 0.5f;
        halves[3].zRot += c4; beams[4].zRot += c4;
        beams[0].xScale = beams[0].zScale = thick + thickJ;   // thickness of the whole rack on this side
        beams[0].yScale = height + heightJ;                   // height of this antler

        // Every beam has some arch to it, so even a bull with few or no tines never has a straight pipe.
        float bow = range(seed, 9, 0.04f, 0.20f);
        for (int k = 1; k < beams.length; k++) {
            beams[k].xRot -= bow * 0.5f;
            halves[k - 1].xRot -= bow * 0.5f;
        }
        // Spikes and small forks on young bulls: more upright, thinner, with the tip hooking up.
        float young = Mth.clamp((4f - points) / 3f, 0f, 1f);
        beams[0].xRot += 0.55f * young;
        beams[3].xRot += 0.18f * young; halves[2].xRot += 0.18f * young;
        beams[4].xRot += 0.18f * young; halves[3].xRot += 0.18f * young;
        beams[3].zRot -= 0.25f * young * side; beams[4].zRot -= 0.25f * young * side;   // spikes curl inward
        float wave = range(seed, sideSalt + 8, -0.18f, 0.18f);                         // gentle S-wobble
        halves[1].zRot += wave * side; halves[2].zRot -= wave * side;
        beams[0].xScale *= 1f - 0.25f * young;
        beams[0].zScale *= 1f - 0.25f * young;

        // Trophy mounts tilt the whole antler about its base so the rack stands up instead of sweeping back.
        // leanTarget = how far back the beam base should lean in the world (negative = forward).
        //   floor mount: a natural, slightly back-leaning rack
        //   wall mount: leans a little FORWARD, so nothing sweeps back into the wall
        float tilt = 0f;
        if (mount != 0) {
            float leanTarget = mount == 2 ? -0.20f : 0.25f;
            tilt = -beams[0].xRot - pitch - leanTarget;
        }

        // Drop tine: always hangs DOWN (a little forward and outward), whatever shape this beam has.
        drop.resetPose();
        aimDrop(drop, new ModelPart[]{beams[0], halves[0], beams[1], halves[1], beams[2]}, side, tilt, pitch);

        for (int i = 0; i < tines.length; i++) {
            // Each tine gets its own length: some bulls have a long brow tine, some a stubby one, etc.
            tines[i].yScale = range(seed, sideSalt + 10 + i, 0.55f, 1.40f);
            if (i < 4) {
                tines[i].xRot -= lift + range(seed, sideSalt + 20 + i, -0.14f, 0.14f);
                tines[i].yRot -= range(seed, sideSalt + 30 + i, -0.25f, 0.25f) * side;   // swing sideways
                tines[i].y += range(seed, sideSalt + 40 + i, -0.8f, 0.8f);   // tine spacing along the beam
            }
            if (i >= 5) tines[i].yRot -= crown * side * 0.8f;
        }
        return tilt;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buf, int light, int overlay,
                               float r, float g, float b, float a) {
        renderWith(look, false, pose, buf, light, overlay, r, g, b, a);
    }

    public void renderWith(ElkLook look, boolean headOnly, PoseStack pose, VertexConsumer buf,
                           int light, int overlay, float r, float g, float b, float a) {
        renderWith(look, headOnly, 0, pose, buf, light, overlay, r, g, b, a);
    }

    // Also used by the trophy mounts, which draw only the head and antlers.
    // mount: 0 = a normal elk, 1 = floor mount, 2 = wall mount (the rack rises up, never back into the wall).
    public void renderWith(ElkLook look, boolean headOnly, int mount, PoseStack pose, VertexConsumer buf,
                           int light, int overlay, float r, float g, float b, float a) {
        if (mount != 0) {
            head.xRot = mount == 2 ? 0.10f : 0.35f;   // a mounted head looks out, not down
            head.yRot = 0f;
        }
        antlerL.visible = false;
        antlerR.visible = false;
        if (headOnly) head.render(pose, buf, light, overlay, r, g, b, a);
        else root.render(pose, buf, light, overlay, r, g, b, a);

        if (look == null || look.points <= 0) return;
        long seed = seedOf(look);
        float shade = range(seed, 8, 0.80f, 1.0f);   // some racks are darker/older looking
        antlerL.xRot = vary(beamsL, halvesL, tinesL, dropL, seed, 1f, 100, look.tinesLeft + 1, mount, head.xRot);
        antlerR.xRot = vary(beamsR, halvesR, tinesR, dropR, seed, -1f, 200, look.tinesRight + 1, mount, head.xRot);
        for (int i = 0; i < tinesL.length; i++) {
            tinesL[i].visible = i < look.tinesLeft;
            tinesR[i].visible = i < look.tinesRight;
        }
        // The palm webs the royal tine to the sword tine, so it needs both (6+ points on that side).
        palmL.visible = look.palmation > 0f && look.tinesLeft >= 5;
        palmR.visible = look.palmation > 0f && look.tinesRight >= 5;
        palmL.zScale = palmR.zScale = 0.75f + 0.25f * look.palmation;   // wider web for higher palmation
        palmL.yScale = palmR.yScale = 0.70f + 0.40f * look.palmation;   // and a taller one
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
