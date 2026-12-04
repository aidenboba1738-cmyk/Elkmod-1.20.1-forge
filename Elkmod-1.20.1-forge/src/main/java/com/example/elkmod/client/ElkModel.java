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
// Texture sheet is 128x64 (see elk_*.png).
public class ElkModel extends EntityModel<ElkEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ElkMod.MOD_ID, "elk"), "main");

    private final ModelPart root, head, legFL, legFR, legBL, legBR, antlerL, antlerR;
    // Tine slots 0-6, in the order they appear as an elk grows: brow, bez, mid beam, rear beam, then the tips.
    private final ModelPart[] tinesL = new ModelPart[7];
    private final ModelPart[] tinesR = new ModelPart[7];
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
    }

    // One thin antler piece: its own part (so it can be rotated), holding a single box.
    private static void cube(PartDefinition parent, String name, float ox, float oy, float oz, float rx, float ry, float rz,
                             float bx, float by, float bz, float w, float h, float d) {
        parent.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(32, 36).addBox(bx, by, bz, w, h, d),
                PartPose.offsetAndRotation(ox, oy, oz, rx, ry, rz));
    }

    private static void addAntlerLeft(PartDefinition head) {
        PartDefinition a = head.addOrReplaceChild("antler_l", CubeListBuilder.create(), PartPose.offsetAndRotation(3f, -5.8f, 0f, 0.093f, 0.32f, 1.274f));
        cube(a, "burr", 1.362f, 0.478f, 0.409f, 0.281f, -0.182f, -1.285f, -1.8f, -1.8f, -1.8f, 3.6f, 3.6f, 3.6f);
        cube(a, "c0", -0.514f, 0.72f, -3.086f, 0.44f, -0.119f, -0.056f, -0.316f, -2.373f, -4.011f, 1.764f, 1.764f, 5.965f);
        cube(a, "c1", -0.72f, -1.44f, 3.085f, 0.654f, 0f, 0f, -0.439f, -2.692f, -1.759f, 1.803f, 2.195f, 5.986f);
        cube(a, "c2", -0.72f, 0f, 0f, 0.087f, 0f, 0f, -0.27f, -2.476f, -1.954f, 1.568f, 1.764f, 3.085f);
        PartDefinition t0 = a.addOrReplaceChild("tine_0", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.073f, 1.67f, -9.438f, 0.105f, 0.133f, -0.706f));
        cube(t0, "c0", 0f, 0.653f, 4.429f, -0.349f, 0f, 0f, -0.109f, -1.597f, -2.323f, 1.016f, 1.162f, 2.686f);
        cube(t0, "c1", 0f, 0f, 0f, 0f, 0f, 0f, -0.051f, -1.539f, 0.29f, 0.9f, 0.9f, 2.468f);
        cube(t0, "c2", 0f, -0.073f, -0.218f, -0.524f, 0f, 0f, -0.051f, -1.612f, -2.323f, 0.9f, 0.9f, 2.468f);
        PartDefinition t1 = a.addOrReplaceChild("tine_1", CubeListBuilder.create(), PartPose.offsetAndRotation(-1.67f, 0.581f, -6.534f, -0.502f, 0.349f, -1.083f));
        cube(t1, "c0", -0.073f, 0.799f, 1.307f, -0.698f, 0f, 0f, -0.167f, -1.873f, -1.372f, 0.987f, 1.423f, 2.309f);
        cube(t1, "c1", 0f, -0.871f, -2.105f, -0.525f, -0.076f, 0.044f, -0.123f, -1.575f, -1.372f, 0.9f, 0.9f, 2.163f);
        cube(t1, "c2", -0.073f, 0f, 0.073f, -0.262f, 0f, 0f, -0.123f, -1.728f, -1.372f, 0.9f, 1.133f, 2.163f);
        PartDefinition t2 = a.addOrReplaceChild("tine_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.674f, -1.543f, 0.926f, 1.158f, 0.045f, -1.484f));
        cube(t2, "c0", 0f, 2.571f, -1.029f, 1.117f, 0f, 0f, 0.057f, -2.393f, 0.72f, 1.016f, 1.597f, 3.497f);
        cube(t2, "c1", 0f, 0f, 0f, 0.812f, 0f, 0f, 0.116f, -2.329f, 0.72f, 0.9f, 1.162f, 3.497f);
        cube(t2, "c2", -0.823f, -2.16f, 0.926f, 0.253f, 0f, 0f, 0.938f, -2.301f, 1.028f, 0.9f, 0.9f, 3.188f);
        PartDefinition t3 = a.addOrReplaceChild("tine_3", CubeListBuilder.create(), PartPose.offsetAndRotation(0.309f, -3.291f, 6.582f, -0.093f, 0.329f, -0.44f));
        cube(t3, "c0", -0.309f, 0f, 0f, -0.086f, 0.015f, 0.174f, 0.263f, -2.166f, -1.954f, 1.016f, 1.452f, 6.171f);
        PartDefinition t5 = t3.addOrReplaceChild("tine_5", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.926f, -2.777f, 5.76f, 0.289f, 0.031f, -0.489f));
        cube(t5, "c0", -0.103f, 2.674f, -1.028f, 1.117f, 0f, 0f, 0.167f, -2.145f, 0f, 0.9f, 1.307f, 4.217f);
        cube(t5, "c1", -0.103f, 0f, 0.103f, 0.812f, 0f, 0f, 0.167f, -2.205f, 0.72f, 0.9f, 1.016f, 2.674f);
        cube(t5, "c2", -0.103f, -2.366f, 2.674f, 1.379f, 0f, 0f, 0.167f, -2.147f, 0.823f, 0.9f, 0.9f, 3.291f);
        PartDefinition t6 = t3.addOrReplaceChild("tine_6", CubeListBuilder.create(), PartPose.offsetAndRotation(0.411f, 2.674f, 6.377f, 0.014f, 0.261f, 0.054f));
        cube(t6, "c0", 0f, -1.543f, -1.337f, -0.515f, 0f, 0f, 0.167f, -2.124f, -1.646f, 0.9f, 1.162f, 2.571f);
        cube(t6, "c1", 0.206f, 0f, 0f, -0.909f, 0.054f, -0.069f, 0.167f, -2.096f, -1.954f, 0.9f, 0.9f, 4.937f);
        PartDefinition t4 = a.addOrReplaceChild("tine_4", CubeListBuilder.create(), PartPose.offsetAndRotation(-5.76f, -6.582f, 8.022f, -0.366f, -0.101f, -1.005f));
        cube(t4, "c0", 0f, 5.965f, 0.206f, 1.309f, 0f, 0f, -0.088f, -2.042f, -1.337f, 1.307f, 1.307f, 4.525f);
        cube(t4, "c1", 0f, 2.057f, 0.823f, 1.92f, 0f, 0f, 0.057f, -2.042f, -0.411f, 1.016f, 1.307f, 3.6f);
        cube(t4, "c2", 0f, 0f, 0f, 1.571f, 0f, 0f, 0.116f, -1.993f, 0.103f, 0.9f, 0.9f, 3.085f);
        cube(t4, "c3", 0f, -2.16f, -0.309f, 1.091f, 0f, 0f, 0.116f, -1.993f, 0.206f, 0.9f, 0.9f, 2.88f);
    }

    private static void addAntlerRight(PartDefinition head) {
        PartDefinition a = head.addOrReplaceChild("antler_r", CubeListBuilder.create(), PartPose.offsetAndRotation(-3f, -5.8f, 0f, 0.093f, -0.32f, -1.274f));
        cube(a, "burr", -1.362f, 0.478f, 0.409f, 0.281f, 0.182f, 1.285f, -1.8f, -1.8f, -1.8f, 3.6f, 3.6f, 3.6f);
        cube(a, "c0", 0.514f, 0.72f, -3.086f, 0.44f, 0.119f, 0.056f, -1.448f, -2.373f, -4.011f, 1.764f, 1.764f, 5.965f);
        cube(a, "c1", 0.72f, -1.44f, 3.085f, 0.654f, 0f, 0f, -1.365f, -2.692f, -1.759f, 1.803f, 2.195f, 5.986f);
        cube(a, "c2", 0.72f, 0f, 0f, 0.087f, 0f, 0f, -1.298f, -2.476f, -1.954f, 1.568f, 1.764f, 3.085f);
        PartDefinition t0 = a.addOrReplaceChild("tine_0", CubeListBuilder.create(), PartPose.offsetAndRotation(0.073f, 1.67f, -9.438f, 0.105f, -0.133f, 0.706f));
        cube(t0, "c0", 0f, 0.653f, 4.429f, -0.349f, 0f, 0f, -0.908f, -1.597f, -2.323f, 1.016f, 1.162f, 2.686f);
        cube(t0, "c1", 0f, 0f, 0f, 0f, 0f, 0f, -0.849f, -1.539f, 0.29f, 0.9f, 0.9f, 2.468f);
        cube(t0, "c2", 0f, -0.073f, -0.218f, -0.524f, 0f, 0f, -0.849f, -1.612f, -2.323f, 0.9f, 0.9f, 2.468f);
        PartDefinition t1 = a.addOrReplaceChild("tine_1", CubeListBuilder.create(), PartPose.offsetAndRotation(1.67f, 0.581f, -6.534f, -0.502f, -0.349f, 1.083f));
        cube(t1, "c0", 0.073f, 0.799f, 1.307f, -0.698f, 0f, 0f, -0.82f, -1.873f, -1.372f, 0.987f, 1.423f, 2.309f);
        cube(t1, "c1", 0f, -0.871f, -2.105f, -0.525f, 0.076f, -0.044f, -0.777f, -1.575f, -1.372f, 0.9f, 0.9f, 2.163f);
        cube(t1, "c2", 0.073f, 0f, 0.073f, -0.262f, 0f, 0f, -0.777f, -1.728f, -1.372f, 0.9f, 1.133f, 2.163f);
        PartDefinition t2 = a.addOrReplaceChild("tine_2", CubeListBuilder.create(), PartPose.offsetAndRotation(2.674f, -1.543f, 0.926f, 1.158f, -0.045f, 1.484f));
        cube(t2, "c0", 0f, 2.571f, -1.029f, 1.117f, 0f, 0f, -1.074f, -2.393f, 0.72f, 1.016f, 1.597f, 3.497f);
        cube(t2, "c1", 0f, 0f, 0f, 0.812f, 0f, 0f, -1.016f, -2.329f, 0.72f, 0.9f, 1.162f, 3.497f);
        cube(t2, "c2", 0.823f, -2.16f, 0.926f, 0.253f, 0f, 0f, -1.838f, -2.301f, 1.028f, 0.9f, 0.9f, 3.188f);
        PartDefinition t3 = a.addOrReplaceChild("tine_3", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.309f, -3.291f, 6.582f, -0.093f, -0.329f, 0.44f));
        cube(t3, "c0", 0.309f, 0f, 0f, -0.086f, -0.015f, -0.174f, -1.28f, -2.166f, -1.954f, 1.016f, 1.452f, 6.171f);
        PartDefinition t5 = t3.addOrReplaceChild("tine_5", CubeListBuilder.create(), PartPose.offsetAndRotation(0.926f, -2.777f, 5.76f, 0.289f, -0.031f, 0.489f));
        cube(t5, "c0", 0.103f, 2.674f, -1.028f, 1.117f, 0f, 0f, -1.067f, -2.145f, 0f, 0.9f, 1.307f, 4.217f);
        cube(t5, "c1", 0.103f, 0f, 0.103f, 0.812f, 0f, 0f, -1.067f, -2.205f, 0.72f, 0.9f, 1.016f, 2.674f);
        cube(t5, "c2", 0.103f, -2.366f, 2.674f, 1.379f, 0f, 0f, -1.067f, -2.147f, 0.823f, 0.9f, 0.9f, 3.291f);
        PartDefinition t6 = t3.addOrReplaceChild("tine_6", CubeListBuilder.create(), PartPose.offsetAndRotation(-0.411f, 2.674f, 6.377f, 0.014f, -0.261f, -0.054f));
        cube(t6, "c0", 0f, -1.543f, -1.337f, -0.515f, 0f, 0f, -1.067f, -2.124f, -1.646f, 0.9f, 1.162f, 2.571f);
        cube(t6, "c1", -0.206f, 0f, 0f, -0.909f, -0.054f, 0.069f, -1.067f, -2.096f, -1.954f, 0.9f, 0.9f, 4.937f);
        PartDefinition t4 = a.addOrReplaceChild("tine_4", CubeListBuilder.create(), PartPose.offsetAndRotation(5.76f, -6.582f, 8.022f, -0.366f, 0.101f, 1.005f));
        cube(t4, "c0", 0f, 5.965f, 0.206f, 1.309f, 0f, 0f, -1.219f, -2.042f, -1.337f, 1.307f, 1.307f, 4.525f);
        cube(t4, "c1", 0f, 2.057f, 0.823f, 1.92f, 0f, 0f, -1.074f, -2.042f, -0.411f, 1.016f, 1.307f, 3.6f);
        cube(t4, "c2", 0f, 0f, 0f, 1.571f, 0f, 0f, -1.016f, -1.993f, 0.103f, 0.9f, 0.9f, 3.085f);
        cube(t4, "c3", 0f, -2.16f, -0.309f, 1.091f, 0f, 0f, -1.016f, -1.993f, 0.206f, 0.9f, 0.9f, 2.88f);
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
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = 0.45f + headPitch * Mth.DEG_TO_RAD;
        float s = Mth.cos(limbSwing * 0.6662f) * 1.2f * limbSwingAmount;
        legFL.xRot = s;
        legBR.xRot = s;
        legFR.xRot = -s;
        legBL.xRot = -s;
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
        pose.pushPose();
        head.translateAndRotate(pose);
        // Grow or shrink the antlers around their base.
        pose.translate(0f, -5.8f / 16f, 0f);
        pose.scale(look.antlerScale, look.antlerScale, look.antlerScale);
        pose.translate(0f, 5.8f / 16f, 0f);
        antlerL.visible = true;
        antlerR.visible = true;
        antlerL.render(pose, buf, light, overlay, r * look.tintR, g * look.tintG, b * look.tintB, a);
        antlerR.render(pose, buf, light, overlay, r * look.tintR, g * look.tintG, b * look.tintB, a);
        pose.popPose();
    }
}
