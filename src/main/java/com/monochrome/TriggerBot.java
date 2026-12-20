package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public final class TriggerBot {

    public static boolean enabled = false;

    public static boolean weaponOnly = true;

    public static boolean fullCooldown = true;

    public static boolean ignoreInvisible = true;

    public static boolean ignoreTeammates = true;

    public enum TargetMode {

        PLAYER,

        MOB,

        BOTH
    }

    public static TargetMode targetMode =
        TargetMode.PLAYER;

    private static int attackDelay = 0;

    private static String status = "OFF";

    private TriggerBot() {
    }

    public static void cycleTarget() {

        targetMode = switch (targetMode) {

            case PLAYER -> TargetMode.MOB;

            case MOB -> TargetMode.BOTH;

            case BOTH -> TargetMode.PLAYER;
        };
    }

    public static String getTargetName() {

        return targetMode.name();
    }

    public static String getStatus() {

        return status;
    }

    public static void tick(Minecraft mc) {

        if (!enabled) {

            attackDelay = 0;

            status = "OFF";

            return;
        }

        if (mc.player == null

                || mc.level == null

                || mc.gameMode == null) {

            status = "IDLE";

            return;
        }

        if (attackDelay > 0) {

            attackDelay--;
        }

        if (mc.screen != null

                || !mc.isWindowActive()

                || !mc.player.isAlive()

                || mc.player.isSpectator()) {

            status = "PAUSED";

            return;
        }

        // Avoid interfering with trap construction.
        if (AutoTrap.isActive()) {

            status = "BUILDING";

            return;
        }

        // Avoid interrupting item use.
        if (mc.player.isUsingItem()) {

            status = "USING ITEM";

            return;
        }

        // Avoid duplicate manual attacks.
        if (mc.options.keyAttack.isDown()) {

            status = "MANUAL";

            return;
        }

        ItemStack held =
            mc.player.getMainHandItem();

        if (weaponOnly && !isWeapon(held)) {

            status = "NO WEAPON";

            return;
        }

        // Only use the actual crosshair hit.
        if (!(mc.hitResult instanceof EntityHitResult hit)) {

            status = "READY";

            return;
        }

        if (!(hit.getEntity()
                instanceof LivingEntity target)) {

            return;
        }

        if (!validTarget(mc, target)) {

            status = "INVALID";

            return;
        }

        // Normal Minecraft interaction range.
        double reach =
            mc.player.entityInteractionRange();

        double distance =
            mc.player.getEyePosition()
                .distanceToSqr(hit.getLocation());

        if (distance > reach * reach) {

            status = "OUT OF RANGE";

            return;
        }

        if (!mc.player.hasLineOfSight(target)) {

            status = "BLOCKED";

            return;
        }

        if (attackDelay > 0) {

            status = "COOLDOWN";

            return;
        }

        float strength =
            mc.player.getAttackStrengthScale(0.0F);

        float requiredStrength =
            fullCooldown ? 1.0F : 0.90F;

        if (strength < requiredStrength) {

            status = "CHARGING";

            return;
        }

        mc.gameMode.attack(
            mc.player,
            target
        );

        mc.player.swing(
            InteractionHand.MAIN_HAND
        );

        attackDelay = 2;

        status = "ATTACK";
    }

    private static boolean validTarget(
            Minecraft mc,
            LivingEntity target
    ) {

        if (target == mc.player

                || !target.isAlive()

                || target.isRemoved()

                || target.isSpectator()) {

            return false;
        }

        if (ignoreInvisible

                && target.isInvisibleTo(mc.player)) {

            return false;
        }

        if (ignoreTeammates

                && mc.player.isAlliedTo(target)) {

            return false;
        }

        return switch (targetMode) {

            case PLAYER ->
                target instanceof Player;

            case MOB ->
                target instanceof Mob;

            case BOTH ->
                target instanceof Player

                    || target instanceof Mob;
        };
    }

    private static boolean isWeapon(
            ItemStack stack
    ) {

        if (stack.isEmpty()) {

            return false;
        }

        return stack.is(ItemTags.SWORDS)

            || stack.is(ItemTags.AXES)

            || stack.is(Items.MACE);
    }
}
