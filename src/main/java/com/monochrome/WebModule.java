package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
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

    private static LivingEntity aimingTarget;

    private static Object aimingLevel;

    private static int aimingTicks = 0;

    private static boolean queuedSecondPress = false;

    private static LivingEntity pendingTarget;

    private static BlockPos pendingWeb;

    private static BlockPos pendingBase;

    private static Object pendingLevel;

    private static int pendingTicks = 0;

    private static boolean webObserved = false;

    private static final int MAX_AIM_TICKS = 22;

    private static final int CONFIRM_TICKS = 14;

    private WebModule() {
    }

    public static void cycleTarget() {

        targetMode = switch (targetMode) {
            case PLAYER -> TargetMode.MOB;
            case MOB -> TargetMode.BOTH;
            case BOTH -> TargetMode.PLAYER;
        };

        cancel();

        AutoTrap.clear();
    }

    public static String getTargetName() {
        return targetMode.name();
    }

    public static boolean isBusy() {

        return aimingTarget != null
            || pendingTarget != null;
    }

    public static boolean isAiming() {
        return aimingTarget != null;
    }

    public static void cancel() {

        clearAim();
        clearPending();

        queuedSecondPress = false;

        PlacementCamera.clear();
    }

    private static void clearAim() {

        aimingTarget = null;
        aimingLevel = null;
        aimingTicks = 0;

        PlacementCamera.clear();
    }

    private static void clearPending() {

        pendingTarget = null;
        pendingWeb = null;
        pendingBase = null;
        pendingLevel = null;

        pendingTicks = 0;
        webObserved = false;
    }

    public static void tick(Minecraft mc) {

        if (mc.player == null || mc.level == null) {

            cancel();

            MovementPrediction.clear();

            return;
        }

        if (!enabled) {

            cancel();

            MovementPrediction.clear();

            return;
        }

        MovementPrediction.tick(mc);

        if (!PlacementCamera.canOperate(mc)) {

            cancel();

            return;
        }

        if (pendingTarget != null) {
            checkPending(mc);
        }

        if (aimingTarget != null) {
            updateAim(mc);
        }
    }

    public static void activate(Minecraft mc) {

        if (!enabled) {
            return;
        }

        if (!PlacementCamera.canOperate(mc)) {
            return;
        }

        if (mc.player.isUsingItem()) {
            return;
        }

        if (isBusy()) {

            queuedSecondPress = true;

            message(mc, "Second web queued");

            return;
        }

        LivingEntity target = findTarget(mc);

        if (target == null) {

            message(mc, "No visible target");

            return;
        }

        if (!hasWeb(mc)) {

            message(mc, "No cobweb in hotbar");

            return;
        }

        beginAim(mc, target);
    }

    private static void beginAim(
        Minecraft mc,
        LivingEntity target
    ) {

        aimingTarget = target;

        aimingLevel = mc.level;

        aimingTicks = 0;

        PlacementCamera.clear();
    }

    private static void updateAim(Minecraft mc) {

        if (aimingTarget == null) {
            return;
        }

        if (aimingLevel != mc.level
            || !isValidTarget(mc, aimingTarget)
            || aimingTarget.isRemoved()
            || !mc.player.hasLineOfSight(aimingTarget)) {

            cancel();

            return;
        }

        if (mc.player.isUsingItem()) {

            cancel();

            return;
        }

        aimingTicks++;

        if (aimingTicks > MAX_AIM_TICKS) {

            message(mc, "WEB • No clear placement");

            cancel();

            return;
        }

        if (!hasWeb(mc)) {

            message(mc, "WEB • No cobweb");

            cancel();

            return;
        }

        LivingEntity target = aimingTarget;

        BlockPos existing = findExistingWeb(
            mc,
            target
        );

        BlockPos destination;

        BlockPos base;

        BlockHitResult plannedHit;

        if (existing != null) {

            base = existing;

            destination = existing.above();

            if (mc.level.getBlockState(destination)
                .is(Blocks.COBWEB)) {

                clearAim();

                queuedSecondPress = false;

                if (autoTrap) {

                    AutoTrap.watch(
                        mc,
                        target,
                        existing,
                        destination
                    );
                }

                message(mc, "WEB • Already double webbed");

                return;
            }

            if (!canUseDestination(mc, destination)) {
                PlacementCamera.clear();
                return;
            }

            plannedHit = PlacementCamera.findPlacement(
                mc,
                destination,
                true
            );

            if (plannedHit == null) {
                PlacementCamera.clear();
                return;
            }

        } else {

            Placement placement = findPredictedPlacement(
                mc,
                target
            );

            if (placement == null) {
                PlacementCamera.clear();
                return;
            }

            destination = placement.destination();

            base = destination;

            plannedHit = placement.hit();
        }

        BlockHitResult crosshair =
            PlacementCamera.aim(
                mc,
                plannedHit
            );

        if (crosshair == null) {
            return;
        }

        if (!PlacementCamera.matchesDestination(
            crosshair,
            destination
        )) {
            return;
        }

        if (!canUseDestination(mc, destination)) {
            return;
        }

        place(
            mc,
            target,
            destination,
            base,
            crosshair
        );
    }

    private static Placement findPredictedPlacement(
        Minecraft mc,
        LivingEntity target
    ) {

        Set<BlockPos> candidates =
            new LinkedHashSet<>();

        if (prediction) {

            double[] predictionSteps = {
                1.0,
                0.70,
                0.35,
                0.0
            };

            for (double step : predictionSteps) {

                Vec3 predicted =
                    MovementPrediction.predict(
                        mc,
                        target,
                        step
                    );

                candidates.add(
                    BlockPos.containing(
                        predicted.x,
                        target.getBoundingBox().minY
                            + 0.05,
                        predicted.z
                    )
                );
            }
        }

        AABB box = target.getBoundingBox();

        double y = box.minY + 0.05;

        candidates.add(
            BlockPos.containing(
                target.getX(),
                y,
                target.getZ()
            )
        );

        candidates.add(
            BlockPos.containing(
                box.minX + 0.04,
                y,
                box.minZ + 0.04
            )
        );

        candidates.add(
            BlockPos.containing(
                box.maxX - 0.04,
                y,
                box.minZ + 0.04
            )
        );

        candidates.add(
            BlockPos.containing(
                box.minX + 0.04,
                y,
                box.maxZ - 0.04
            )
        );

        candidates.add(
            BlockPos.containing(
                box.maxX - 0.04,
                y,
                box.maxZ - 0.04
            )
        );

        for (BlockPos candidate : candidates) {

            if (!canUseDestination(mc, candidate)) {
                continue;
            }

            BlockHitResult hit =
                PlacementCamera.findPlacement(
                    mc,
                    candidate,
                    true
                );

            if (hit == null) {
                continue;
            }

            return new Placement(
                candidate.immutable(),
                hit
            );
        }

        return null;
    }

    private static boolean canUseDestination(
        Minecraft mc,
        BlockPos destination
    ) {

        if (!mc.level.getBlockState(destination)
            .canBeReplaced()) {
            return false;
        }

        AABB blockBox = new AABB(destination);

        if (mc.player.getBoundingBox()
            .intersects(blockBox)) {
            return false;
        }

        return true;
    }

    private static void place(
        Minecraft mc,
        LivingEntity target,
        BlockPos destination,
        BlockPos base,
        BlockHitResult hit
    ) {

        if (!PlacementCamera.canOperate(mc)) {
            cancel();
            return;
        }

        if (PlacementCamera.getCrosshairHit(
            mc,
            hit
        ) == null) {
            return;
        }

        int previousSlot =
            mc.player.getInventory().getSelectedSlot();

        int webSlot = -1;

        InteractionHand hand;

        if (mc.player.getMainHandItem()
            .is(Items.COBWEB)) {

            hand = InteractionHand.MAIN_HAND;

        } else if (mc.player.getOffhandItem()
            .is(Items.COBWEB)) {

            hand = InteractionHand.OFF_HAND;

        } else {

            if (!autoSwap) {

                message(mc, "WEB • Hold a cobweb");

                cancel();

                return;
            }

            webSlot = findWebSlot(mc);

            if (webSlot == -1) {

                message(mc, "WEB • No cobweb");

                cancel();

                return;
            }

            hand = InteractionHand.MAIN_HAND;
        }

        boolean consumed = false;

        try {

            if (webSlot >= 0) {

                mc.player.getInventory()
                    .setSelectedSlot(webSlot);
            }

            var result = mc.gameMode.useItemOn(
                mc.player,
                hand,
                hit
            );

            consumed = result.consumesAction();

            if (consumed) {
                mc.player.swing(hand);
            }

        } finally {

            if (webSlot >= 0) {

                mc.player.getInventory()
                    .setSelectedSlot(previousSlot);
            }
        }

        clearAim();

        if (!consumed) {

            queuedSecondPress = false;

            message(mc, "WEB • Placement failed");

            return;
        }

        pendingTarget = target;

        pendingWeb = destination.immutable();

        pendingBase = base.immutable();

        pendingLevel = mc.level;

        pendingTicks = 0;

        webObserved = false;
    }

    private static void checkPending(Minecraft mc) {

        if (pendingTarget == null) {
            return;
        }

        if (pendingLevel != mc.level
            || pendingTarget.isRemoved()
            || !pendingTarget.isAlive()) {

            cancel();

            return;
        }

        pendingTicks++;

        boolean webPresent =
            mc.level.getBlockState(pendingWeb)
                .is(Blocks.COBWEB);

        boolean basePresent =
            mc.level.getBlockState(pendingBase)
                .is(Blocks.COBWEB);

        if (webPresent) {
            webObserved = true;
        }

        boolean touching =
            pendingTarget.getBoundingBox()
                .intersects(new AABB(pendingWeb))
            || pendingTarget.getBoundingBox()
                .intersects(new AABB(pendingBase));

        if (webPresent && basePresent && touching) {

            LivingEntity target = pendingTarget;

            BlockPos base = pendingBase;

            BlockPos web = pendingWeb;

            boolean second = queuedSecondPress;

            queuedSecondPress = false;

            clearPending();

            if (autoTrap) {

                AutoTrap.watch(
                    mc,
                    target,
                    base,
                    web
                );
            }

            if (second && target.isAlive()
                && hasWeb(mc)) {

                beginAim(mc, target);

            } else {

                message(mc, "WEB • Target caught");
            }

            return;
        }

        if (pendingTicks >= CONFIRM_TICKS) {

            if (webObserved) {

                message(mc, "WEB • Target moved");

            } else {

                message(mc, "WEB • Placement not observed");
            }

            cancel();
        }
    }

    private static BlockPos findExistingWeb(
        Minecraft mc,
        LivingEntity target
    ) {

        AABB box = target.getBoundingBox();

        BlockPos min = BlockPos.containing(
            box.minX + 0.01,
            box.minY + 0.01,
            box.minZ + 0.01
        );

        BlockPos max = BlockPos.containing(
            box.maxX - 0.01,
            box.minY + 0.70,
            box.maxZ - 0.01
        );

        for (BlockPos pos :
            BlockPos.betweenClosed(min, max)) {

            if (!mc.level.getBlockState(pos)
                .is(Blocks.COBWEB)) {
                continue;
            }

            if (box.intersects(new AABB(pos))) {
                return pos.immutable();
            }
        }

        return null;
    }

    private static LivingEntity findTarget(
        Minecraft mc
    ) {

        LivingEntity best = null;

        double bestDistance = Double.MAX_VALUE;

        Vec3 eye = mc.player.getEyePosition();

        Vec3 look = mc.player.getViewVector(1.0F);

        double range = Math.max(
            4.5,
            mc.player.blockInteractionRange()
        );

        for (LivingEntity entity :
            mc.level.getEntitiesOfClass(
                LivingEntity.class,
                mc.player.getBoundingBox()
                    .inflate(range)
            )) {

            if (!isValidTarget(mc, entity)) {
                continue;
            }

            if (!mc.player.hasLineOfSight(entity)) {
                continue;
            }

            Vec3 center =
                entity.getBoundingBox().getCenter();

            Vec3 towards = center.subtract(eye);

            if (towards.lengthSqr() < 0.001) {
                continue;
            }

            double alignment =
                look.dot(towards.normalize());

            if (alignment < 0.65) {
                continue;
            }

            double distance =
                mc.player.distanceToSqr(entity);

            if (distance > range * range) {
                continue;
            }

            if (distance < bestDistance) {

                bestDistance = distance;

                best = entity;
            }
        }

        return best;
    }

    private static boolean isValidTarget(
        Minecraft mc,
        LivingEntity entity
    ) {

        if (entity == null
            || entity == mc.player
            || !entity.isAlive()
            || entity.isRemoved()
            || entity.isSpectator()
            || entity.isInvisible()) {
            return false;
        }

        return switch (targetMode) {

            case PLAYER -> entity instanceof Player;

            case MOB -> entity instanceof Mob;

            case BOTH ->
                entity instanceof Player
                || entity instanceof Mob;
        };
    }

    private static boolean hasWeb(Minecraft mc) {

        if (mc.player.getMainHandItem()
            .is(Items.COBWEB)) {
            return true;
        }

        if (mc.player.getOffhandItem()
            .is(Items.COBWEB)) {
            return true;
        }

        return autoSwap && findWebSlot(mc) != -1;
    }

    private static int findWebSlot(Minecraft mc) {

        for (int slot = 0; slot < 9; slot++) {

            if (mc.player.getInventory()
                .getItem(slot)
                .is(Items.COBWEB)) {

                return slot;
            }
        }

        return -1;
    }

    private static void message(
        Minecraft mc,
        String text
    ) {

        if (mc.player == null) {
            return;
        }

        mc.player.displayClientMessage(
            Component.literal(text),
            true
        );
    }

    private record Placement(
        BlockPos destination,
        BlockHitResult hit
    ) {
    }
}
