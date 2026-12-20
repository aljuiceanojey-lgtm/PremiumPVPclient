package com.monochrome;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class MovementPrediction {

    private static final double TRACKING_RANGE = 9.0;

    private static final double MAX_OFFSET = 1.15;

    private static final Map<UUID, MotionData> history =
            new HashMap<>();

    private static Object previousLevel;

    private static int ticks;

    private MovementPrediction() {
    }

    public enum MotionType {

        STATIONARY,

        APPROACHING,

        RETREATING,

        STRAFING
    }

    private static final class MotionData {

        private Vec3 previousPosition;

        private Vec3 velocity = Vec3.ZERO;

        private Vec3 previousVelocity = Vec3.ZERO;

        private int lastSeen;

        private int samples;

        private int stoppedTicks;

        private MotionData(
                Vec3 position,
                int currentTick
        ) {

            previousPosition = position;

            lastSeen = currentTick;
        }

        private void update(
                Vec3 position,
                int currentTick
        ) {

            int elapsed = Math.max(
                1,
                currentTick - lastSeen
            );

            Vec3 difference =
                position.subtract(previousPosition)
                    .scale(1.0 / elapsed);

            previousPosition = position;

            lastSeen = currentTick;

            Vec3 horizontal = new Vec3(

                difference.x,

                0.0,

                difference.z
            );

            // Reset after unusually large movements.
            if (horizontal.lengthSqr() > 2.25
                    || elapsed > 4) {

                velocity = Vec3.ZERO;

                previousVelocity = Vec3.ZERO;

                samples = 0;

                stoppedTicks = 0;

                return;
            }

            previousVelocity = velocity;

            if (horizontal.lengthSqr() < 0.000025) {

                stoppedTicks++;

                if (stoppedTicks >= 2) {

                    velocity = Vec3.ZERO;

                } else {

                    velocity = velocity.scale(0.55);
                }

                return;
            }

            stoppedTicks = 0;

            // React more quickly to direction changes.
            if (velocity.dot(horizontal) < 0.0) {

                velocity = horizontal;

            } else {

                velocity = velocity.scale(0.35)
                    .add(horizontal.scale(0.65));
            }

            samples = Math.min(samples + 1, 20);
        }
    }

    public static void clear() {

        history.clear();

        ticks = 0;
    }

    public static void tick(Minecraft mc) {

        if (mc.level != previousLevel) {

            clear();

            previousLevel = mc.level;
        }

        if (mc.player == null
                || mc.level == null
                || !WebModule.enabled
                || !WebModule.prediction) {

            if (!history.isEmpty()) {

                clear();
            }

            return;
        }

        ticks++;

        var entities = mc.level.getEntitiesOfClass(

            LivingEntity.class,

            mc.player.getBoundingBox()
                .inflate(TRACKING_RANGE)
        );

        for (LivingEntity entity : entities) {

            if (entity == mc.player
                    || !entity.isAlive()
                    || entity.isSpectator()) {

                continue;
            }

            UUID id = entity.getUUID();

            MotionData data = history.get(id);

            if (data == null) {

                history.put(

                    id,

                    new MotionData(

                        entity.position(),

                        ticks
                    )
                );

            } else {

                data.update(

                    entity.position(),

                    ticks
                );
            }
        }

        if (ticks % 20 == 0) {

            history.entrySet().removeIf(

                entry -> ticks
                    - entry.getValue().lastSeen > 30
            );
        }
    }

    public static Vec3 getVelocity(
            LivingEntity target
    ) {

        MotionData data =
            history.get(target.getUUID());

        if (data != null && data.samples > 0) {

            return data.velocity;
        }

        Vec3 fallback =
            target.getDeltaMovement();

        return new Vec3(

            fallback.x,

            0.0,

            fallback.z
        );
    }

    public static MotionType getMotionType(
            Minecraft mc,
            LivingEntity target
    ) {

        Vec3 velocity = getVelocity(target);

        if (velocity.lengthSqr() < 0.0004) {

            return MotionType.STATIONARY;
        }

        Vec3 towardPlayer =
            mc.player.position()
                .subtract(target.position());

        towardPlayer = new Vec3(

            towardPlayer.x,

            0.0,

            towardPlayer.z
        ).normalize();

        double direction =
            velocity.normalize().dot(towardPlayer);

        if (direction > 0.45) {

            return MotionType.APPROACHING;
        }

        if (direction < -0.45) {

            return MotionType.RETREATING;
        }

        return MotionType.STRAFING;
    }

    public static double getPredictionTicks(
            Minecraft mc,
            LivingEntity target
    ) {

        Vec3 velocity = getVelocity(target);

        double speed = velocity.length();

        if (speed < 0.02) {

            return 0.0;
        }

        MotionType type =
            getMotionType(mc, target);

        double lead = switch (type) {

            case APPROACHING -> 2.6;

            case RETREATING -> 2.2;

            case STRAFING -> 1.8;

            case STATIONARY -> 0.0;
        };

        // Longer lead for faster movement.
        if (speed > 0.25) {

            lead += 0.45;
        }

        if (speed > 0.35) {

            lead += 0.25;
        }

        // Avoid excessive prediction at close range.
        double distance =
            mc.player.distanceTo(target);

        if (distance < 1.6) {

            lead *= 0.45;

        } else if (distance < 2.4) {

            lead *= 0.75;
        }

        MotionData data =
            history.get(target.getUUID());

        if (data != null) {

            // Reduce lead when direction changes rapidly.
            Vec3 change = data.velocity.subtract(
                data.previousVelocity
            );

            if (change.lengthSqr() > 0.04) {

                lead *= 0.65;
            }

            if (data.stoppedTicks > 0) {

                lead *= 0.5;
            }
        }

        return Math.min(lead, 3.5);
    }

    public static Vec3 predict(
            Minecraft mc,
            LivingEntity target,
            double multiplier
    ) {

        Vec3 position = target.position();

        if (!WebModule.prediction) {

            return position;
        }

        Vec3 velocity = getVelocity(target);

        double lead = getPredictionTicks(
            mc,
            target
        );

        Vec3 offset = velocity.scale(

            lead * multiplier
        );

        if (offset.lengthSqr()
                > MAX_OFFSET * MAX_OFFSET) {

            offset = offset.normalize()
                .scale(MAX_OFFSET);
        }

        return position.add(

            offset.x,

            0.0,

            offset.z
        );
    }
}
