package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class PlacementCamera {

    private static final float MAX_YAW_SPEED = 28.0F;
    private static final float MAX_PITCH_SPEED = 20.0F;

    private static final float ROTATION_FACTOR = 0.55F;

    private static boolean rotating = false;

    private static final Direction[] SUPPORT_ORDER = {
        Direction.DOWN,
        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST,
        Direction.UP
    };

    private PlacementCamera() {
    }

    public static boolean isRotating() {
        return rotating;
    }

    public static void clear() {
        rotating = false;
    }

    public static boolean canOperate(Minecraft mc) {

        return mc != null
            && mc.player != null
            && mc.level != null
            && mc.gameMode != null
            && mc.screen == null
            && mc.isWindowActive()
            && mc.player.isAlive()
            && !mc.player.isSpectator()
            && !mc.options.keyShift.isDown();
    }

    public static BlockHitResult findPlacement(
        Minecraft mc,
        BlockPos destination,
        boolean skipBlockEntities
    ) {

        if (!canOperate(mc) || destination == null) {
            return null;
        }

        if (!mc.level.getBlockState(destination)
            .canBeReplaced()) {
            return null;
        }

        Vec3 eye = mc.player.getEyePosition();

        double reach = mc.player.blockInteractionRange();

        BlockHitResult bestHit = null;

        double bestScore = Double.MAX_VALUE;

        for (Direction direction : SUPPORT_ORDER) {

            BlockPos support = destination.relative(direction);

            var state = mc.level.getBlockState(support);

            if (state.isAir() || state.canBeReplaced()) {
                continue;
            }

            if (skipBlockEntities && state.hasBlockEntity()) {
                continue;
            }

            Direction face = direction.getOpposite();

            Vec3 point = Vec3.atCenterOf(support).add(
                face.getStepX() * 0.499,
                face.getStepY() * 0.499,
                face.getStepZ() * 0.499
            );

            if (eye.distanceToSqr(point) > reach * reach) {
                continue;
            }

            BlockHitResult hit = mc.level.clip(
                new ClipContext(
                    eye,
                    point,
                    ClipContext.Block.OUTLINE,
                    ClipContext.Fluid.NONE,
                    mc.player
                )
            );

            if (hit.getType() != HitResult.Type.BLOCK) {
                continue;
            }

            if (!hit.getBlockPos().equals(support)) {
                continue;
            }

            if (hit.getDirection() != face) {
                continue;
            }

            double score = rotationCost(
                mc,
                hit.getLocation()
            );

            if (score < bestScore) {
                bestScore = score;
                bestHit = hit;
            }
        }

        return bestHit;
    }

    public static double rotationCost(
        Minecraft mc,
        Vec3 position
    ) {

        if (mc.player == null || position == null) {
            return Double.MAX_VALUE;
        }

        Vec3 eye = mc.player.getEyePosition();

        Vec3 difference = position.subtract(eye);

        double horizontal = Math.sqrt(
            difference.x * difference.x
            + difference.z * difference.z
        );

        float targetYaw = (float) Math.toDegrees(
            Math.atan2(
                -difference.x,
                difference.z
            )
        );

        float targetPitch = (float) -Math.toDegrees(
            Math.atan2(
                difference.y,
                horizontal
            )
        );

        float yawDifference = Mth.wrapDegrees(
            targetYaw - mc.player.getYRot()
        );

        float pitchDifference =
            targetPitch - mc.player.getXRot();

        return Math.sqrt(
            yawDifference * yawDifference
            + pitchDifference * pitchDifference
        );
    }

    public static BlockHitResult aim(
        Minecraft mc,
        BlockHitResult desiredHit
    ) {

        if (!canOperate(mc) || desiredHit == null) {
            clear();
            return null;
        }

        BlockHitResult current = getCrosshairHit(
            mc,
            desiredHit
        );

        if (current != null) {
            rotating = false;
            return current;
        }

        Vec3 eye = mc.player.getEyePosition();

        Vec3 position = desiredHit.getLocation();

        double reach = mc.player.blockInteractionRange();

        if (eye.distanceToSqr(position) > reach * reach) {
            clear();
            return null;
        }

        Vec3 difference = position.subtract(eye);

        double horizontal = Math.sqrt(
            difference.x * difference.x
            + difference.z * difference.z
        );

        float targetYaw = (float) Math.toDegrees(
            Math.atan2(
                -difference.x,
                difference.z
            )
        );

        float targetPitch = (float) -Math.toDegrees(
            Math.atan2(
                difference.y,
                horizontal
            )
        );

        targetPitch = Mth.clamp(
            targetPitch,
            -90.0F,
            90.0F
        );

        float yawDifference = Mth.wrapDegrees(
            targetYaw - mc.player.getYRot()
        );

        float pitchDifference =
            targetPitch - mc.player.getXRot();

        float yawStep = calculateStep(
            yawDifference,
            MAX_YAW_SPEED
        );

        float pitchStep = calculateStep(
            pitchDifference,
            MAX_PITCH_SPEED
        );

        mc.player.setYRot(
            mc.player.getYRot() + yawStep
        );

        mc.player.setXRot(
            Mth.clamp(
                mc.player.getXRot() + pitchStep,
                -90.0F,
                90.0F
            )
        );

        rotating = true;

        /*
         * Do not place during this rotation step.
         *
         * Wait until Minecraft updates its actual
         * crosshair on a subsequent frame/tick.
         */

        return null;
    }

    private static float calculateStep(
        float difference,
        float maximum
    ) {

        if (Math.abs(difference) < 0.45F) {
            return difference;
        }

        float step = difference * ROTATION_FACTOR;

        return Mth.clamp(
            step,
            -maximum,
            maximum
        );
    }

    public static BlockHitResult getCrosshairHit(
        Minecraft mc,
        BlockHitResult expected
    ) {

        if (!canOperate(mc) || expected == null) {
            return null;
        }

        if (!(mc.hitResult instanceof BlockHitResult actual)) {
            return null;
        }

        if (actual.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        if (!actual.getBlockPos().equals(
            expected.getBlockPos()
        )) {
            return null;
        }

        if (actual.getDirection()
            != expected.getDirection()) {
            return null;
        }

        Vec3 eye = mc.player.getEyePosition();

        double reach = mc.player.blockInteractionRange();

        if (eye.distanceToSqr(actual.getLocation())
            > reach * reach) {
            return null;
        }

        /*
         * Also verify the current player direction.
         * This prevents using an outdated crosshair hit
         * after the camera has already moved.
         */

        Vec3 end = eye.add(
            mc.player.getViewVector(1.0F).scale(reach)
        );

        BlockHitResult direct = mc.level.clip(
            new ClipContext(
                eye,
                end,
                ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE,
                mc.player
            )
        );

        if (direct.getType() != HitResult.Type.BLOCK) {
            return null;
        }

        if (!direct.getBlockPos().equals(
            actual.getBlockPos()
        )) {
            return null;
        }

        if (direct.getDirection()
            != actual.getDirection()) {
            return null;
        }

        return actual;
    }

    public static boolean matchesDestination(
        BlockHitResult hit,
        BlockPos destination
    ) {

        if (hit == null || destination == null) {
            return false;
        }

        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }

        return hit.getBlockPos()
            .relative(hit.getDirection())
            .equals(destination);
    }
}
