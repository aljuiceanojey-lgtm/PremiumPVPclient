package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public final class WebModule {

    public static boolean enabled = false;

    public static boolean prediction = true;

    public static boolean autoTrap = false;

    public enum TargetMode {

        PLAYER,
        MOB,
        BOTH
    }

    public static TargetMode targetMode =
            TargetMode.PLAYER;

    private static final double RANGE = 4.5;

    private static final double MAX_PREDICTION = 0.65;

    private static final Map<Integer, Vec3> positions =
            new HashMap<>();

    private static final Map<Integer, Vec3> movement =
            new HashMap<>();

    private static Object previousLevel;

    private static final Direction[] DIRECTIONS = {

        Direction.DOWN,
        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST,
        Direction.UP
    };

    private WebModule() {
    }

    public static void cycleTarget() {

        targetMode = switch (targetMode) {

            case PLAYER -> TargetMode.MOB;

            case MOB -> TargetMode.BOTH;

            case BOTH -> TargetMode.PLAYER;
        };

        AutoTrap.clear();
    }

    public static String getTargetName() {

        return targetMode.name();
    }

    public static void tick(Minecraft mc) {

        if (mc.level != previousLevel) {

            positions.clear();
            movement.clear();

            previousLevel = mc.level;
        }

        if (!enabled
                || !prediction
                || mc.player == null
                || mc.level == null) {

            positions.clear();
            movement.clear();

            return;
        }

        var entities = mc.level.getEntitiesOfClass(

            LivingEntity.class,

            mc.player.getBoundingBox().inflate(7.0)
        );

        Map<Integer, Vec3> current = new HashMap<>();

        for (LivingEntity entity : entities) {

            if (entity == mc.player
                    || !entity.isAlive()
                    || !validTargetType(entity)) {

                continue;
            }

            int id = entity.getId();

            Vec3 now = entity.position();

            Vec3 previous = positions.get(id);

            current.put(id, now);

            if (previous == null) {

                movement.put(id, Vec3.ZERO);

                continue;
            }

            Vec3 difference = now.subtract(previous);

            // Ignore large teleport-like movements.
            if (difference.lengthSqr() > 4.0) {

                movement.put(id, Vec3.ZERO);

                continue;
            }

            Vec3 oldVelocity =
                movement.getOrDefault(id, Vec3.ZERO);

            Vec3 horizontal = new Vec3(

                difference.x,

                0,

                difference.z
            );

            // Smooth recent movement.
            Vec3 smoothed = oldVelocity.scale(0.30)
                .add(horizontal.scale(0.70));

            if (horizontal.lengthSqr() < 0.0001) {

                smoothed = Vec3.ZERO;
            }

            movement.put(id, smoothed);
        }

        positions.clear();
        positions.putAll(current);

        movement.keySet().retainAll(current.keySet());
    }

    public static void activate(Minecraft mc) {

        if (!enabled
                || mc.player == null
                || mc.level == null
                || mc.gameMode == null) {

            return;
        }

        InteractionHand hand;

        if (mc.player.getMainHandItem()
                .is(Items.COBWEB)) {

            hand = InteractionHand.MAIN_HAND;

        } else if (mc.player.getOffhandItem()
                .is(Items.COBWEB)) {

            hand = InteractionHand.OFF_HAND;

        } else {

            message(mc, "Hold cobwebs in either hand.");

            return;
        }

        LivingEntity target = findTarget(mc);

        if (target == null) {

            message(
                mc,
                "No visible " + getTargetName() + " target."
            );

            return;
        }

        BlockPos feet = target.blockPosition();

        BlockPos destination = feet;

        boolean existingWeb =
            mc.level.getBlockState(feet)
                .is(Blocks.COBWEB);

        if (existingWeb) {

            destination = feet.above();

            if (mc.level.getBlockState(destination)
                    .is(Blocks.COBWEB)) {

                message(mc, "Target already has two webs.");

                if (autoTrap) {

                    AutoTrap.watch(
                        mc,
                        target,
                        feet,
                        feet
                    );
                }

                return;
            }

        } else if (prediction) {

            BlockPos predicted =
                predictPosition(mc, target);

            if (mc.level.getBlockState(predicted)
                    .canBeReplaced()) {

                destination = predicted;
            }
        }

        BlockHitResult hit =
            findPlacement(mc, destination);

        if (hit == null
                && !destination.equals(feet)
                && !existingWeb) {

            destination = feet;

            hit = findPlacement(mc, destination);
        }

        if (hit == null) {

            message(mc, "No valid placement surface.");

            return;
        }

        var result = mc.gameMode.useItemOn(

            mc.player,

            hand,

            hit
        );

        if (result.consumesAction()) {

            mc.player.swing(hand);

            message(
                mc,
                "Interaction sent: "
                    + target.getDisplayName().getString()
            );

            if (autoTrap) {

                BlockPos base = existingWeb
                    ? feet
                    : destination;

                AutoTrap.watch(
                    mc,
                    target,
                    base,
                    destination
                );
            }

        } else {

            message(mc, "Placement interaction rejected.");
        }
    }

    private static LivingEntity findTarget(
            Minecraft mc
    ) {

        LivingEntity nearest = null;

        double bestDistance = RANGE * RANGE;

        Vec3 eye = mc.player.getEyePosition();

        Vec3 forward =
            mc.player.getViewVector(1.0F);

        var entities = mc.level.getEntitiesOfClass(

            LivingEntity.class,

            mc.player.getBoundingBox().inflate(RANGE)
        );

        for (LivingEntity entity : entities) {

            if (entity == mc.player
                    || !entity.isAlive()
                    || entity.isSpectator()
                    || entity.isInvisibleTo(mc.player)) {

                continue;
            }

            if (!validTargetType(entity)) {
                continue;
            }

            double distance =
                mc.player.distanceToSqr(entity);

            if (distance >= bestDistance) {
                continue;
            }

            Vec3 center =
                entity.getBoundingBox().getCenter();

            Vec3 direction =
                center.subtract(eye).normalize();

            if (forward.dot(direction) < 0.65) {
                continue;
            }

            if (!mc.player.hasLineOfSight(entity)) {
                continue;
            }

            nearest = entity;

            bestDistance = distance;
        }

        return nearest;
    }

    private static boolean validTargetType(
            LivingEntity entity
    ) {

        return switch (targetMode) {

            case PLAYER ->
                entity instanceof Player;

            case MOB ->
                entity instanceof Mob;

            case BOTH ->
                entity instanceof Player
                    || entity instanceof Mob;
        };
    }

    private static BlockPos predictPosition(
            Minecraft mc,
            LivingEntity target
    ) {

        Vec3 position = target.position();

        Vec3 velocity = movement.getOrDefault(

            target.getId(),

            Vec3.ZERO
        );

        if (velocity.lengthSqr() < 0.0004) {

            return target.blockPosition();
        }

        Vec3 towardPlayer =
            mc.player.position().subtract(position);

        towardPlayer = new Vec3(

            towardPlayer.x,

            0,

            towardPlayer.z
        ).normalize();

        double directionalSpeed =
            velocity.dot(towardPlayer);

        double predictionTicks;

        if (directionalSpeed > 0.04) {

            // Approaching.
            predictionTicks = 1.5;

        } else if (directionalSpeed < -0.04) {

            // Retreating.
            predictionTicks = 2.0;

        } else {

            // Strafing.
            predictionTicks = 1.7;
        }

        Vec3 offset =
            velocity.scale(predictionTicks);

        if (offset.lengthSqr()
                > MAX_PREDICTION * MAX_PREDICTION) {

            offset = offset.normalize()
                .scale(MAX_PREDICTION);
        }

        return BlockPos.containing(

            position.x + offset.x,

            position.y,

            position.z + offset.z
        );
    }

    private static BlockHitResult findPlacement(
            Minecraft mc,
            BlockPos destination
    ) {

        if (!mc.level.getBlockState(destination)
                .canBeReplaced()) {

            return null;
        }

        Vec3 eye = mc.player.getEyePosition();

        double reach =
            mc.player.blockInteractionRange();

        for (Direction direction : DIRECTIONS) {

            BlockPos support =
                destination.relative(direction);

            var state =
                mc.level.getBlockState(support);

            if (state.isAir()
                    || state.canBeReplaced()) {

                continue;
            }

            Direction face =
                direction.getOpposite();

            Vec3 center =
                Vec3.atCenterOf(support);

            Vec3 hitPosition = center.add(

                face.getStepX() * 0.49,

                face.getStepY() * 0.49,

                face.getStepZ() * 0.49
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

            return hit;
        }

        return null;
    }

    private static void message(
            Minecraft mc,
            String text
    ) {

        if (mc.player != null) {

            mc.player.displayClientMessage(

                Component.literal(
                    "WEB | " + text
                ),

                true
            );
        }
    }
}
