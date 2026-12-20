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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AutoTrap {

    public enum BlockMode {

        STONE,

        ANY
    }

    public static BlockMode blockMode = BlockMode.ANY;

    public static boolean botTrap = false;

    public static boolean blockESP = true;

    public static boolean buildRoof = true;

    private static final int MAX_TICKS = 100;

    private static final int RETRY_DELAY = 6;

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
        new DustParticleOptions(
            0x080808,
            0.65F
        );

    private static final DustParticleOptions WHITE =
        new DustParticleOptions(
            0xFFFFFF,
            0.70F
        );

    private static final List<BlockPos> plan =
        new ArrayList<>();

    private static final Map<BlockPos, Integer> attempts =
        new HashMap<>();

    private static LivingEntity target;

    private static BlockPos base;

    private static Object activeLevel;

    private static int age;

    private static int blockedTicks;

    private static String status = "IDLE";

    private AutoTrap() {
    }

    public static boolean isActive() {

        return target != null;
    }

    public static String getStatus() {

        return status;
    }

    public static String getBlockModeName() {

        return blockMode.name();
    }

    public static void cycleBlockMode() {

        blockMode = blockMode == BlockMode.ANY

            ? BlockMode.STONE

            : BlockMode.ANY;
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

        createPlan();

        status = botTrap
            ? "FAST BOT"
            : "MANUAL";

        message(
            mc,
            "Compact trap started."
        );
    }

    private static void createPlan() {

        plan.clear();

        // Four lower walls.
        for (Direction direction : SIDES) {

            plan.add(
                base.relative(direction)
            );
        }

        // Four upper walls.
        for (Direction direction : SIDES) {

            plan.add(
                base.relative(direction).above()
            );
        }

        // One center roof.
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

        if (mc.options.keyShift.isDown()) {

            message(mc, "Stopped.");

            clear();

            return;
        }

        if (mc.screen != null

                || !mc.isWindowActive()) {

            return;
        }

        if (!mc.player.isAlive()

                || !target.isAlive()

                || target.isRemoved()) {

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

        age++;

        if (age > MAX_TICKS) {

            message(
                mc,
                "Stopped. Remaining: "
                    + remaining(mc)
            );

            clear();

            return;
        }

        int gaps = remaining(mc);

        if (gaps == 0) {

            message(mc, "Trap completed!");

            clear();

            return;
        }

        status = (plan.size() - gaps)

            + "/"

            + plan.size();

        BlockPos bestPosition = null;

        BlockHitResult bestHit = null;

        double bestScore = Double.MAX_VALUE;

        for (BlockPos position : plan) {

            if (isFilled(mc, position)) {

                continue;
            }

            int lastAttempt =
                attempts.getOrDefault(
                    position,
                    -100
                );

            if (age - lastAttempt < RETRY_DELAY) {

                continue;
            }

            if (!canPlace(mc, position)) {

                continue;
            }

            BlockHitResult hit =
                findPlacement(mc, position);

            if (hit == null) {

                continue;
            }

            int layer =
                position.getY() - base.getY();

            double distance =
                mc.player.getEyePosition()
                    .distanceToSqr(
                        hit.getLocation()
                    );

            double score =

                layer * 25.0

                + distance;

            if (score < bestScore) {

                bestScore = score;

                bestPosition = position;

                bestHit = hit;
            }
        }

        if (blockESP && age % 5 == 0) {

            drawIndicators(
                mc,
                bestPosition
            );
        }

        if (!botTrap) {

            status = "MANUAL";

            manualPlacement(mc);

            return;
        }

        if (bestPosition == null
                || bestHit == null) {

            blockedTicks++;

            status = "MOVE CLOSER";

            if (blockedTicks == 12) {

                message(
                    mc,
                    "Move for a better placement angle."
                );
            }

            return;
        }

        blockedTicks = 0;

        int slot = findHotbarBlock(mc);

        if (slot == -1) {

            message(mc, "No building blocks.");

            clear();

            return;
        }

        place(
            mc,
            bestPosition,
            bestHit,
            slot
        );
    }

    private static void manualPlacement(
            Minecraft mc
    ) {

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

        int lastAttempt =
            attempts.getOrDefault(
                destination,
                -100
            );

        if (age - lastAttempt < RETRY_DELAY) {

            return;
        }

        int slot = findHotbarBlock(mc);

        if (slot == -1) {

            return;
        }

        place(
            mc,
            destination,
            hit,
            slot
        );
    }

    private static void place(
            Minecraft mc,
            BlockPos destination,
            BlockHitResult hit,
            int slot
    ) {

        if (!plan.contains(destination)) {

            return;
        }

        if (mc.player.isUsingItem()) {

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

        attempts.put(
            destination.immutable(),
            age
        );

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
            }

        } finally {

            mc.player.getInventory()
                .setSelectedSlot(previous);
        }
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

            BlockHitResult hit =
                mc.level.clip(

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

    private static boolean canPlace(
            Minecraft mc,
            BlockPos position
    ) {

        if (!mc.level.getBlockState(position)
                .canBeReplaced()) {

            return false;
        }

        AABB box = new AABB(position);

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
            BlockPos position
    ) {

        return mc.level.getBlockState(position)

            .isCollisionShapeFullBlock(

                mc.level,

                position
            );
    }

    private static int remaining(
            Minecraft mc
    ) {

        int count = 0;

        for (BlockPos position : plan) {

            if (!isFilled(mc, position)) {

                count++;
            }
        }

        return count;
    }

    private static int findHotbarBlock(
            Minecraft mc
    ) {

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
            BlockPos selected
    ) {

        for (BlockPos position : plan) {

            if (isFilled(mc, position)) {

                continue;
            }

            boolean active =
                position.equals(selected);

            var color = active ? WHITE : BLACK;

            for (int a = 0; a <= 1; a++) {

                for (int b = 0; b <= 1; b++) {

                    for (int c = 0; c <= 1; c++) {

                        mc.level.addParticle(

                            color,

                            position.getX()
                                + 0.05 + a * 0.90,

                            position.getY()
                                + 0.05 + b * 0.90,

                            position.getZ()
                                + 0.05 + c * 0.90,

                            0,

                            0,

                            0
                        );
                    }
                }
            }
        }
    }

    public static void clear() {

        plan.clear();

        attempts.clear();

        target = null;

        base = null;

        activeLevel = null;

        age = 0;

        blockedTicks = 0;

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
