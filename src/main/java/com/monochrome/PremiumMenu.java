package com.monochrome;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class PremiumMenu extends Screen {

    private static final int MENU_WIDTH = 248;
    private static final int MENU_HEIGHT = 210;

    private static final int BUTTON_WIDTH = 206;
    private static final int BUTTON_HEIGHT = 28;

    private final float[] hover = new float[3];

    private int menuX;
    private int menuY;

    private long openedAt;
    private long lastFrame;

    public PremiumMenu() {
        super(Component.literal("Monochrome"));
    }

    @Override
    protected void init() {

        openedAt = System.nanoTime();
        lastFrame = openedAt;

        menuX = (width - MENU_WIDTH) / 2;
        menuY = (height - MENU_HEIGHT) / 2 + 20;
    }

    @Override
    public void renderBackground(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {
        // Disable the default Minecraft menu background.
    }

    @Override
    public void render(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {

        long now = System.nanoTime();

        float frameTime = Math.min(
            0.1f,
            (now - lastFrame) / 1_000_000_000f
        );

        lastFrame = now;

        float progress = Math.min(
            1f,
            (now - openedAt) / 300_000_000f
        );

        float ease = 1f -
            (float) Math.pow(1f - progress, 3);

        menuX = (width - MENU_WIDTH) / 2;

        menuY = (height - MENU_HEIGHT) / 2
                + (int) ((1f - ease) * 20);

        // Animated liquid background
        LiquidBackground.render(
            graphics,
            width,
            height
        );

        // Soft menu shadow
        for (int i = 7; i >= 1; i--) {

            roundedRect(
                graphics,
                menuX - i,
                menuY - i + 3,
                MENU_WIDTH + i * 2,
                MENU_HEIGHT + i * 2,
                13 + i,
                0x07000000
            );
        }

        // Transparent glass panel
        roundedRect(
            graphics,
            menuX,
            menuY,
            MENU_WIDTH,
            MENU_HEIGHT,
            13,
            0xAD080808
        );

        // Glass border
        roundedOutline(
            graphics,
            menuX,
            menuY,
            MENU_WIDTH,
            MENU_HEIGHT,
            13,
            0x50FFFFFF
        );

        // Title
        graphics.drawCenteredString(
            font,
            "M O N O C H R O M E",
            width / 2,
            menuY + 19,
            0xFFFFFFFF
        );

        // Subtitle
        graphics.drawCenteredString(
            font,
            "P R E M I U M",
            width / 2,
            menuY + 34,
            0xFFAAAAAA
        );

        // Top separator
        graphics.fill(
            menuX + 75,
            menuY + 49,
            menuX + MENU_WIDTH - 75,
            menuY + 50,
            0x50FFFFFF
        );

        // Buttons
        drawButton(
            graphics,
            0,
            "Resume Game",
            menuY + 62,
            mouseX,
            mouseY,
            frameTime
        );

        drawButton(
            graphics,
            1,
            "Settings",
            menuY + 97,
            mouseX,
            mouseY,
            frameTime
        );

        drawButton(
            graphics,
            2,
            "Liquid Animation: "
                + (LiquidBackground.isAnimated()
                    ? "ON"
                    : "OFF"),
            menuY + 132,
            mouseX,
            mouseY,
            frameTime
        );

        // Footer separator
        graphics.fill(
            menuX + 22,
            menuY + 174,
            menuX + MENU_WIDTH - 22,
            menuY + 175,
            0x35FFFFFF
        );

        graphics.drawCenteredString(
            font,
            "FABRIC   /   1.21.11",
            width / 2,
            menuY + 187,
            0xFFAAAAAA
        );

        // Bottom screen hint
        if (height > MENU_HEIGHT + 48) {

            graphics.drawCenteredString(
                font,
                "ESC to close",
                width / 2,
                height - 16,
                0xFFBBBBBB
            );
        }

        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawButton(
            GuiGraphics graphics,
            int index,
            String text,
            int y,
            int mouseX,
            int mouseY,
            float frameTime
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
            * (1f - (float) Math.exp(-15f * frameTime));

        float animation = hover[index];

        int alpha = (int) (17 + animation * 47);

        int borderAlpha =
            (int) (36 + animation * 145);

        int expansion = (int) (animation * 3);

        int background =
            (alpha << 24) | 0xFFFFFF;

        int border =
            (borderAlpha << 24) | 0xFFFFFF;

        roundedRect(
            graphics,
            x - expansion,
            y,
            BUTTON_WIDTH + expansion * 2,
            BUTTON_HEIGHT,
            7,
            background
        );

        roundedOutline(
            graphics,
            x - expansion,
            y,
            BUTTON_WIDTH + expansion * 2,
            BUTTON_HEIGHT,
            7,
            border
        );

        int shade = (int) (210 + animation * 45);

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

        // Resume
        if (isInside(
                event.x(),
                event.y(),
                x,
                menuY + 62,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        )) {
            onClose();
            return true;
        }

        // Settings
        if (isInside(
                event.x(),
                event.y(),
                x,
                menuY + 97,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        )) {

            minecraft.setScreen(
                new OptionsScreen(
                    this,
                    minecraft.options
                )
            );

            return true;
        }

        // Animation toggle
        if (isInside(
                event.x(),
                event.y(),
                x,
                menuY + 132,
                BUTTON_WIDTH,
                BUTTON_HEIGHT
        )) {

            LiquidBackground.toggle();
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

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }
}
