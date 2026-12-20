package com.monochrome;

import net.minecraft.client.gui.GuiGraphics;

public class LiquidBackground {

    private static final int CELL_SIZE = 5;

    private static final long START_TIME = System.nanoTime();

    private static double frozenTime = 0;
    private static boolean animated = true;

    public static boolean isAnimated() {
        return animated;
    }

    public static void toggleAnimation() {
        if (animated) {
            frozenTime = currentTime();
        }

        animated = !animated;
    }

    private static double currentTime() {
        return (System.nanoTime() - START_TIME)
                / 1_000_000_000.0;
    }

    public static void render(
            GuiGraphics graphics,
            int width,
            int height
    ) {
        double t = animated ? currentTime() : frozenTime;

        t *= 0.32;

        for (int y = 0; y < height; y += CELL_SIZE) {

            double v = (double) y / height;

            for (int x = 0; x < width; x += CELL_SIZE) {

                double u = (double) x / width;

                double distortionX =
                    Math.sin(v * 7.0 + t * 1.3) * 0.14
                    + Math.cos(u * 5.0 - t) * 0.09;

                double distortionY =
                    Math.cos(u * 8.0 + t * 0.9) * 0.13
                    + Math.sin(v * 6.0 + t) * 0.10;

                double px = u + distortionX;
                double py = v + distortionY;

                double wave1 =
                    Math.sin(px * 10.0 + py * 5.0 + t);

                double wave2 =
                    Math.cos(py * 12.0 - px * 4.0 - t);

                double wave3 =
                    Math.sin(
                        (px + py) * 9.0
                        + Math.sin(t)
                    );

                double liquid =
                    (wave1 + wave2 + wave3) / 3.0;

                double brightness =
                    0.5 + 0.5 * Math.tanh(liquid * 2.2);

                brightness = Math.pow(brightness, 1.6);

                int shade = (int) (8 + brightness * 215);

                int color =
                    (184 << 24)
                    | (shade << 16)
                    | (shade << 8)
                    | shade;

                graphics.fill(
                    x,
                    y,
                    Math.min(x + CELL_SIZE, width),
                    Math.min(y + CELL_SIZE, height),
                    color
                );
            }
        }

        // Subtle dark overlay
        graphics.fill(
            0, 0, width, height,
            0x24000000
        );
    }
}
