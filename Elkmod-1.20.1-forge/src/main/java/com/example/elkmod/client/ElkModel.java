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

// Vanilla-style elk: stepped body, shaggy throat mane, cranium + long muzzle,
// leaf ears, three-piece legs with hooves, plus left and right antlers with 7 tine slots each.
// Which tines show depends on the genes. Texture sheet is 128x64 (see elk_*.png).
public class ElkModel extends EntityModel<ElkEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(ElkMod.MOD_ID, "elk"), "main");

    private final ModelPart root, head, legFL, legFR, legBL, legBR, antlerL, antlerR;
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
        for (int i = 0; i < 7; i++) {
            tinesL[i] = antlerL.getChild("tine_" + i);
            tinesR[i] = antlerR.getChild("tine_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // Deep front barrel, slimmer rear, so the elk has a vanilla-horse style stepped silhouette.
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5f, -5.5f, -12f, 11f, 11f, 15f)
                        .texOffs(52, 0).addBox(-5f, -5f, 3f, 10f, 10f, 9f),
                PartPose.offset(0f, 4.5f, 0f));

        // Neck with a dark throat mane hanging off the front.
        root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-3f, -14f, -3f, 6f, 14f, 6f)
                        .texOffs(52, 20).addBox(-2.5f, -13f, -5f, 5f, 11f, 2f),
                PartPose.offsetAndRotation(0f, 2f, -11f, 0.6f, 0f, 0f));

        // Cranium plus a long muzzle.
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(66, 20).addBox(-3f, -3f, -5f, 6f, 6f, 5f)
                        .texOffs(88, 20).addBox(-2f, -1f, -11f, 4f, 4f, 6f),
                PartPose.offsetAndRotation(0f, -9.5f, -19f, 0.45f, 0f, 0f));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(114, 0)
                .addBox(0f, -5f, -0.5f, 3f, 5f, 1f), PartPose.offsetAndRotation(2.5f, -2f, -2f, 0f, 0f, 0.7f));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(114, 6)
                .addBox(-3f, -5f, -0.5f, 3f, 5f, 1f), PartPose.offsetAndRotation(-2.5f, -2f, -2f, 0f, 0f, -0.7f));

        // Antlers: unchanged layout so genetics, tines and the trophy mount keep working.
        PartDefinition aL = head.addOrReplaceChild("antler_l", CubeListBuilder.create().texOffs(48, 36)
                .addBox(-1f, -16f, -1f, 2f, 16f, 2f), PartPose.offsetAndRotation(2f, -3f, -3f, -0.5f, 0f, 0.4f));
        PartDefinition aR = head.addOrReplaceChild("antler_r", CubeListBuilder.create().texOffs(56, 36)
                .addBox(-1f, -16f, -1f, 2f, 16f, 2f), PartPose.offsetAndRotation(-2f, -3f, -3f, -0.5f, 0f, -0.4f));
        float[] ty = {-2f, -4.5f, -7f, -9.5f, -12f, -14.5f, -16f};
        for (int i = 0; i < 7; i++) {
            aL.addOrReplaceChild("tine_" + i, CubeListBuilder.create().texOffs(64, 36)
                    .addBox(-0.5f, -6f, -0.5f, 1f, 6f, 1f), PartPose.offsetAndRotation(0f, ty[i], 0f, 0.8f, 0f, 0f));
            aR.addOrReplaceChild("tine_" + i, CubeListBuilder.create().texOffs(68, 36)
                    .addBox(-0.5f, -6f, -0.5f, 1f, 6f, 1f), PartPose.offsetAndRotation(0f, ty[i], 0f, 0.8f, 0f, 0f));
        }

        // Legs: thick upper leg, slim lower leg, dark hoof (14 tall in total, same as before).
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(0, 36).addBox(-2f, 0f, -2f, 4f, 7f, 4f)
                .texOffs(0, 47).addBox(-1.5f, 7f, -1.5f, 3f, 6f, 3f)
                .texOffs(0, 56).addBox(-2f, 13f, -2f, 4f, 1f, 4f);
        root.addOrReplaceChild("leg_fl", leg, PartPose.offset(-3.5f, 10f, -9f));
        root.addOrReplaceChild("leg_fr", leg, PartPose.offset(3.5f, 10f, -9f));
        root.addOrReplaceChild("leg_bl", leg, PartPose.offset(-3.5f, 10f, 9f));
        root.addOrReplaceChild("leg_br", leg, PartPose.offset(3.5f, 10f, 9f));

        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(108, 20)
                .addBox(-1.5f, 0f, 0f, 3f, 4f, 2f), PartPose.offsetAndRotation(0f, 0.5f, 12f, 0.4f, 0f, 0f));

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
        pose.translate(0f, -3f / 16f, -3f / 16f);
        pose.scale(look.antlerScale, look.antlerScale, look.antlerScale);
        pose.translate(0f, 3f / 16f, 3f / 16f);
        antlerL.visible = true;
        antlerR.visible = true;
        antlerL.render(pose, buf, light, overlay, r * look.tintR, g * look.tintG, b * look.tintB, a);
        antlerR.render(pose, buf, light, overlay, r * look.tintR, g * look.tintG, b * look.tintB, a);
        pose.popPose();
    }
}
