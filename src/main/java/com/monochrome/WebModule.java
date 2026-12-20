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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashSet;
import java.util.Set;

public final class WebModule {

    public static boolean enabled = false;

    public static boolean prediction = true;

    public static boolean autoTrap = false;

    public static boolean autoSwap = true;

    public enum TargetMode {

        PLAYER,

        MOB,

        BOTH
    }

    public static TargetMode targetMode =
        TargetMode.PLAYER;

    private static final double TARGET_RANGE = 4.5;

    private static final int CONFIRM_TICKS = 14;

    private static final Direction[] DIRECTIONS = {

        Direction.DOWN,

        Direction.NORTH,

        Direction.SOUTH,

        Direction.WEST,

        Direction.EAST,

        Direction.UP
    };

    private static final double[] PREDICTION_STEPS = {

        1.0,

        0.70,

        0.35,

        0.0
    };

    private static LivingEntity pendingTarget;

    private static BlockPos pendingWeb;

    private static BlockPos pendingBase;

    private static Object pendingLevel;

    private static int pendingTicks;

    private static boolean webObserved;

    private WebModule() {
    }

    public static void cycleTarget() {

        targetMode = switch (targetMode) {

            case PLAYER -> TargetMode.MOB;

            case MOB -> TargetMode.BOTH;

            case BOTH -> TargetMode.PLAYER;
        };

        clearPending();

        AutoTrap.clear();
    }

    public static String getTargetName() {

        return targetMode.name();
    }

    public static void tick(Minecraft mc) {

        MovementPrediction.tick(mc);

        if (!enabled
                || mc.player == null
                || mc.level == null) {

            clearPending();

            return;
        }

        if (pendingTarget == null
                || pendingWeb == null) {

            return;
        }

        if (mc.level != pendingLevel
                || !pendingTarget.isAlive()
                || pendingTarget.isRemoved()) {

            clearPending();

            return;
        }

        pendingTicks++;

        boolean present =
            mc.level.getBlockState(pendingWeb)
                .is(Blocks.COBWEB);

        if (present) {

            webObserved = true;

            boolean inside =
                pendingTarget.getBoundingBox()
                    .intersects(
                        new AABB(pendingWeb)
                    );

            if (inside) {

                message(

                    mc,

                    "Caught: "

                        + pendingTarget
                            .getDisplayName()
                            .getString()
                );

                if (autoTrap

                        && mc.level
                            .getBlockState(pendingBase)
                            .is(Blocks.COBWEB)) {

                    AutoTrap.watch(

                        mc,

                        pendingTarget,

                        pendingBase,

                        pendingWeb
                    );
                }

                clearPending();

                return;
            }
        }

        if (pendingTicks >= CONFIRM_TICKS) {

            if (webObserved) {

                message(

                    mc,

                    "Web placed, target missed."
                );

            } else {

                message(

                    mc,

                    "Web placement not confirmed."
                );
            }

            clearPending();
        }
    }

    public static void activate(Minecraft mc) {

        if (!enabled

                || mc.player == null

                || mc.level == null

                || mc.gameMode == null) {

            return;
        }

        LivingEntity target = findTarget(mc);

        if (target == null) {

            message(

                mc,

                "No visible "

                    + getTargetName()

                    + " target."
            );

            return;
        }

        int originalSlot =
            mc.player.getInventory()
                .getSelectedSlot();

        InteractionHand hand;

        int webSlot = -1;

        // First preference: main hand.
        if (mc.player.getMainHandItem()
                .is(Items.COBWEB)) {

            hand = InteractionHand.MAIN_HAND;

        // Second preference: offhand.
        } else if (mc.player.getOffhandItem()
                .is(Items.COBWEB)) {

            hand = InteractionHand.OFF_HAND;

        // Third preference: auto swap from hotbar.
        } else if (autoSwap) {

            webSlot = findWebSlot(mc);

            if (webSlot == -1) {

                message(

                    mc,

                    "No cobweb in hotbar."
                );

                return;
            }

            hand = InteractionHand.MAIN_HAND;

        } else {

            message(

                mc,

                "Hold a cobweb."
            );

            return;
        }

        try {

            if (webSlot != -1) {

                mc.player.getInventory()
                    .setSelectedSlot(webSlot);
            }

            performWebPlacement(

                mc,

                target,

                hand
            );

        } finally {

            // Always restore the selected hotbar slot.
            if (webSlot != -1

                    && mc.player != null) {

                mc.player.getInventory()
                    .setSelectedSlot(originalSlot);
            }
        }
    }

    private static int findWebSlot(
            Minecraft mc
    ) {

        for (int slot = 0; slot < 9; slot++) {

            var stack =
                mc.player.getInventory()
                    .getItem(slot);

            if (!stack.isEmpty()

                    && stack.is(Items.COBWEB)) {

                return slot;
            }
        }

        return -1;
    }

