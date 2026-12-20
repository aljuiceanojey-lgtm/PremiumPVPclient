package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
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

    public static boolean botTrap = false;

    public static boolean blockESP = true;

    public static boolean buildRoof = true;

    public enum BlockMode {
        STONE,
        ANY
    }

    public static BlockMode blockMode = BlockMode.ANY;

    private static final Direction[] SIDES = {

        Direction.NORTH,
        Direction.SOUTH,
        Direction.EAST,
        Direction.WEST
    };

    private static final List<BlockPos> plan =
        new ArrayList<>();

    private static final Map<BlockPos, Integer> attempts =
        new HashMap<>();

    private static LivingEntity target;

    private static Object activeLevel;

    private static BlockPos base;

    private static BlockPos selected;

    private static int activeTicks = 0;

    private static int placementCooldown = 0;

    private static String status = "IDLE";

    private static final int MAX_ACTIVE_TICKS = 140;

    private static final int RETRY_DELAY = 8;

    private static final DustParticleOptions BLACK =
        new DustParticleOptions(0x080808, 0.65F);

    private static final DustParticleOptions WHITE =
        new DustParticleOptions(0xFFFFFF, 0.85F);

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

        blockMode = blockMode == BlockMode.STONE
            ? BlockMode.ANY
            : BlockMode.STONE;
    }

    public static void clear() {

        target = null;

        activeLevel = null;

        base = null;

        selected = null;

        activeTicks = 0;

        placementCooldown = 0;

        plan.clear();

        attempts.clear();

        status = "IDLE";

        PlacementCamera.clear();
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
            || mc.level == null
            || entity == null
            || trapBase == null
            || webPosition == null) {
            return;
        }

        if (!entity.isAlive() || entity.isRemoved()) {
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

        activeLevel = mc.level;

        base = trapBase.immutable();

        createPlan();

        status = botTrap
            ? "BOT READY"
            : "MANUAL READY";
    }

    private static void createPlan() {

        plan.clear();

        if (base == null) {
            return;
        }

        for (Direction side : SIDES) {

            plan.add(
                base.relative(side).immutable()
            );
        }

        for (Direction side : SIDES) {

            plan.add(
                base.relative(side)
                    .above()
                    .immutable()
            );
        }

        if (buildRoof) {

            plan.add(
                base.above(2).immutable()
            );
        }
    }

    public static void tick(Minecraft mc) {

        if (!isActive()) {
            return;
        }

        if (!WebModule.enabled
            || !WebModule.autoTrap
            || mc.player == null
            || mc.level == null
            || mc.gameMode == null
            || activeLevel != mc.level
            || !mc.player.isAlive()
            || mc.player.isSpectator()
            || target.isRemoved()
            || !target.isAlive()) {

            clear();

            return;
        }

        if (mc.options.keyShift.isDown()) {

            clear();

            return;
        }

        if (mc.screen != null
            || !mc.isWindowActive()) {

            PlacementCamera.clear();

            return;
        }

        if (!mc.level.getBlockState(base)
            .is(Blocks.COBWEB)) {

            clear();

            return;
        }

        if (!target.getBoundingBox()
            .intersects(new AABB(base))) {

            clear();

            return;
        }

        if (WebModule.isBusy()) {

            status = "WAITING WEB";

            return;
        }

        activeTicks++;

        if (activeTicks > MAX_ACTIVE_TICKS) {

            clear();

            return;
        }

        if (placementCooldown > 0) {
            placementCooldown--;
        }

        int expectedSize = buildRoof ? 9 : 8;

        if (plan.size() != expectedSize) {

            createPlan();

            selected = null;
        }

        int completed = countCompleted(mc);

        if (completed >= plan.size()) {

            clear();

            status = "COMPLETE";

            return;
        }

        if (mc.player.isUsingItem()) {

            PlacementCamera.clear();

            status = "WAITING";

            return;
        }

        if (botTrap) {

            runAutomatic(mc, completed);

        } else {

            runManual(mc, completed);
        }

        if (blockESP && activeTicks % 5 == 0) {

            drawESP(mc);
        }
    }

    private static int countCompleted(Minecraft mc) {

        int count = 0;

        for (BlockPos pos : plan) {

            if (isFilled(mc, pos)) {
                count++;
            }
        }

        return count;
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

    private static void runAutomatic(
        Minecraft mc,
        int completed
    ) {

        int slot = findBuildingSlot(mc);

        if (slot == -1) {

            selected = null;

            PlacementCamera.clear();

            status = "NO BLOCKS";

            return;
        }

        if (placementCooldown > 0) {
            return;
        }

        Candidate candidate = null;

        /*
         * Keep aiming at the current placement rather
         * than switching candidates every tick.
         */

        if (selected != null
            && plan.contains(selected)
            && canPlaceAt(mc, selected)) {

            BlockHitResult existingHit =
                PlacementCamera.findPlacement(
                    mc,
                    selected,
                    true
                );

            if (existingHit != null) {

                candidate = new Candidate(
                    selected,
                    existingHit,
                    0.0
                );
            }
        }

        if (candidate == null) {

            candidate = choosePlacement(mc);
        }

        if (candidate == null) {

            selected = null;

            PlacementCamera.clear();

            status = "MOVE / NEW ANGLE";

            return;
        }

        selected = candidate.destination();

        status = "AIMING "
            + completed
            + "/"
            + plan.size();

        BlockHitResult actualHit =
            PlacementCamera.aim(
                mc,
                candidate.hit()
            );

        if (actualHit == null) {
            return;
        }

        if (!PlacementCamera.matchesDestination(
            actualHit,
            selected
        )) {
            return;
        }

        if (!canPlaceAt(mc, selected)) {

            selected = null;

            PlacementCamera.clear();

            return;
        }

        place(
            mc,
            selected,
            actualHit,
            slot
        );

        selected = null;

        PlacementCamera.clear();
    }

    private static Candidate choosePlacement(
        Minecraft mc
    ) {

        Candidate best = null;

        double bestScore = Double.MAX_VALUE;

        Vec3 eye = mc.player.getEyePosition();

        for (BlockPos pos : plan) {

            if (!canPlaceAt(mc, pos)) {
                continue;
            }

            BlockHitResult hit =
                PlacementCamera.findPlacement(
                    mc,
                    pos,
                    true
                );

            if (hit == null) {
                continue;
            }

            int layer = pos.getY() - base.getY();

            double rotation =
                PlacementCamera.rotationCost(
                    mc,
                    hit.getLocation()
                );

            double distance =
                eye.distanceToSqr(hit.getLocation());

            /*
             * Prefer lower layers, nearby positions
             * and smaller camera movements.
             */

            double score =
                layer * 30.0
                + rotation * 0.30
                + distance * 0.65;

            if (score < bestScore) {

                bestScore = score;

                best = new Candidate(
                    pos,
                    hit,
                    score
                );
            }
        }

        return best;
    }

    private static void runManual(
        Minecraft mc,
        int completed
    ) {

        PlacementCamera.clear();

        selected = null;

        status = "MANUAL "
            + completed
            + "/"
            + plan.size();

        if (!(mc.hitResult instanceof BlockHitResult hit)) {
            return;
        }

        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }

        BlockPos destination =
            hit.getBlockPos()
                .relative(hit.getDirection());

        if (!plan.contains(destination)) {
            return;
        }

        if (!canPlaceAt(mc, destination)) {
            return;
        }

        selected = destination.immutable();

        if (placementCooldown > 0) {
            return;
        }

        int slot = findBuildingSlot(mc);

        if (slot == -1) {

            status = "NO BLOCKS";

            return;
        }

        BlockHitResult verified =
            PlacementCamera.getCrosshairHit(
                mc,
                hit
            );

        if (verified == null) {
            return;
        }

        place(
            mc,
            destination,
            verified,
            slot
        );
    }

    private static boolean canPlaceAt(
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

        Integer previousAttempt = attempts.get(pos);

        if (previousAttempt != null
            && activeTicks - previousAttempt
                < RETRY_DELAY) {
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

        for (LivingEntity entity :
            mc.level.getEntitiesOfClass(
                LivingEntity.class,
                box
            )) {

            if (entity.isAlive()
                && !entity.isSpectator()) {
                return false;
            }
        }

        return true;
    }

    private static void place(
        Minecraft mc,
        BlockPos destination,
        BlockHitResult hit,
        int slot
    ) {

        if (!PlacementCamera.canOperate(mc)) {
            return;
        }

        if (mc.player.isUsingItem()) {
            return;
        }

        if (!canPlaceAt(mc, destination)) {
            return;
        }

        if (!PlacementCamera.matchesDestination(
            hit,
            destination
        )) {
            return;
        }

        BlockHitResult verified =
            PlacementCamera.getCrosshairHit(
                mc,
                hit
            );

        if (verified == null) {
            return;
        }

        if (mc.level.getBlockState(
            verified.getBlockPos()
        ).hasBlockEntity()) {
            return;
        }

        if (slot < 0 || slot > 8) {
            return;
        }

        ItemStack stack =
            mc.player.getInventory().getItem(slot);

        if (!isSuitableBlock(mc, stack)) {
            return;
        }

        int previousSlot =
            mc.player.getInventory().getSelectedSlot();

        attempts.put(
            destination.immutable(),
            activeTicks
        );

        try {

            if (previousSlot != slot) {

                mc.player.getInventory()
                    .setSelectedSlot(slot);
            }

            var result = mc.gameMode.useItemOn(
                mc.player,
                InteractionHand.MAIN_HAND,
                verified
            );

            if (result.consumesAction()) {

                mc.player.swing(
                    InteractionHand.MAIN_HAND
                );

                status = "PLACING";
            }

        } finally {

            if (previousSlot != slot) {

                mc.player.getInventory()
                    .setSelectedSlot(previousSlot);
            }
        }

        placementCooldown = 1;
    }

    private static int findBuildingSlot(Minecraft mc) {

        for (int slot = 0; slot < 9; slot++) {

            ItemStack stack =
                mc.player.getInventory().getItem(slot);

            if (stack.is(Items.STONE)
                && !stack.isEmpty()) {

                return slot;
            }
        }

        if (blockMode == BlockMode.STONE) {
            return -1;
        }

        for (int slot = 0; slot < 9; slot++) {

            ItemStack stack =
                mc.player.getInventory().getItem(slot);

            if (isSuitableBlock(mc, stack)) {

                return slot;
            }
        }

        return -1;
    }

    private static boolean isSuitableBlock(
        Minecraft mc,
        ItemStack stack
    ) {

        if (stack == null || stack.isEmpty()) {
            return false;
        }

        if (blockMode == BlockMode.STONE) {
            return stack.is(Items.STONE);
        }

        if (!(stack.getItem() instanceof BlockItem item)) {
            return false;
        }

        Block block = item.getBlock();

        if (block instanceof FallingBlock) {
            return false;
        }

        if (block == Blocks.TNT
            || block == Blocks.COBWEB
            || block == Blocks.CACTUS
            || block == Blocks.MAGMA_BLOCK
            || block == Blocks.SLIME_BLOCK
            || block == Blocks.HONEY_BLOCK) {
            return false;
        }

        var state = block.defaultBlockState();

        if (state.hasBlockEntity()) {
            return false;
        }

        return state.isCollisionShapeFullBlock(
            mc.level,
            base
        );
    }

    private static void drawESP(Minecraft mc) {

        for (BlockPos pos : plan) {

            if (isFilled(mc, pos)) {
                continue;
            }

            boolean highlighted =
                selected != null
                && selected.equals(pos);

            DustParticleOptions color =
                highlighted ? WHITE : BLACK;

            double minX = pos.getX() + 0.06;

            double minY = pos.getY() + 0.06;

            double minZ = pos.getZ() + 0.06;

            double maxX = pos.getX() + 0.94;

            double maxY = pos.getY() + 0.94;

            double maxZ = pos.getZ() + 0.94;

            particle(mc, color, minX, minY, minZ);
            particle(mc, color, maxX, minY, minZ);
            particle(mc, color, minX, minY, maxZ);
            particle(mc, color, maxX, minY, maxZ);

            particle(mc, color, minX, maxY, minZ);
            particle(mc, color, maxX, maxY, minZ);
            particle(mc, color, minX, maxY, maxZ);
            particle(mc, color, maxX, maxY, maxZ);
        }
    }

    private static void particle(
        Minecraft mc,
        DustParticleOptions color,
        double x,
        double y,
        double z
    ) {

        mc.level.addParticle(
            color,
            x,
            y,
            z,
            0.0,
            0.0,
            0.0
        );
    }

    private record Candidate(
        BlockPos destination,
        BlockHitResult hit,
        double score
    ) {
    }
}
