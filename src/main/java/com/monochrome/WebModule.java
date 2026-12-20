package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class WebModule {

    public static boolean enabled = false;

    public static boolean prediction = true;

    private static final double PREDICTION_TICKS = 2.0;

    private static final double TARGET_RANGE = 4.5;

    public static void activate(Minecraft mc) {

        if (mc.player == null
                || mc.level == null
                || mc.gameMode == null) {
            return;
        }

        if (!mc.player.getMainHandItem().is(Items.COBWEB)) {

            message(mc, "Hold a cobweb in your main hand.");
            return;
        }

        Player target = findTarget(mc);

        if (target == null) {

            message(mc, "No visible target.");
            return;
        }

        Vec3 position = target.position();

        if (prediction) {

            Vec3 velocity = target.getDeltaMovement();

            double offsetX = Math.max(
                -0.75,
                Math.min(
                    0.75,
                    velocity.x * PREDICTION_TICKS
                )
            );

            double offsetZ = Math.max(
                -0.75,
                Math.min(
                    0.75,
                    velocity.z * PREDICTION_TICKS
                )
            );

            position = position.add(
                offsetX,
                0,
                offsetZ
            );
        }

        BlockPos placement = BlockPos.containing(position);

        // If a web already exists at the feet,
        // try the block immediately above it.
        if (mc.level.getBlockState(placement)
                .is(Blocks.COBWEB)) {

            placement = placement.above();
        }

        if (!mc.level.getBlockState(placement)
                .canBeReplaced()) {

            message(mc, "Placement blocked.");
            return;
        }

        if (!placeWeb(mc, placement)) {

            message(mc, "No reachable placement surface.");
        }
    }

    private static Player findTarget(Minecraft mc) {

        Player nearest = null;

        double bestDistance =
            TARGET_RANGE * TARGET_RANGE;

        Vec3 eye = mc.player.getEyePosition();

        Vec3 forward =
            mc.player.getViewVector(1.0F);

        for (Player player : mc.level.players()) {

            if (player == mc.player) {
                continue;
            }

            if (!player.isAlive()
                    || player.isSpectator()
                    || player.isInvisibleTo(mc.player)) {
                continue;
            }

            if (!mc.player.hasLineOfSight(player)) {
                continue;
            }

            Vec3 center =
                player.getBoundingBox().getCenter();

            Vec3 direction =
                center.subtract(eye).normalize();

            // Restrict targeting to a forward-facing cone.
            if (forward.dot(direction) < 0.82) {
                continue;
            }

            double distance =
                mc.player.distanceToSqr(player);

            if (distance < bestDistance) {

                nearest = player;
                bestDistance = distance;
            }
        }

        return nearest;
    }

    private static boolean placeWeb(
            Minecraft mc,
            BlockPos destination
    ) {

        Vec3 eye = mc.player.getEyePosition();

        double reach =
            mc.player.blockInteractionRange();

        for (Direction direction : Direction.values()) {

            BlockPos support =
                destination.relative(direction);

            if (mc.level.getBlockState(support)
                    .canBeReplaced()) {
                continue;
            }

            Direction face = direction.getOpposite();

            Vec3 hitPosition =
                Vec3.atCenterOf(support).add(
                    face.getStepX() * 0.499,
                    face.getStepY() * 0.499,
                    face.getStepZ() * 0.499
                );

            if (eye.distanceToSqr(hitPosition)
                    > reach * reach) {
                continue;
            }

            BlockHitResult hit = mc.level.clip(
                new ClipContext(
                    eye,
                    hitPosition,
                    ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.NONE,
                    mc.player
                )
            );

            if (hit.getType()
                    != HitResult.Type.BLOCK) {
                continue;
            }

            if (!hit.getBlockPos().equals(support)) {
                continue;
            }

            if (hit.getDirection() != face) {
                continue;
            }

            var result = mc.gameMode.useItemOn(
                mc.player,
                InteractionHand.MAIN_HAND,
                hit
            );

            if (result.consumesAction()) {

                mc.player.swing(
                    InteractionHand.MAIN_HAND
                );

                return true;
            }

            // Only one interaction attempt per press.
            return false;
        }

        return false;
    }

    private static void message(
            Minecraft mc,
            String text
    ) {
        if (mc.player != null) {

            mc.player.displayClientMessage(
                Component.literal("Web | " + text),
                true
            );
        }
    }
}
