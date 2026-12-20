package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class AutoTrap {

    public enum BlockMode {
        STONE,
        ANY
    }

    public static BlockMode blockMode = BlockMode.ANY;

    public static boolean botTrap = false;
    public static boolean blockESP = true;
    public static boolean buildRoof = true;

    private static final int MAX_TICKS = 160;

    private static final int PLACE_DELAY = 3;

    private static final Direction[] SIDES = {

        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST
    };

    private static final Direction[] SUPPORTS = {

        Direction.DOWN,
        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST,
        Direction.UP
    };

    private static final DustParticleOptions BLACK =
        new DustParticleOptions(0x080808, 0.75F);

    private static final DustParticleOptions WHITE =
        new DustParticleOptions(0xFFFFFF, 0.75F);

    private static final List<BlockPos> plan =
        new ArrayList<>();

    private static LivingEntity target;

    private static BlockPos base;

    private static BlockPos pending;

    private static Object activeLevel;

    private static int age;

    private static int cooldown;

    private static int pendingAge;

    private static int movementTicks;

    private static int orbitDirection = 1;

    private static boolean moving;

    private static String status = "IDLE";

    private AutoTrap() {
    }

    public static void cycleBlockMode() {

        blockMode = blockMode == BlockMode.ANY

            ? BlockMode.STONE

            : BlockMode.ANY;
    }

    public static String getBlockModeName() {

        return blockMode.name();
    }

    public static boolean isActive() {

        return target != null;
    }

    public static String getStatus() {

        return status;
    }

    public static void watch(
            Minecraft mc,
            LivingEntity entity,
            BlockPos trapBase,
            BlockPos webPosition
    ) {

        if (!WebModule.enabled
                || !WebModule.autoTrap
                || mc.player == null
                || mc.level == null) {

            return;
        }

        if (!mc.level.getBlockState(trapBase)
                .is(Blocks.COBWEB)) {

            return;
        }

        if (!entity.getBoundingBox()
                .intersects(new AABB(trapBase))) {

            return;
        }

        clear();

        target = entity;

        base = trapBase.immutable();

        activeLevel = mc.level;

        createCompactPlan();

        status = botTrap
            ? "COMPACT BOT"
            : "MANUAL";

        message(
            mc,
            "Compact trap: "
                + plan.size()
                + " positions."
        );
    }

    private static void createCompactPlan() {

        plan.clear();

        // FOUR LOWER WALLS ONLY.
        for (Direction side : SIDES) {

            plan.add(
                base.relative(side)
            );
        }

        // FOUR UPPER WALLS ONLY.
        for (Direction side : SIDES) {

            plan.add(
                base.relative(side).above()
            );
        }

        // ONE CENTER ROOF ONLY.
        if (buildRoof) {

            plan.add(
                base.above(2)
            );
        }
    }

    public static void tick(Minecraft mc) {

        if (target == null) {

            return;
        }

        if (!WebModule.enabled
                || !WebModule.autoTrap
                || mc.player == null
                || mc.level == null
                || mc.gameMode == null
                || activeLevel != mc.level) {

            clear();

            return;
        }

        // Emergency stop.
        if (mc.options.keyShift.isDown()) {

            message(mc, "Stopped.");

            clear();

            return;
        }

        if (mc.screen != null) {

            releaseMovement(mc);

            return;
        }

        if (!target.isAlive()
                || target.isRemoved()
                || !mc.player.isAlive()) {

            clear();

            return;
        }

        age++;

        if (age > MAX_TICKS) {

            message(
                mc,
                "Stopped. "
                    + remaining(mc)
                    + " positions unavailable."
            );

            clear();

            return;
        }

        if (!mc.level.getBlockState(base)
                .is(Blocks.COBWEB)) {

            message(mc, "Web removed.");

            clear();

            return;
        }

        if (!target.getBoundingBox()
                .intersects(new AABB(base))) {

            message(mc, "Target escaped.");

            clear();

            return;
        }

        if (mc.player.distanceToSqr(target) > 64.0) {

            message(mc, "Target too far.");

            clear();

            return;
        }

        if (cooldown > 0) {

            cooldown--;
        }

        if (pending != null) {

            pendingAge++;

            if (isFilled(mc, pending)) {

                pending = null;

                pendingAge = 0;

            } else if (pendingAge < 7) {

                return;

            } else {

                pending = null;

                pendingAge = 0;
            }
        }

        int gaps = remaining(mc);

        if (gaps == 0) {

            message(mc, "Compact trap completed!");

            clear();

            return;
        }

        BlockPos next = null;

        BlockHitResult nextHit = null;

        double bestDistance = Double.MAX_VALUE;

        int bestLayer = Integer.MAX_VALUE;

        for (BlockPos pos : plan) {

            if (isFilled(mc, pos)) {

                continue;
            }

            if (!canPlace(mc, pos)) {

                continue;
            }

            BlockHitResult hit =
                findPlacement(mc, pos);

            if (hit == null) {

                continue;
            }

            int layer =
                pos.getY() - base.getY();

            double distance =
                mc.player.getEyePosition()
                    .distanceToSqr(
                        hit.getLocation()
                    );

            if (layer < bestLayer

                    || (layer == bestLayer

                    && distance < bestDistance)) {

                bestLayer = layer;

                bestDistance = distance;

                next = pos;

                nextHit = hit;
            }
        }

        if (blockESP && age % 5 == 0) {

            drawIndicators(mc, next);
        }

        if (!botTrap) {

            releaseMovement(mc);

            status = "MANUAL";

            manualPlacement(mc);

            return;
        }

        if (findHotbarBlock(mc) == -1) {

            message(mc, "No building blocks.");

            clear();

            return;
        }

        if (next != null && nextHit != null) {

            releaseMovement(mc);

            int completed = plan.size() - gaps;

            status = completed
                + "/"
                + plan.size();

            lookAt(mc, nextHit.getLocation());

            if (cooldown == 0) {

                attemptPlacement(
                    mc,
                    next,
                    nextHit
                );
            }

            return;
        }

        // Avoid walking endlessly for a floating roof.
        if (buildRoof
                && gaps == 1
                && !isFilled(mc, base.above(2))
                && !hasSupport(mc, base.above(2))) {

            message(
                mc,
                "Walls complete. Roof needs support."
            );

            clear();

            return;
        }

        status = "REPOSITIONING";

        if (!moveAround(mc)) {

            message(
                mc,
                "No safe route."
            );

            clear();
        }
    }

    private static boolean hasSupport(
            Minecraft mc,
            BlockPos pos
    ) {

        for (Direction direction : SUPPORTS) {

            BlockPos neighbor =
                pos.relative(direction);

            var state =
                mc.level.getBlockState(neighbor);

            if (!state.isAir()
                    && !state.canBeReplaced()) {

                return true;
            }
        }

        return false;
    }

    private static void manualPlacement(
            Minecraft mc
    ) {

        if (cooldown > 0) {

            return;
        }

        if (!(mc.hitResult
                instanceof BlockHitResult hit)
                || hit.getType()
                    != HitResult.Type.BLOCK) {

            return;
        }

        BlockPos destination =
            hit.getBlockPos()
                .relative(hit.getDirection());

        if (!plan.contains(destination)) {

            return;
        }

        if (!canPlace(mc, destination)) {

            return;
        }

        attemptPlacement(
            mc,
            destination,
            hit
        );
    }

    private static void attemptPlacement(
            Minecraft mc,
            BlockPos destination,
            BlockHitResult hit
    ) {

        // Never build outside the compact plan.
        if (!plan.contains(destination)) {

            return;
        }

        int slot = findHotbarBlock(mc);

        if (slot < 0) {

            cooldown = 15;

            message(mc, "No suitable blocks.");

            return;
        }

        double reach =
            mc.player.blockInteractionRange();

        if (mc.player.getEyePosition()
                .distanceToSqr(hit.getLocation())
                > reach * reach) {

            return;
        }

        int previous =
            mc.player.getInventory()
                .getSelectedSlot();

        try {

            mc.player.getInventory()
                .setSelectedSlot(slot);

            var result =
                mc.gameMode.useItemOn(

                    mc.player,

                    InteractionHand.MAIN_HAND,

                    hit
                );

            if (result.consumesAction()) {

                mc.player.swing(
                    InteractionHand.MAIN_HAND
                );

                pending = destination.immutable();

                pendingAge = 0;
            }

        } finally {

            mc.player.getInventory()
                .setSelectedSlot(previous);
        }

        cooldown = PLACE_DELAY;
    }

    private static boolean moveAround(
            Minecraft mc
    ) {

        if (!mc.player.onGround()) {

            releaseMovement(mc);

            return true;
        }

        if (mc.player.isInWater()
                || mc.player.isInLava()) {

            releaseMovement(mc);

            return false;
        }

        movementTicks++;

        if (movementTicks % 35 == 0) {

            orbitDirection *= -1;
        }

        double centerX = base.getX() + 0.5;

        double centerZ = base.getZ() + 0.5;

        double dx =
            mc.player.getX() - centerX;

        double dz =
            mc.player.getZ() - centerZ;

        double distance = Math.sqrt(

            dx * dx + dz * dz
        );

        if (distance < 0.1) {

            return false;
        }

        double radialX = dx / distance;

        double radialZ = dz / distance;

        double radius = 2.8;

        for (int attempt = 0; attempt < 2; attempt++) {

            int sign = attempt == 0

                ? orbitDirection

                : -orbitDirection;

            double tangentX = -radialZ * sign;

            double tangentZ = radialX * sign;

            double correction = Math.max(

                -0.8,

                Math.min(

                    0.8,

                    radius - distance
                )
            );

            double moveX = tangentX

                + radialX * correction;

            double moveZ = tangentZ

                + radialZ * correction;

            double length = Math.sqrt(

                moveX * moveX

                + moveZ * moveZ
            );

            if (length < 0.001) {

                continue;
            }

            moveX /= length;

            moveZ /= length;

            if (!safeDirection(

                    mc,

                    moveX,

                    moveZ
            )) {

                continue;
            }

            orbitDirection = sign;

            float yaw = (float) Math.toDegrees(

                Math.atan2(-moveX, moveZ)
            );

            mc.player.setYRot(yaw);

            mc.player.setXRot(15F);

            mc.options.keyUp.setDown(true);

            moving = true;

            return true;
        }

        releaseMovement(mc);

        return false;
    }

    private static boolean safeDirection(
            Minecraft mc,
            double moveX,
            double moveZ
    ) {

        double x = mc.player.getX()
            + moveX * 0.7;

        double z = mc.player.getZ()
            + moveZ * 0.7;

        BlockPos feet = BlockPos.containing(

            x,

            mc.player.getY() + 0.01,

            z
        );

        var floor =
            mc.level.getBlockState(feet.below());

        if (!floor.isCollisionShapeFullBlock(

                mc.level,

                feet.below()
        )) {

            return false;
        }

        if (floor.is(Blocks.MAGMA_BLOCK)
                || floor.is(Blocks.CACTUS)) {

            return false;
        }

        if (!mc.level.getBlockState(feet)
                .isAir()) {

            return false;
        }

        if (!mc.level.getBlockState(feet.above())
                .isAir()) {

            return false;
        }

        return mc.level.noCollision(

            mc.player,

            mc.player.getBoundingBox().move(

                moveX * 0.7,

                0,

                moveZ * 0.7
            )
        );
    }

    private static void lookAt(
            Minecraft mc,
            Vec3 position
    ) {

        Vec3 eye = mc.player.getEyePosition();

        Vec3 delta = position.subtract(eye);

        double horizontal = Math.sqrt(

            delta.x * delta.x

            + delta.z * delta.z
        );

        float yaw = (float) Math.toDegrees(

            Math.atan2(-delta.x, delta.z)
        );

        float pitch = (float) -Math.toDegrees(

            Math.atan2(delta.y, horizontal)
        );

        mc.player.setYRot(yaw);

        mc.player.setXRot(pitch);
    }

    private static BlockHitResult findPlacement(
            Minecraft mc,
            BlockPos destination
    ) {

        Vec3 eye = mc.player.getEyePosition();

        double reach =
            mc.player.blockInteractionRange();

        for (Direction direction : SUPPORTS) {

            BlockPos support =
                destination.relative(direction);

            var state =
                mc.level.getBlockState(support);

            if (state.isAir()
                    || state.canBeReplaced()
                    || state.hasBlockEntity()) {

                continue;
            }

            Direction face =
                direction.getOpposite();

            Vec3 center =
                Vec3.atCenterOf(support);

            Vec3 position = center.add(

                face.getStepX() * 0.49,

                face.getStepY() * 0.49,

                face.getStepZ() * 0.49
            );

            if (eye.distanceToSqr(position)
                    > reach * reach) {

                continue;
            }

            BlockHitResult hit = mc.level.clip(

                new ClipContext(

                    eye,

                    position,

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

    private static boolean canPlace(
            Minecraft mc,
            BlockPos pos
    ) {

        if (!plan.contains(pos)) {

            return false;
        }

        if (!mc.level.getBlockState(pos)
                .canBeReplaced()) {

            return false;
        }

        AABB box = new AABB(pos);

        if (mc.player.getBoundingBox()
                .intersects(box)) {

            return false;
        }

        if (target.getBoundingBox()
                .intersects(box)) {

            return false;
        }

        return mc.level.getEntitiesOfClass(

            LivingEntity.class,

            box

        ).isEmpty();
    }

    private static boolean isFilled(
            Minecraft mc,
            BlockPos pos
    ) {

        var state = mc.level.getBlockState(pos);

        return state.isCollisionShapeFullBlock(

            mc.level,

            pos
        );
    }

    private static int remaining(
            Minecraft mc
    ) {

        int count = 0;

        for (BlockPos pos : plan) {

            if (!isFilled(mc, pos)) {

                count++;
            }
        }

        return count;
    }

    private static int findHotbarBlock(
            Minecraft mc
    ) {

        // Prefer stone.
        for (int slot = 0; slot < 9; slot++) {

            ItemStack stack =
                mc.player.getInventory()
                    .getItem(slot);

            if (!stack.isEmpty()

                    && stack.is(Items.STONE)) {

                return slot;
            }
        }

        if (blockMode == BlockMode.STONE) {

            return -1;
        }

        for (int slot = 0; slot < 9; slot++) {

            ItemStack stack =
                mc.player.getInventory()
                    .getItem(slot);

            if (stack.isEmpty()) {

                continue;
            }

            if (!(stack.getItem()
                    instanceof BlockItem item)) {

                continue;
            }

            var block = item.getBlock();

            if (block instanceof FallingBlock) {

                continue;
            }

            if (block == Blocks.TNT

                    || block == Blocks.COBWEB

                    || block == Blocks.CACTUS

                    || block == Blocks.MAGMA_BLOCK) {

                continue;
            }

            var state = block.defaultBlockState();

            if (state.hasBlockEntity()) {

                continue;
            }

            if (!state.isCollisionShapeFullBlock(

                    mc.level,

                    base
            )) {

                continue;
            }

            return slot;
        }

        return -1;
    }

    private static void drawIndicators(
            Minecraft mc,
            BlockPos next
    ) {

        for (BlockPos pos : plan) {

            if (isFilled(mc, pos)) {

                continue;
            }

            drawCube(

                mc,

                pos,

                pos.equals(next)
            );
        }
    }

    private static void drawCube(
            Minecraft mc,
            BlockPos pos,
            boolean selected
    ) {

        var color = selected ? WHITE : BLACK;

        double x = pos.getX();

        double y = pos.getY();

        double z = pos.getZ();

        for (int a = 0; a <= 1; a++) {

            for (int b = 0; b <= 1; b++) {

                for (int c = 0; c <= 1; c++) {

                    mc.level.addParticle(

                        color,

                        x + 0.05 + a * 0.90,

                        y + 0.05 + b * 0.90,

                        z + 0.05 + c * 0.90,

                        0,

                        0,

                        0
                    );
                }
            }
        }
    }

    private static void releaseMovement(
            Minecraft mc
    ) {

        if (moving) {

            mc.options.keyUp.setDown(false);

            moving = false;
        }
    }

    public static void clear() {

        Minecraft mc = Minecraft.getInstance();

        if (mc != null && mc.options != null) {

            releaseMovement(mc);
        }

        plan.clear();

        target = null;

        base = null;

        activeLevel = null;

        pending = null;

        pendingAge = 0;

        age = 0;

        cooldown = 0;

        movementTicks = 0;

        moving = false;

        status = "IDLE";
    }

    private static void message(
            Minecraft mc,
            String text
    ) {

        if (mc.player != null) {

            mc.player.displayClientMessage(

                Component.literal(

                    "BOT | " + text
                ),

                true
            );
        }
    }
}
