package com.monochrome;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class PremiumMenu extends Screen {

    private static final int PANEL_WIDTH = 228;
    private static final int PANEL_HEIGHT = 206;

    private static final int BUTTON_WIDTH = 184;
    private static final int BUTTON_HEIGHT = 27;

    private final float[] hover = new float[3];

    private int panelX;
    private int panelY;

    private long lastFrame = System.nanoTime();

    public PremiumMenu() {
        super(Component.literal("Monochrome"));
    }

    @Override
    protected void init() {
        panelX = (width - PANEL_WIDTH) / 2;
        panelY = (height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void renderBackground(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {
        // Suppress vanilla menu background.
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {

        long now = System.nanoTime();

        float dt = Math.min(
            0.1f,
            (now - lastFrame) / 1_000_000_000f
        );

        lastFrame = now;

        // Animated liquid background
        LiquidBackground.render(
            graphics,
            width,
            height
        );

        // Soft layered shadow
        for (int i = 6; i >= 1; i--) {
            roundedRect(
                graphics,
                panelX - i,
                panelY - i + 3,
                PANEL_WIDTH + i * 2,
                PANEL_HEIGHT + i * 2,
                12 + i,
                0x08000000
            );
        }

        // Main glass panel
        roundedRect(
            graphics,
            panelX,
            panelY,
            PANEL_WIDTH,
            PANEL_HEIGHT,
            12,
            0xAD090909
        );

        // Subtle border
        roundedOutline(
            graphics,
            panelX,
            panelY,
            PANEL_WIDTH,
            PANEL_HEIGHT,
            12,
            0x55FFFFFF
        );

        // Title
        graphics.drawCenteredString(
            font,
            "M O N O C H R O M E",
            width / 2,
            panelY + 19,
            0xFFFFFFFF
        );

        // Subtitle
        graphics.drawCenteredString(
            font,
            "PREMIUM",
            width / 2,
            panelY + 34,
            0xFFA0A0A0
        );

        // Decorative separator
        graphics.fill(
            panelX + 65,
            panelY + 49,
            panelX + PANEL_WIDTH - 65,
            panelY + 50,
            0x44FFFFFF
        );

        drawButton(
            graphics,
            0,
            "Resume Game",
            panelY + 62,
            mouseX,
            mouseY,
            dt
        );

        drawButton(
            graphics,
            1,
            "Settings",
            panelY + 96,
            mouseX,
            mouseY,
            dt
        );

        drawButton(
            graphics,
            2,
            "Animation: "
                + (LiquidBackground.isAnimated()
                    ? "ON"
                    : "OFF"),
            panelY + 130,
            mouseX,
            mouseY,
            dt
        );

        // Footer separator
        graphics.fill(
            panelX + 25,
            panelY + 171,
            panelX + PANEL_WIDTH - 25,
            panelY + 172,
            0x30FFFFFF
        );

        graphics.drawCenteredString(
            font,
            "FABRIC  |  1.21.11",
            width / 2,
            panelY + 183,
            0xFF949494
        );

        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawButton(
            GuiGraphics graphics,
            int index,
            String text,
            int y,
            int mouseX,
            int mouseY,
            float dt
    ) {
        int x = (width - BUTTON_WIDTH) / 2;

        boolean hovered = isInside(
            mouseX,
            mouseY,
            x,
            y,
            BUTTON_WIDTH,
            BUTTON_HEIGHT
        );

        float target = hovered ? 1f : 0f;

        hover[index] +=
            (target - hover[index])
            * (1f - (float) Math.exp(-14f * dt));

        float animation = hover[index];

        int backgroundAlpha =
            (int) (18 + animation * 40);

        int borderAlpha =
            (int) (40 + animation * 130);

        int backgroundColor =
            (backgroundAlpha << 24) | 0xFFFFFF;

        int borderColor =
            (borderAlpha << 24) | 0xFFFFFF;

        int expansion = (int) (animation * 3);

        roundedRect(
            graphics,
            x - expansion,
            y,
            BUTTON_WIDTH + expansion * 2,
            BUTTON_HEIGHT,
            6,
            backgroundColor
        );

        roundedOutline(
            graphics,
            x - expansion,
            y,
            BUTTON_WIDTH + expansion * 2,
            BUTTON_HEIGHT,
            6,
            borderColor
        );

        int shade = (int) (205 + animation * 50);

        int textColor =
            0xFF000000
            | (shade << 16)
            | (shade << 8)
            | shade;

        graphics.drawCenteredString(
            font,
            text,
            width / 2,
            y + (BUTTON_HEIGHT - font.lineHeight) / 2,
            textColor
        );
    }

    private boolean isInside(
            double mouseX,
            double mouseY,
            int x,
            int y,
            int w,
            int h
    ) {
        return mouseX >= x
            && mouseX < x + w
            && mouseY >= y
            && mouseY < y + h;
    }

    @Override
    public boolean mouseClicked(
            MouseButtonEvent event,
            boolean doubleClick
    ) {
        if (event.button() != 0) {
            return super.mouseClicked(event, doubleClick);
        }

        int x = (width - BUTTON_WIDTH) / 2;

        if (isInside(
                event.x(), event.y(),
                x, panelY + 62,
                BUTTON_WIDTH, BUTTON_HEIGHT
        )) {
            onClose();
            return true;
        }

        if (isInside(
                event.x(), event.y(),
                x, panelY + 96,
                BUTTON_WIDTH, BUTTON_HEIGHT
        )) {
            minecraft.setScreen(
                new OptionsScreen(this, minecraft.options)
            );

            return true;
        }

        if (isInside(
                event.x(), event.y(),
                x, panelY + 130,
                BUTTON_WIDTH, BUTTON_HEIGHT
        )) {
            LiquidBackground.toggleAnimation();
            return true;
        }

        return super.mouseClicked(event, doubleClick);
    }

    private void roundedRect(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            int radius,
            int color
    ) {
        for (int row = 0; row < h; row++) {

            int inset = getInset(row, h, radius);

            graphics.fill(
                x + inset,
                y + row,
                x + w - inset,
                y + row + 1,
                color
            );
        }
    }

    private void roundedOutline(
            GuiGraphics graphics,
            int x,
            int y,
            int w,
            int h,
            int radius,
            int color
    ) {
        for (int row = 0; row < h; row++) {

            int inset = getInset(row, h, radius);

            if (row == 0 || row == h - 1) {
                graphics.fill(
                    x + inset,
                    y + row,
                    x + w - inset,
                    y + row + 1,
                    color
                );
            } else {

                int innerInset =
                    1 + getInset(
                        row - 1,
                        h - 2,
                        Math.max(0, radius - 1)
                    );

                graphics.fill(
                    x + inset,
                    y + row,
                    x + innerInset,
                    y + row + 1,
                    color
                );

                graphics.fill(
                    x + w - innerInset,
                    y + row,
                    x + w - inset,
                    y + row + 1,
                    color
                );
            }
        }
    }

    private int getInset(
            int row,
            int height,
            int radius
    ) {
        int distance = Math.min(
            row,
            height - 1 - row
        );

        if (distance >= radius) {
            return 0;
        }

        double dy = radius - distance - 0.5;

        return (int) Math.ceil(
            radius - Math.sqrt(
                radius * radius - dy * dy
            )
        );
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
