package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class PlacementCamera {

    public static boolean cameraLock = true;

    private static Vec3 requestedPosition;

    private static int remainingTicks;

    private static final float ROTATION_SPEED = 35.0F;

    private PlacementCamera() {
    }

    public static void toggle() {

        cameraLock = !cameraLock;

        clear();
    }

    public static String getDisplayName() {

        return cameraLock
            ? "Camera: LOCK"
            : "Camera: FOLLOW";
    }

    public static void request(
            Vec3 position
    ) {

        if (cameraLock || position == null) {

            return;
        }

        requestedPosition = position;

        remainingTicks = 4;
    }

    public static void tick(
            Minecraft mc
    ) {

        if (mc.player == null
                || mc.level == null
                || mc.screen != null
                || !mc.isWindowActive()) {

            clear();

            return;
        }

        if (cameraLock) {

            clear();

            return;
        }

        if (mc.options.keyShift.isDown()) {

            clear();

            return;
        }

        if (requestedPosition == null
                || remainingTicks <= 0) {

            clear();

            return;
        }

        Vec3 eye =
            mc.player.getEyePosition();

        Vec3 difference =
            requestedPosition.subtract(eye);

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

        float targetPitch =
            (float) -Math.toDegrees(

                Math.atan2(
                    difference.y,
                    horizontal
                )
            );

        float currentYaw =
            mc.player.getYRot();

        float currentPitch =
            mc.player.getXRot();

        float yawDifference =
            Mth.wrapDegrees(
                targetYaw - currentYaw
            );

        float pitchDifference =
            targetPitch - currentPitch;

        float nextYaw = currentYaw

            + Mth.clamp(

                yawDifference,

                -ROTATION_SPEED,

                ROTATION_SPEED
            );

        float nextPitch = currentPitch

            + Mth.clamp(

                pitchDifference,

                -ROTATION_SPEED,

                ROTATION_SPEED
            );

        mc.player.setYRot(nextYaw);

        mc.player.setXRot(

            Mth.clamp(
                nextPitch,
                -90.0F,
                90.0F
            )
        );

        remainingTicks--;

        if (Math.abs(yawDifference) < 1.0F

                && Math.abs(pitchDifference) < 1.0F) {

            clear();
        }
    }

    public static void clear() {

        requestedPosition = null;

        remainingTicks = 0;
    }
}
