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
// parts): a wide branching rack with brow tines forward, and up to 7 tines that the genes can show.
// Genes can also add a palm (flat paddle on the rear beam) and a drop tine (hangs down off the beam).
// Texture sheet is 128x64 (see elk_*.png).
public class ElkModel extends EntityModel<ElkEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ElkMod.MOD_ID, "elk"), "main");

    private final ModelPart root, head, legFL, legFR, legBL, legBR, antlerL, antlerR;
    // Tine slots 0-6, in the order they appear as an elk grows: brow, bez, mid beam, rear beam, then the tips.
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
        for (int i = 0; i < 5; i++) {
            tinesL[i] = antlerL.getChild("tine_" + i);
            tinesR[i] = antlerR.getChild("tine_" + i);
        }
        // Slots 5 and 6 grow off slot 3, so they only show once slot 3 does.
        tinesL[5] = tinesL[3].getChild("tine_5");
        tinesL[6] = tinesL[3].getChild("tine_6");
        tinesR[5] = tinesR[3].getChild("tine_5");
        tinesR[6] = tinesR[3].getChild("tine_6");
        this.palmL = tinesL[3].getChild("palm");
        this.palmR = tinesR[3].getChild("palm");
        this.dropL = antlerL.getChild("drop");
        this.dropR = antlerR.getChild("drop");
    }

    // One antler piece: its own part (so it can be rotated). The box is made thinner, and a round beam
    // gets a second copy turned 45 degrees about its long axis, which makes an 8-sided (round-looking)
    // cross-section instead of a square one. Flat plates only get a bit thinner and stay flat.
    private static final float THIN_BEAM = 0.6f;    // cross-section of thick beams (lower = thinner)
    private static final float THIN_TINE = 0.8f;    // cross-section of thin tines
    private static final float THIN_PLATE = 0.75f;  // thickness of flat plates
    private static final float EIGHTH_TURN = 0.785f;

    private static void cube(PartDefinition parent, String name, float ox, float oy, float oz, float rx, float ry, float rz,
                             float bx, float by, float bz, float w, float h, float d) {
        float cx = bx + w / 2f, cy = by + h / 2f, cz = bz + d / 2f;
        int axis = (w >= h && w >= d) ? 0 : (h >= d ? 1 : 2);   // long axis: 0 = x, 1 = y, 2 = z
        boolean blocky = Math.max(w, Math.max(h, d)) - Math.min(w, Math.min(h, d)) < 0.01f;   // the burr
        float nw = w, nh = h, nd = d;
        boolean round = false;
        int turnAxis = axis;
        if (blocky) {
            nw = w * 0.75f; nh = h * 0.75f; nd = d * 0.75f;
            round = true;
            turnAxis = 1;
        } else {
            float c1 = axis == 0 ? h : w;
            float c2 = axis == 2 ? h : d;
            float lo = Math.min(c1, c2), hi = Math.max(c1, c2);
            if (hi / lo <= 1.6f) {
                float t = hi >= 1.2f ? THIN_BEAM : THIN_TINE;
                if (axis != 0) nw = w * t;
                if (axis != 1) nh = h * t;
                if (axis != 2) nd = d * t;
                round = true;
            } else {
                // Flat plate: thin only its thinnest side.
                if (w <= h && w <= d) nw = w * THIN_PLATE;
                else if (h <= w && h <= d) nh = h * THIN_PLATE;
                else nd = d * THIN_PLATE;
            }
        }
        PartDefinition part = parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(32, 36).addBox(cx - nw / 2f, cy - nh / 2f, cz - nd / 2f, nw, nh, nd),
                PartPose.offsetAndRotation(ox, oy, oz, rx, ry, rz));
        if (round) {
            part.addOrReplaceChild("r",
                    CubeListBuilder.create().texOffs(32, 36).addBox(-nw / 2f, -nh / 2f, -nd / 2f, nw, nh, nd),
                    PartPose.offsetAndRotation(cx, cy, cz,
                            turnAxis == 0 ? EIGHTH_TURN : 0f, turnAxis == 1 ? EIGHTH_TURN : 0f, turnAxis == 2 ? EIGHTH_TURN : 0f));
        }
    }

    // Brow tine: a chain of thin round segments that starts at the front of the beam, points forward,
    // and bends up a little more with each segment. side = +1 for the left antler, -1 for the right
    // (up is the opposite way along the antler's x axis on each side).
    private static void addBrow(PartDefinition antler, float side) {
        float curl = 0.32f * side;
        float[] len = {1.8f, 1.7f, 1.5f, 1.3f};
        float[] thick = {0.55f, 0.5f, 0.45f, 0.38f};
        PartDefinition seg = null;
        for (int i = 0; i < len.length; i++) {
            float t = thick[i];
            CubeListBuilder box = CubeListBuilder.create().texOffs(32, 36).addBox(-t / 2f, -t / 2f, -len[i], t, t, len[i]);
            CubeListBuilder turned = CubeListBuilder.create().texOffs(32, 36).addBox(-t / 2f, -t / 2f, -len[i] / 2f, t, t, len[i]);
            PartPose pose = i == 0
                    ? PartPose.offsetAndRotation(0f, -0.7f, -5.9f, 0f, curl, 0f)
                    : PartPose.offsetAndRotation(0f, 0f, -len[i - 1], 0f, curl, 0f);
            PartDefinition parent = i == 0 ? antler : seg;
            seg = parent.addOrReplaceChild(i == 0 ? "tine_0" : "s" + i, box, pose);
            seg.addOrReplaceChild("r", turned, PartPose.offsetAndRotation(0f, 0f, -len[i] / 2f, 0f, 0f, EIGHTH_TURN));
        }
    }

    private static void addAntlerLeft(PartDefinition head) {
        PartDefinition a = head.addOrReplaceChild("antler_l", CubeListBuilder.create(), PartPose.offsetAndRotation(3f, -4.4f, 0f, 0.093f, 0.32f, 1.274f));
        cube(a, "burr", 0.908f, 0.319f, 0.273f, 0.281f, -0.182f, -1.285f, -1.3f, -1.3f, -1.3f, 2.6f, 2.6f, 2.6f);
        cube(a, "c0", -0.454f, 0.635f, -2.723f, 0.44f, -0.119f, -0.056f, -0.358f, -2.173f, -3.539f, 1.715f, 1.715f, 5.264f);
        cube(a, "c1", -0.635f, -1.27f, 2.723f, 0.654f, 0f, 0f, -0.468f, -2.474f, -1.552f, 1.753f, 2.134f, 5.282f);
        cube(a, "c2", -0.635f, 0f, 0f, 0.087f, 0f, 0f, -0.309f, -2.264f, -1.724f, 1.525f, 1.715f, 2.722f);
        addBrow(a, 1f);
        PartDefinition t1 = a.addOrReplaceChild("tine_1", CubeListBuilder.create(), PartPose.offsetAndRotation(-1.419f, 0.494f, -5.554f, -0.502f, 0.349f, -1.083f));
        cube(t1, "c0", -0.062f, 0.679f, 1.111f, -0.698f, 0f, 0f, -0.037f, -1.441f, -1.166f, 0.629f, 0.907f, 1.962f);
        cube(t1, "c1", 0f, -0.741f, -1.79f, -0.525f, -0.076f, 0.044f, -0.022f, -1.257f, -1.166f, 0.6f, 0.6f, 1.839f);
        cube(t1, "c2", -0.062f, 0f, 0.062f, -0.262f, 0f, 0f, -0.022f, -1.348f, -1.166f, 0.6f, 0.722f, 1.839f);
        PartDefinition t2 = a.addOrReplaceChild("tine_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.36f, -1.361f, 0.817f, 1.158f, 0.045f, -1.484f));
        cube(t2, "c0", 0f, 2.269f, -0.908f, 1.117f, 0f, 0f, 0.224f, -3.353f, 0.635f, 0.55f, 3.893f, 3.085f);
        cube(t2, "c1", 0f, 0f, 0f, 0.812f, 0f, 0f, 0.224f, -2.958f, 0.635f, 0.55f, 2.831f, 3.086f);
        cube(t2, "c2", -0.726f, -1.906f, 0.817f, 0.253f, 0f, 0f, 0.95f, -2.695f, 0.907f, 0.55f, 2.124f, 2.813f);
        PartDefinition t3 = a.addOrReplaceChild("tine_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.272f, -2.904f, 5.808f, -0.093f, 0.329f, -0.44f));
        cube(t3, "c0", -0.272f, 0f, 0f, -0.086f, 0.015f, 0.174f, -0.558f, -1.545f, -1.724f, 2.477f, 0.55f, 5.445f);
        cube(t3, "c1", 0f, 0f, 0f, 0f, 0f, 0f, -0.977f, -0.32f, 0f, 1.5f, 0.55f, 5.627f);
        PartDefinition t5 = t3.addOrReplaceChild("tine_5", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.817f, -2.45f, 5.082f, 0.289f, 0.031f, -0.489f));
        cube(t5, "c0", -0.091f, 2.36f, -0.907f, 1.117f, 0f, 0f, 0.27f, -2.909f, 0f, 0.55f, 3.185f, 3.721f);
        cube(t5, "c1", -0.091f, 0f, 0.091f, 0.812f, 0f, 0f, 0.269f, -2.736f, 0.635f, 0.55f, 2.477f, 2.36f);
        cube(t5, "c2", -0.091f, -2.087f, 2.36f, 1.379f, 0f, 0f, 0.269f, -2.382f, 0.726f, 0.55f, 1.77f, 2.904f);
        PartDefinition t6 = t3.addOrReplaceChild("tine_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.363f, 2.36f, 5.627f, 0.014f, 0.261f, 0.054f));
        cube(t6, "c0", 0f, -1.361f, -1.18f, -0.515f, 0f, 0f, -0.517f, -1.636f, -1.452f, 2.124f, 0.55f, 2.269f);
        cube(t6, "c1", 0.181f, 0f, 0f, -0.909f, 0.054f, -0.069f, -0.236f, -1.727f, -1.724f, 1.56f, 0.55f, 4.356f);
        PartDefinition t4 = a.addOrReplaceChild("tine_4", CubeListBuilder.create(), PartPose.offsetAndRotation(-5.082f, -5.808f, 7.079f, -0.366f, -0.101f, -1.005f));
        cube(t4, "c0", 0f, 5.264f, 0.181f, 1.309f, 0f, 0f, 0.224f, -2.818f, -1.18f, 0.55f, 3.185f, 3.993f);
        cube(t4, "c1", 0f, 1.815f, 0.726f, 1.92f, 0f, 0f, 0.224f, -2.818f, -0.363f, 0.55f, 3.185f, 3.176f);
        cube(t4, "c2", 0f, 0f, 0f, 1.571f, 0f, 0f, 0.224f, -2.423f, 0.091f, 0.55f, 2.124f, 2.722f);
        cube(t4, "c3", 0f, -1.906f, -0.272f, 1.091f, 0f, 0f, 0.224f, -2.141f, 0.181f, 0.55f, 1.56f, 2.541f);
        // Palm: a broad flat paddle on the rear beam. Slightly thicker than the beam plates so no faces overlap.
        cube(t3, "palm", 0.68f, -1.27f, 2f, 0f, 0f, 0f, -2.25f, -0.375f, 0f, 4.5f, 0.75f, 3f);
        // Drop tine: points the opposite way to the normal tines (down on the head), off the front of the beam.
        cube(a, "drop", 0.4f, -1f, -3f, 0f, 0f, 0f, 0f, -0.45f, -0.45f, 4.5f, 0.9f, 0.9f);
    }

    private static void addAntlerRight(PartDefinition head) {
        PartDefinition a = head.addOrReplaceChild("antler_r", CubeListBuilder.create(), PartPose.offsetAndRotation(-3f, -4.4f, 0f, 0.093f, -0.32f, -1.274f));
        cube(a, "burr", -0.908f, 0.319f, 0.273f, 0.281f, 0.182f, 1.285f, -1.3f, -1.3f, -1.3f, 2.6f, 2.6f, 2.6f);
        cube(a, "c0", 0.454f, 0.635f, -2.723f, 0.44f, 0.119f, 0.056f, -1.357f, -2.173f, -3.539f, 1.715f, 1.715f, 5.264f);
        cube(a, "c1", 0.635f, -1.27f, 2.723f, 0.654f, 0f, 0f, -1.285f, -2.474f, -1.552f, 1.753f, 2.134f, 5.282f);
        cube(a, "c2", 0.635f, 0f, 0f, 0.087f, 0f, 0f, -1.216f, -2.264f, -1.724f, 1.525f, 1.715f, 2.722f);
        addBrow(a, -1f);
        PartDefinition t1 = a.addOrReplaceChild("tine_1", CubeListBuilder.create(), PartPose.offsetAndRotation(1.419f, 0.494f, -5.554f, -0.502f, -0.349f, 1.083f));
        cube(t1, "c0", 0.062f, 0.679f, 1.111f, -0.698f, 0f, 0f, -0.592f, -1.441f, -1.166f, 0.629f, 0.907f, 1.962f);
        cube(t1, "c1", 0f, -0.741f, -1.79f, -0.525f, 0.076f, -0.044f, -0.578f, -1.257f, -1.166f, 0.6f, 0.6f, 1.839f);
        cube(t1, "c2", 0.062f, 0f, 0.062f, -0.262f, 0f, 0f, -0.578f, -1.348f, -1.166f, 0.6f, 0.722f, 1.839f);
        PartDefinition t2 = a.addOrReplaceChild("tine_2", CubeListBuilder.create(), PartPose.offsetAndRotation(2.36f, -1.361f, 0.817f, 1.158f, -0.045f, 1.484f));
        cube(t2, "c0", 0f, 2.269f, -0.908f, 1.117f, 0f, 0f, -0.774f, -3.353f, 0.635f, 0.55f, 3.893f, 3.085f);
        cube(t2, "c1", 0f, 0f, 0f, 0.812f, 0f, 0f, -0.774f, -2.958f, 0.635f, 0.55f, 2.831f, 3.086f);
        cube(t2, "c2", 0.726f, -1.906f, 0.817f, 0.253f, 0f, 0f, -1.5f, -2.695f, 0.907f, 0.55f, 2.124f, 2.813f);
        PartDefinition t3 = a.addOrReplaceChild("tine_3", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.272f, -2.904f, 5.808f, -0.093f, -0.329f, 0.44f));
        cube(t3, "c0", 0.272f, 0f, 0f, -0.086f, -0.015f, -0.174f, -1.919f, -1.545f, -1.724f, 2.477f, 0.55f, 5.445f);
        cube(t3, "c1", 0f, 0f, 0f, 0f, 0f, 0f, -0.523f, -0.32f, 0f, 1.5f, 0.55f, 5.627f);
        PartDefinition t5 = t3.addOrReplaceChild("tine_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.817f, -2.45f, 5.082f, 0.289f, -0.031f, 0.489f));
        cube(t5, "c0", 0.091f, 2.36f, -0.907f, 1.117f, 0f, 0f, -0.819f, -2.909f, 0f, 0.55f, 3.185f, 3.721f);
        cube(t5, "c1", 0.091f, 0f, 0.091f, 0.812f, 0f, 0f, -0.82f, -2.736f, 0.635f, 0.55f, 2.477f, 2.36f);
        cube(t5, "c2", 0.091f, -2.087f, 2.36f, 1.379f, 0f, 0f, -0.82f, -2.382f, 0.726f, 0.55f, 1.77f, 2.904f);
        PartDefinition t6 = t3.addOrReplaceChild("tine_6", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.363f, 2.36f, 5.627f, 0.014f, -0.261f, -0.054f));
        cube(t6, "c0", 0f, -1.361f, -1.18f, -0.515f, 0f, 0f, -1.606f, -1.636f, -1.452f, 2.124f, 0.55f, 2.269f);
        cube(t6, "c1", -0.181f, 0f, 0f, -0.909f, -0.054f, 0.069f, -1.325f, -1.727f, -1.724f, 1.56f, 0.55f, 4.356f);
        PartDefinition t4 = a.addOrReplaceChild("tine_4", CubeListBuilder.create(), PartPose.offsetAndRotation(5.082f, -5.808f, 7.079f, -0.366f, 0.101f, 1.005f));
        cube(t4, "c0", 0f, 5.264f, 0.181f, 1.309f, 0f, 0f, -0.774f, -2.818f, -1.18f, 0.55f, 3.185f, 3.993f);
        cube(t4, "c1", 0f, 1.815f, 0.726f, 1.92f, 0f, 0f, -0.774f, -2.818f, -0.363f, 0.55f, 3.185f, 3.176f);
        cube(t4, "c2", 0f, 0f, 0f, 1.571f, 0f, 0f, -0.774f, -2.423f, 0.091f, 0.55f, 2.124f, 2.722f);
        cube(t4, "c3", 0f, -1.906f, -0.272f, 1.091f, 0f, 0f, -0.774f, -2.141f, 0.181f, 0.55f, 1.56f, 2.541f);
        // Palm and drop tine, mirrored from the left antler.
        cube(t3, "palm", -0.68f, -1.27f, 2f, 0f, 0f, 0f, -2.25f, -0.375f, 0f, 4.5f, 0.75f, 3f);
        cube(a, "drop", -0.4f, -1f, -3f, 0f, 0f, 0f, -4.5f, -0.45f, -0.45f, 4.5f, 0.9f, 0.9f);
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

        addAntlerLeft(head);
        addAntlerRight(head);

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
        dropL.xScale = 0.6f + 0.8f * look.dropTineLeft;               // longer drop tine for higher value
        dropR.xScale = 0.6f + 0.8f * look.dropTineRight;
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
