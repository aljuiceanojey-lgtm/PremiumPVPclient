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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoTrap {

    public enum BlockMode {

        STONE,
        ANY
    }

    public static BlockMode blockMode =
            BlockMode.ANY;

    private static final Direction[] SIDES = {

        Direction.NORTH,
        Direction.SOUTH,
        Direction.WEST,
        Direction.EAST
    };

    private static final DustParticleOptions BLACK =
        new DustParticleOptions(
            0x080808,
            0.75F
        );

    private static LivingEntity target;

    private static BlockPos base;

    private static BlockPos expectedWeb;

    private static Object activeLevel;

    private static int age;

    private static int cooldown;

    private static boolean confirmed;

    private static BlockPos lastAttempt;

    private static final int MAX_AGE = 120;

    private static final int CONFIRM_TIMEOUT = 20;

    private AutoTrap() {
    }

    public static void cycleBlockMode() {

        blockMode = blockMode == BlockMode.STONE

            ? BlockMode.ANY

            : BlockMode.STONE;
    }

    public static String getBlockModeName() {

        return blockMode.name();
    }

    public static boolean isActive() {

        return target != null && confirmed;
    }

    public static void watch(
            Minecraft mc,
            LivingEntity entity,
            BlockPos trapBase,
            BlockPos webPosition
    ) {

        clear();

        target = entity;

        base = trapBase.immutable();

        expectedWeb = webPosition.immutable();

        activeLevel = mc.level;

        age = 0;

        cooldown = 0;

        confirmed = false;
    }

    public static void clear() {

        target = null;

        base = null;

        expectedWeb = null;

        activeLevel = null;

        age = 0;

        cooldown = 0;

        confirmed = false;

        lastAttempt = null;
    }

    public static void tick(Minecraft mc) {

        if (!WebModule.enabled
                || !WebModule.autoTrap
                || mc.player == null
                || mc.level == null
                || mc.gameMode == null) {

            clear();

            return;
        }

        if (target == null || base == null) {

            return;
        }

        if (activeLevel != mc.level
                || !target.isAlive()
                || target.isRemoved()) {

            clear();

            return;
        }

        age++;

        if (age > MAX_AGE) {

            clear();

            return;
        }

        if (cooldown > 0) {

            cooldown--;
        }

        // Wait until the cobweb appears in the world.
        if (!confirmed) {

            if (mc.level.getBlockState(expectedWeb)
                    .is(Blocks.COBWEB)) {

                confirmed = true;

                message(mc, "Aim at a marked block.");

            } else {

                if (age > CONFIRM_TIMEOUT) {

                    message(mc, "Web not confirmed.");

                    clear();
                }

                return;
            }
        }

        // Stop if the base web disappears.
        if (!mc.level.getBlockState(base)
                .is(Blocks.COBWEB)) {

            clear();

            return;
        }

        // Stop after the target moves away.
        Vec3 center = Vec3.atCenterOf(base);

        double dx = target.getX() - center.x;

        double dz = target.getZ() - center.z;

        if (dx * dx + dz * dz > 2.25) {

            clear();

            return;
        }

        if (mc.screen != null) {

            return;
        }

        int available = 0;

        for (Direction direction : SIDES) {

            BlockPos candidate =
                base.relative(direction);

            if (!canSuggest(mc, candidate)) {

                continue;
            }

            available++;

            // Keep particle workload relatively low.
            if (age % 4 == 0) {

                drawMarker(mc, candidate);
            }
        }

        if (available == 0) {

            clear();

            return;
        }

        if (cooldown > 0) {

            return;
        }

        if (!(mc.hitResult
                instanceof BlockHitResult hit)
                || hit.getType()
                    != HitResult.Type.BLOCK) {

            lastAttempt = null;

            return;
        }

        // Use the real crosshair block face.
        BlockPos destination =
            hit.getBlockPos().relative(
                hit.getDirection()
            );

        if (!isTrapPosition(destination)) {

            lastAttempt = null;

            return;
        }

        if (!canSuggest(mc, destination)) {

            return;
        }

        if (destination.equals(lastAttempt)) {

            return;
        }

        double reach =
            mc.player.blockInteractionRange();

        if (mc.player.getEyePosition()
                .distanceToSqr(hit.getLocation())
                > reach * reach) {

            return;
        }

        int slot = findHotbarBlock(mc);

        if (slot == -1) {

            message(mc, "No suitable hotbar blocks.");

            cooldown = 20;

            return;
        }

        int previousSlot =
            mc.player.getInventory()
                .getSelectedSlot();

        lastAttempt = destination;

        try {

            mc.player.getInventory()
                .setSelectedSlot(slot);

            var result = mc.gameMode.useItemOn(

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
                .setSelectedSlot(previousSlot);
        }

        cooldown = 5;
    }

    private static boolean isTrapPosition(
            BlockPos position
    ) {

        for (Direction direction : SIDES) {

            if (base.relative(direction)
                    .equals(position)) {

                return true;
            }
        }

        return false;
    }

    private static boolean canSuggest(
            Minecraft mc,
            BlockPos position
    ) {

        if (!mc.level.getBlockState(position)
                .canBeReplaced()) {

            return false;
        }

        if (mc.level.getBlockState(position.below())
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

        return true;
    }

    private static int findHotbarBlock(
            Minecraft mc
    ) {

        // Prefer stone when available.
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

            if (!state.isCollisionShapeFullBlock(
                    mc.level,
                    base
            )) {

                continue;
            }

            if (state.hasBlockEntity()) {

                continue;
            }

            return slot;
        }

        return -1;
    }

    private static void drawMarker(
            Minecraft mc,
            BlockPos position
    ) {

        double x = position.getX();

        double y = position.getY() + 0.08;

        double z = position.getZ();

        // Four corners and edge midpoints.
        particle(mc, x + 0.08, y, z + 0.08);
        particle(mc, x + 0.92, y, z + 0.08);
        particle(mc, x + 0.08, y, z + 0.92);
        particle(mc, x + 0.92, y, z + 0.92);

        particle(mc, x + 0.50, y, z + 0.08);
        particle(mc, x + 0.50, y, z + 0.92);
        particle(mc, x + 0.08, y, z + 0.50);
        particle(mc, x + 0.92, y, z + 0.50);
    }

    private static void particle(
            Minecraft mc,
            double x,
            double y,
            double z
    ) {

        mc.level.addParticle(

            BLACK,

            x,
            y,
            z,

            0.0,
            0.0,
            0.0
        );
    }

    private static void message(
            Minecraft mc,
            String text
    ) {

        if (mc.player != null) {

            mc.player.displayClientMessage(

                Component.literal(
                    "TRAP | " + text
                ),

                true
            );
        }
    }
}
