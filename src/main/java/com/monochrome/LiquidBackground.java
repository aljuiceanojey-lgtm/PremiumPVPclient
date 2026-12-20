package com.monochrome;

import net.minecraft.client.gui.GuiGraphics;

public final class LiquidBackground {

    private static final int STRIPS = 36;

    private static double time = 0.0;
    private static long previous = System.nanoTime();

    private static boolean animated = true;

    public static void toggle() {
        animated = !animated;
    }

    public static boolean isAnimated() {
        return animated;
    }

    public static void render(
            GuiGraphics graphics,
            int width,
            int height
    ) {
        long now = System.nanoTime();

        double dt = Math.min(
            (now - previous) / 1_000_000_000.0,
            0.05
        );

        previous = now;

        if (animated) {
            time += dt * 0.40;
        }

        graphics.fill(
            0, 0, width, height,
            0x65000000
        );

        for (int i = 0; i < STRIPS; i++) {

            int x1 = i * width / STRIPS;
            int x2 = (i + 1) * width / STRIPS;

            double u = (double) i / STRIPS;

            double wave =
                Math.sin(u * 5.3 + time) * 0.16
                + Math.cos(u * 8.0 - time * 0.7) * 0.08;

            double wave2 =
                Math.cos(u * 4.2 + time * 0.8) * 0.10;

            int first = (int) (
                height * (0.30 + wave)
            );

            int second = (int) (
                height * (0.73 + wave2)
            );

            first = Math.max(
                1,
                Math.min(height - 2, first)
            );

            second = Math.max(
                first + 1,
                Math.min(height - 1, second)
            );

            int shade = (int) (
                120 + 70 * Math.sin(u * 5.0 + time)
            );

            int light =
                (120 << 24)
                | (shade << 16)
                | (shade << 8)
                | shade;

            graphics.fillGradient(
                x1, 0,
                x2, first,
                0x92030303,
                light
            );

            graphics.fillGradient(
                x1, first,
                x2, second,
                light,
                0x960B0B0B
            );

            graphics.fillGradient(
                x1, second,
                x2, height,
                0x960B0B0B,
                0x62787878
            );
        }
    }
}
