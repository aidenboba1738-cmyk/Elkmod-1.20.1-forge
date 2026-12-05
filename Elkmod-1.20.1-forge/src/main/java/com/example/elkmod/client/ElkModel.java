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
// sturdy legs. The antlers come from the "Antlers n' Horns" elk model (converted to vanilla model
// parts): a realistic elk rack (beams sweeping back, brow tines forward), and up to 7 tines that the genes can show.
// Genes can also add a palm (flat paddle on the rear beam) and a drop tine (hangs down off the beam).
// Texture sheet is 128x64 (see elk_*.png).
public class ElkModel extends EntityModel<ElkEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ElkMod.MOD_ID, "elk"), "main");

    private final ModelPart root, head, legFL, legFR, legBL, legBR, antlerL, antlerR;
    // Tine slots 0-6, in the order they appear as an elk grows: brow, bez, trez, royal, sword, then the short top points.
    private final ModelPart[] tinesL = new ModelPart[7];
    private final ModelPart[] tinesR = new ModelPart[7];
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
        this.antlerL = head.getChild("antler_l");
        this.antlerR = head.getChild("antler_r");
        bind(antlerL, tinesL);
        bind(antlerR, tinesR);
        this.palmL = tinesL[3].getChild("palm");
        this.palmR = tinesR[3].getChild("palm");
        this.dropL = antlerL.getChild("b").getChild("drop");
        this.dropR = antlerR.getChild("b").getChild("drop");
    }

    // Finds each tine slot in the antler's part tree (see addAntler for where they hang).
    private static void bind(ModelPart antler, ModelPart[] tines) {
        ModelPart b0 = antler.getChild("b");
        ModelPart b1 = b0.getChild("b_1");
        ModelPart b2 = b1.getChild("b_2");
        ModelPart b3 = b2.getChild("b_3");
        ModelPart b4 = b3.getChild("b_4");
        ModelPart b5 = b4.getChild("b_5");
        tines[0] = b0.getChild("tine_0");
        tines[1] = b1.getChild("tine_1");
        tines[2] = b2.getChild("tine_2");
        tines[3] = b3.getChild("tine_3");
        tines[4] = b4.getChild("tine_4");
        tines[5] = b5.getChild("tine_5");
        tines[6] = b5.getChild("tine_6");
    }

    private static final float EIGHTH_TURN = 0.785f;

    // Antlers are built from "limbs": chains of thin round segments, each pointing along its own -y
    // axis (up on the head). Every segment can bend a little (x = back/forward, z = in/out) relative
    // to the one before it, which is how the beams and tines curve. Each segment gets a second box
    // turned 45 degrees about its long axis, so the cross-section looks round instead of square.
    // segs = {length, thickness, bendX, bendZ}; bendZ is mirrored by side (+1 left, -1 right).
    private static PartDefinition[] limb(PartDefinition parent, String name, PartPose first, float[][] segs, float side) {
        PartDefinition[] out = new PartDefinition[segs.length];
        PartDefinition prev = null;
        for (int i = 0; i < segs.length; i++) {
            float len = segs[i][0], t = segs[i][1];
            PartPose pose = i == 0 ? first
                    : PartPose.offsetAndRotation(0f, -segs[i - 1][0], 0f, segs[i][2], 0f, segs[i][3] * side);
            PartDefinition p = i == 0 ? parent : prev;
            CubeListBuilder box = CubeListBuilder.create().texOffs(32, 36).addBox(-t / 2f, -len, -t / 2f, t, len, t);
            PartDefinition seg = p.addOrReplaceChild(i == 0 ? name : name + "_" + i, box, pose);
            seg.addOrReplaceChild("r", box, PartPose.offsetAndRotation(0f, 0f, 0f, 0f, EIGHTH_TURN, 0f));
            out[i] = seg;
            prev = seg;
        }
        return out;
    }

    private static PartPose at(float x, float y, float z, float rx, float ry, float rz) {
        return PartPose.offsetAndRotation(x, y, z, rx, ry, rz);
    }

    // n segments adding up to `total` length, thickness tapering from t0 to t1, each segment bending by
    // (bx, bz) from the one before it (the first segment does not bend).
    private static float[][] chain(int n, float total, float t0, float t1, float bx, float bz) {
        float[][] out = new float[n][];
        for (int i = 0; i < n; i++) {
            float f = n > 1 ? (float) i / (n - 1) : 0f;
            out[i] = new float[]{total / n, t0 + (t1 - t0) * f, i == 0 ? 0f : bx, i == 0 ? 0f : bz};
        }
        return out;
    }

    private static float[][] chain(int n, float total, float t0, float t1, float bx) {
        return chain(n, total, t0, t1, bx, 0f);
    }

    // Shaped after real elk (Boone & Crockett / RMEF field-judging guides): the main beam goes up and a
    // little back, then curves rearward toward its tip, and the points grow forward and outward off it.
    // Two long tines point forward (brow, bez) with their tips curving up, the third (trez) comes off the
    // side, and the royal and sword tines rise from the upper beam, with short 6th and 7th points near
    // the top. The beam itself is about 24 units long at full size.
    // Slots: 0 brow, 1 bez, 2 trez, 3 royal (carries the palm), 4 sword, 5 and 6 short top points.
    private static void addAntler(PartDefinition head, String name, float s) {
        PartDefinition a = head.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(3f * s, -4.4f, 0f));
        PartDefinition[] b = limb(a, "b", at(0f, 0f, 0f, -0.72f, 0f, 0.66f * s), chain(6, 24f, 1.9f, 0.7f, -0.17f, -0.075f), s);

        limb(b[0], "tine_0", at(0f, -0.8f, -0.6f, 1.45f, 0f, 0.30f * s), chain(4, 9.5f, 1.0f, 0.5f, -0.26f), s);
        limb(b[1], "tine_1", at(0f, -0.2f, 0f, 1.30f, 0f, 0.45f * s), chain(4, 9.0f, 0.95f, 0.5f, -0.26f), s);
        limb(b[2], "tine_2", at(0f, -0.2f, 0f, 1.00f, 0f, 0.65f * s), chain(4, 7.5f, 0.9f, 0.45f, -0.22f, -0.04f), s);
        PartDefinition t3 = limb(b[3], "tine_3", at(0f, -0.2f, 0f, 0.95f, 0f, 0.40f * s), chain(4, 10f, 0.9f, 0.5f, -0.18f, -0.03f), s)[0];
        limb(b[4], "tine_4", at(0f, -0.2f, 0f, 0.85f, 0f, 0.35f * s), chain(3, 6.5f, 0.75f, 0.45f, -0.2f), s);
        limb(b[5], "tine_5", at(0f, -0.4f, 0f, 0.80f, 0f, 0.30f * s), chain(3, 4.5f, 0.6f, 0.4f, -0.2f), s);
        limb(b[5], "tine_6", at(0f, -2.2f, 0f, 0.60f, 0f, -0.30f * s), chain(3, 4.0f, 0.55f, 0.4f, -0.2f), s);

        // Palm: a flat paddle on the royal tine. Wider along x for higher palmation.
        t3.addOrReplaceChild("palm", CubeListBuilder.create().texOffs(32, 36).addBox(-2f, -4f, -0.3f, 4f, 4f, 0.6f),
                PartPose.offset(0f, -1.0f, 0f));
        // Drop tine: hangs down and forward off the base of the main beam (longer along y for a higher value).
        limb(b[0], "drop", at(0f, -2.0f, -0.4f, 2.5f, 0f, 0.2f * s), chain(2, 5.4f, 0.8f, 0.7f, -0.2f), s);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Deep front barrel, slightly slimmer rear.
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6f, -6f, -12f, 12f, 12f, 13f)
                        .texOffs(50, 0).addBox(-5.5f, -5.5f, 1f, 11f, 11f, 9f),
                PartPose.offset(0f, 4f, 1f));

        // Thick neck with a dark throat mane hanging off the front.
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-3.5f, -13f, -3.5f, 7f, 13f, 7f)
                        .texOffs(50, 20).addBox(-3f, -12f, -6.5f, 6f, 10f, 3f),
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

        // Legs: thick upper leg, slim lower leg, dark hoof (14 tall in total).
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(0, 36).addBox(-2f, 0f, -2f, 4f, 7f, 4f)
                .texOffs(0, 47).addBox(-1.5f, 7f, -1.5f, 3f, 6f, 3f)
                .texOffs(0, 56).addBox(-2f, 13f, -2f, 4f, 1f, 4f);
        root.addOrReplaceChild("leg_fl", leg, PartPose.offset(-3.5f, 10f, -9f));
        root.addOrReplaceChild("leg_fr", leg, PartPose.offset(3.5f, 10f, -9f));
        root.addOrReplaceChild("leg_bl", leg, PartPose.offset(-3.5f, 10f, 9f));
        root.addOrReplaceChild("leg_br", leg, PartPose.offset(3.5f, 10f, 9f));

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
        legFL.xRot = s + fold;
        legFR.xRot = -s + fold;
        legBR.xRot = s - fold;
        legBL.xRot = -s - fold;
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
        for (int i = 0; i < 7; i++) {
            tinesL[i].visible = i < look.tinesLeft;
            tinesR[i].visible = i < look.tinesRight;
        }
        // The palm rides on the rear beam, so it only shows when that tine does.
        palmL.visible = look.palmation > 0f;
        palmR.visible = look.palmation > 0f;
        palmL.xScale = palmR.xScale = 0.6f + 0.6f * look.palmation;   // wider palm for higher palmation
        dropL.visible = look.dropTineLeft > 0f;
        dropR.visible = look.dropTineRight > 0f;
        dropL.yScale = 0.6f + 0.8f * look.dropTineLeft;               // longer drop tine for higher value
        dropR.yScale = 0.6f + 0.8f * look.dropTineRight;
        pose.pushPose();
        head.translateAndRotate(pose);
        // Grow or shrink the antlers around their base. lengthScale already includes the 2x length.
        pose.translate(0f, -4.4f / 16f, 0f);
        pose.scale(look.lengthScale, look.lengthScale, look.lengthScale);
        pose.translate(0f, 4.4f / 16f, 0f);
        antlerL.visible = true;
        antlerR.visible = true;
        antlerL.render(pose, buf, light, overlay, r * look.tintR, g * look.tintG, b * look.tintB, a);
        antlerR.render(pose, buf, light, overlay, r * look.tintR, g * look.tintG, b * look.tintB, a);
        pose.popPose();
    }
}
