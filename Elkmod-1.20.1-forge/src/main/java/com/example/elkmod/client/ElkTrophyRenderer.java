package com.example.elkmod.client;

import com.example.elkmod.block.ElkTrophyBlock;
import com.example.elkmod.block.ElkTrophyBlockEntity;
import com.example.elkmod.entity.ElkLook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

// Floor mount: the head on a short post on a wooden plinth.
// Wall mount: the head on a backing plaque, held out from the wall on a neck block, with the antlers
// rising up (and a little forward) so no part of the rack ever sweeps back into the wall.
// If the mount looks backwards on east or west walls, swap the sign in the rotation line.
public class ElkTrophyRenderer implements BlockEntityRenderer<ElkTrophyBlockEntity> {
    private static final float SCALE = 0.55f;
    // Moves the head's pivot (the model's coordinates are in blocks here) to the origin.
    private static final double PIVOT_Y = 0.8375, PIVOT_Z = 1.0125;

    private final ElkModel model;

    public ElkTrophyRenderer(BlockEntityRendererProvider.Context ctx) {
        this.model = new ElkModel(ctx.bakeLayer(ElkModel.LAYER));
    }

    // A wooden box with one corner at (x, y, z), drawn with the vanilla planks model.
    private static void wood(PoseStack pose, MultiBufferSource buffers, BlockState st, int light, int overlay,
                             double x, double y, double z, double sx, double sy, double sz) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale((float) sx, (float) sy, (float) sz);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(st, pose, buffers, light, overlay);
        pose.popPose();
    }

    @Override
    public void render(ElkTrophyBlockEntity be, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof ElkTrophyBlock)) return;
        Direction facing = state.getValue(ElkTrophyBlock.FACING);
        boolean wall = state.getValue(ElkTrophyBlock.WALL);
        ElkLook look = be.getLook();
        BlockState planks = Blocks.DARK_OAK_PLANKS.defaultBlockState();

        pose.pushPose();
        pose.translate(0.5, wall ? 0.5 : 0.0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180f - facing.toYRot()));
        // From here on: +z points toward the wall (wall mount), -z is the way the mount faces.

        if (wall) {
            // Backing plaque, flush against the wall (its back face sits just in front of the wall surface).
            wood(pose, buffers, planks, light, overlay, -0.31, -0.41, 0.40, 0.62, 0.82, 0.098);
            // Neck block that holds the head out from the plaque.
            wood(pose, buffers, planks, light, overlay, -0.10, -0.10, 0.17, 0.20, 0.20, 0.235);
            pose.translate(0, 0.0, 0.17);     // head pivot sits on the front of the neck block
        } else {
            wood(pose, buffers, planks, light, overlay, -0.375, 0.0, -0.375, 0.75, 0.10, 0.75);   // plinth
            wood(pose, buffers, planks, light, overlay, -0.09, 0.10, -0.09, 0.18, 0.30, 0.18);    // post
            pose.translate(0, 0.52, 0.10);    // head pivot above the post
        }

        pose.scale(-SCALE, -SCALE, SCALE);
        pose.translate(0, PIVOT_Y, PIVOT_Z);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(ElkRenderer.textureFor(look.coat)));
        model.renderWith(look, true, wall ? 2 : 1, pose, vc, light, overlay, 1f, 1f, 1f, 1f);
        pose.popPose();
    }
}
