package com.monochrome;

import net.minecraft.client.gui.GuiGraphics;

public class LiquidBackground {

    private static boolean animated = true;

    private static double time = 0.0;

    private static long lastTime = System.nanoTime();

    public static boolean isAnimated() {
        return animated;
    }

    public static void toggle() {
        animated = !animated;
    }

    public static void render(
            GuiGraphics graphics,
            int width,
            int height
    ) {
        long now = System.nanoTime();

        double delta = Math.min(
            (now - lastTime) / 1_000_000_000.0,
            0.1
        );

        lastTime = now;

        if (animated) {
            time += delta * 0.38;
        }

        int stepX = 4;
        int stepY = 12;

        for (int x = 0; x < width; x += stepX) {

            double u = (double) x / width;

            int previousColor = sample(u, 0.0);

            for (int y = 0; y < height; y += stepY) {

                int bottom = Math.min(y + stepY, height);

                double v = (double) bottom / height;

                int nextColor = sample(u, v);

                graphics.fillGradient(
                    x,
                    y,
                    Math.min(x + stepX, width),
                    bottom,
                    previousColor,
                    nextColor
                );

                previousColor = nextColor;
            }
        }

        // Slight dark tint
        graphics.fill(
            0,
            0,
            width,
            height,
            0x18000000
        );
    }

    private static int sample(double u, double v) {

        double t = time;

        double warpX =
            Math.sin(v * 6.0 + t) * 0.17
            + Math.cos(u * 4.0 - t * 0.8) * 0.12;

        double warpY =
            Math.cos(u * 7.0 - t) * 0.15
            + Math.sin(v * 5.0 + t * 0.7) * 0.12;

        double px = u + warpX;
        double py = v + warpY;

        double wave1 =
            Math.sin(px * 8.0 + py * 4.0 + t);

        double wave2 =
            Math.cos(py * 9.0 - px * 5.0 - t * 0.7);

        double wave3 =
            Math.sin(
                px * 5.0
                + py * 8.0
                + Math.cos(t)
            );

        double liquid =
            (wave1 + wave2 + wave3) / 3.0;

        double brightness =
            0.5 + 0.5 * Math.tanh(liquid * 2.8);

        brightness = Math.pow(brightness, 1.55);

        int shade = (int) (7 + brightness * 235);

        shade = Math.max(0, Math.min(255, shade));

        return (178 << 24)
            | (shade << 16)
            | (shade << 8)
            | shade;
    }
}