    private static void performWebPlacement(
            Minecraft mc,
            LivingEntity target,
            InteractionHand hand
    ) {

        BlockPos existingWeb =
            findIntersectingWeb(mc, target);

        if (existingWeb != null) {

            BlockPos upper =
                existingWeb.above();

            if (mc.level.getBlockState(upper)
                    .is(Blocks.COBWEB)) {

                message(

                    mc,

                    "Target already has two webs."
                );

                if (autoTrap) {

                    AutoTrap.watch(

                        mc,

                        target,

                        existingWeb,

                        existingWeb
                    );
                }

                return;
            }

            BlockHitResult upperHit =
                findPlacement(mc, upper);

            if (upperHit == null) {

                message(

                    mc,

                    "Upper web unavailable."
                );

                return;
            }

            place(

                mc,

                target,

                upper,

                existingWeb,

                upperHit,

                hand
            );

            return;
        }

        Set<BlockPos> candidates =
            createCandidates(mc, target);

        for (BlockPos candidate : candidates) {

            if (!isValidDestination(

                    mc,

                    candidate
            )) {

                continue;
            }

            BlockHitResult hit =
                findPlacement(mc, candidate);

            if (hit == null) {

                continue;
            }

            place(

                mc,

                target,

                candidate,

                candidate,

                hit,

                hand
            );

            return;
        }

        message(

            mc,

            "No reachable web placement."
        );
    }

    private static Set<BlockPos> createCandidates(
            Minecraft mc,
            LivingEntity target
    ) {

        Set<BlockPos> candidates =
            new LinkedHashSet<>();

        if (prediction) {

            for (double step : PREDICTION_STEPS) {

                Vec3 predicted =
                    MovementPrediction.predict(

                        mc,

                        target,

                        step
                    );

                candidates.add(

                    BlockPos.containing(predicted)
                );
            }
        }

        candidates.add(target.blockPosition());

        AABB box = target.getBoundingBox();

        double y = box.minY + 0.05;

        double minX = box.minX + 0.05;

        double maxX = box.maxX - 0.05;

        double minZ = box.minZ + 0.05;

        double maxZ = box.maxZ - 0.05;

        candidates.add(

            BlockPos.containing(

                minX,

                y,

                minZ
            )
        );

        candidates.add(

            BlockPos.containing(

                maxX,

                y,

                minZ
            )
        );

        candidates.add(

            BlockPos.containing(

                minX,

                y,

                maxZ
            )
        );

        candidates.add(

            BlockPos.containing(

                maxX,

                y,

                maxZ
            )
        );

        return candidates;
    }

    private static boolean isValidDestination(
            Minecraft mc,
            BlockPos position
    ) {

        var state =
            mc.level.getBlockState(position);

        if (!state.canBeReplaced()) {

            return false;
        }

        return !mc.player.getBoundingBox()

            .intersects(

                new AABB(position)
            );
    }

    private static void place(
            Minecraft mc,
            LivingEntity target,
            BlockPos destination,
            BlockPos base,
            BlockHitResult hit,
            InteractionHand hand
    ) {

        var result =
            mc.gameMode.useItemOn(

                mc.player,

                hand,

                hit
            );

        if (!result.consumesAction()) {

            message(

                mc,

                "Interaction rejected."
            );

            return;
        }

        mc.player.swing(hand);

        pendingTarget = target;

        pendingWeb =
            destination.immutable();

        pendingBase =
            base.immutable();

        pendingLevel = mc.level;

        pendingTicks = 0;

        webObserved = false;

        String mode = prediction

            ? MovementPrediction.getMotionType(

                mc,

                target

            ).name()

            : "DIRECT";

        message(

            mc,

            "Tracking: " + mode
        );
    }

    private static LivingEntity findTarget(
            Minecraft mc
    ) {

        LivingEntity nearest = null;

        double bestDistance =
            TARGET_RANGE * TARGET_RANGE;

        Vec3 eye =
            mc.player.getEyePosition();

        Vec3 forward =
            mc.player.getViewVector(1.0F);

        var entities =
            mc.level.getEntitiesOfClass(

                LivingEntity.class,

                mc.player.getBoundingBox()
                    .inflate(TARGET_RANGE)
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

    private static BlockPos findIntersectingWeb(
            Minecraft mc,
            LivingEntity target
    ) {

        AABB box = target.getBoundingBox();

        BlockPos minimum =
            BlockPos.containing(

                box.minX + 0.001,

                box.minY + 0.001,

                box.minZ + 0.001
            );

        BlockPos maximum =
            BlockPos.containing(

                box.maxX - 0.001,

                box.minY + 0.45,

                box.maxZ - 0.001
            );

        for (BlockPos position :

                BlockPos.betweenClosed(

                    minimum,

                    maximum
                )) {

            if (mc.level.getBlockState(position)

                    .is(Blocks.COBWEB)

                    && box.intersects(

                        new AABB(position)
                    )) {

                return position.immutable();
            }
        }

        return null;
    }

    private static BlockHitResult findPlacement(
            Minecraft mc,
            BlockPos destination
    ) {

        if (!mc.level.getBlockState(destination)
                .canBeReplaced()) {

            return null;
        }

        Vec3 eye =
            mc.player.getEyePosition();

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

            BlockHitResult hit =
                mc.level.clip(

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

            if (!hit.getBlockPos()
                    .equals(support)) {

                continue;
            }

            if (hit.getDirection() != face) {

                continue;
            }

            return hit;
        }

        return null;
    }

    private static void clearPending() {

        pendingTarget = null;

        pendingWeb = null;

        pendingBase = null;

        pendingLevel = null;

        pendingTicks = 0;

        webObserved = false;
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
