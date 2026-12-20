package com.monochrome;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class PremiumMenu extends Screen {

    private static final int W = 320;
    private static final int H = 204;

    private int x;
    private int y;

    private boolean webSettings = false;
    private boolean listening = false;

    private float toggleAnimation = 0f;

    private long previousFrame = System.nanoTime();

    public PremiumMenu() {
        super(Component.literal("Monochrome"));
    }

    @Override
    protected void init() {

        x = (width - W) / 2;
        y = (height - H) / 2;

        toggleAnimation =
            WebModule.enabled ? 1f : 0f;
    }

    @Override
    public void renderBackground(
            GuiGraphics graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {
    }

    @Override
    public void render(
            GuiGraphics g,
            int mouseX,
            int mouseY,
            float delta
    ) {

        long now = System.nanoTime();

        float dt = Math.min(
            0.1f,
            (now - previousFrame) / 1_000_000_000f
        );

        previousFrame = now;

        float target = WebModule.enabled ? 1f : 0f;

        toggleAnimation +=
            (target - toggleAnimation)
            * (1f - (float) Math.exp(-15f * dt));

        LiquidBackground.render(g, width, height);

        // Shadow
        rounded(
            g, x - 3, y + 3,
            W + 6, H + 3,
            10, 0x45000000
        );

        // Outer border
        rounded(
            g, x, y,
            W, H,
            10, 0x50FFFFFF
        );

        // Transparent panel
        rounded(
            g, x + 1, y + 1,
            W - 2, H - 2,
            9, 0xDD090909
        );

        // Header
        g.drawString(
            font,
            "M O N O C H R O M E",
            x + 15,
            y + 15,
            0xFFFFFFFF
        );

        g.drawString(
            font,
            "PREMIUM",
            x + 241,
            y + 15,
            0xFFAAAAAA
        );

        g.drawString(
            font,
            "X",
            x + 301,
            y + 15,
            0xFFFFFFFF
        );

        g.fill(
            x + 12,
            y + 34,
            x + W - 12,
            y + 35,
            0x35FFFFFF
        );

        // Sidebar divider
        g.fill(
            x + 94,
            y + 44,
            x + 95,
            y + 173,
            0x25FFFFFF
        );

        // Combat category
        rounded(
            g,
            x + 8,
            y + 47,
            78,
            27,
            5,
            0x25FFFFFF
        );

        drawCombatLogo(
            g,
            x + 14,
            y + 54
        );

        g.drawString(
            font,
            "COMBAT",
            x + 34,
            y + 56,
            0xFFFFFFFF
        );

        if (webSettings) {

            drawWebSettings(g);

        } else {

            drawCombat(g, mouseX, mouseY);
        }

        // Footer
        g.fill(
            x + 12,
            y + 179,
            x + W - 12,
            y + 180,
            0x30FFFFFF
        );

        g.drawString(
            font,
            "V2.0",
            x + 15,
            y + 187,
            0xFFAAAAAA
        );

        g.drawString(
            font,
            "FABRIC 1.21.11",
            x + 228,
            y + 187,
            0xFFAAAAAA
        );

        super.render(g, mouseX, mouseY, delta);
    }

    private void drawCombat(
            GuiGraphics g,
            int mouseX,
            int mouseY
    ) {

        g.drawString(
            font,
            "COMBAT",
            x + 108,
            y + 49,
            0xFFFFFFFF
        );

        boolean hovered = inside(
            mouseX, mouseY,
            x + 107,
            y + 67,
            200, 49
        );

        int cardColor;

        if (WebModule.enabled) {
            cardColor = 0x35FFFFFF;

        } else if (hovered) {
            cardColor = 0x28FFFFFF;

        } else {
            cardColor = 0x15FFFFFF;
        }

        rounded(
            g,
            x + 107,
            y + 67,
            200,
            49,
            7,
            cardColor
        );

        g.drawString(
            font,
            "WEB",
            x + 118,
            y + 78,
            0xFFFFFFFF
        );

        g.drawString(
            font,
            "Predictive placement",
            x + 118,
            y + 95,
            0xFFAAAAAA
        );

        drawSwitch(
            g,
            x + 268,
            y + 83
        );

        g.drawString(
            font,
            "LMB  Toggle",
            x + 109,
            y + 133,
            0xFFAAAAAA
        );

        g.drawString(
            font,
            "RMB  Settings",
            x + 109,
            y + 148,
            0xFFAAAAAA
        );
    }

    private void drawWebSettings(
            GuiGraphics g
    ) {

        g.drawString(
            font,
            "< BACK",
            x + 107,
            y + 48,
            0xFFBBBBBB
        );

        g.drawString(
            font,
            "WEB SETTINGS",
            x + 206,
            y + 48,
            0xFFFFFFFF
        );

        drawSetting(
            g,
            "Enabled",
            WebModule.enabled ? "ON" : "OFF",
            y + 65
        );

        String keyName = listening
            ? "Press key"
            : MonochromeClient.webKey
                .getTranslatedKeyMessage()
                .getString();

        drawSetting(
            g,
            "Keybind",
            keyName,
            y + 91
        );

        drawSetting(
            g,
            "Prediction",
            WebModule.prediction ? "ON" : "OFF",
            y + 117
        );

        drawSetting(
            g,
            "Visible only",
            "ON",
            y + 143
        );
    }

    private void drawSetting(
            GuiGraphics g,
            String label,
            String value,
            int rowY
    ) {

        rounded(
            g,
            x + 107,
            rowY,
            200,
            22,
            4,
            0x19FFFFFF
        );

        g.drawString(
            font,
            label,
            x + 115,
            rowY + 7,
            0xFFDDDDDD
        );

        g.drawString(
            font,
            value,
            x + 296 - font.width(value),
            rowY + 7,
            0xFFFFFFFF
        );
    }

    private void drawSwitch(
            GuiGraphics g,
            int sx,
            int sy
    ) {

        rounded(
            g,
            sx,
            sy,
            28,
            14,
            7,
            WebModule.enabled
                ? 0xDDFFFFFF
                : 0x55FFFFFF
        );

        int offset =
            (int) (toggleAnimation * 14);

        rounded(
            g,
            sx + 2 + offset,
            sy + 2,
            10,
            10,
            5,
            WebModule.enabled
                ? 0xFF111111
                : 0xFFFFFFFF
        );
    }

    private void drawCombatLogo(
            GuiGraphics g,
            int sx,
            int sy
    ) {

        // Crossed sword blades
        for (int i = 0; i < 10; i++) {

            g.fill(
                sx + i,
                sy + i,
                sx + i + 2,
                sy + i + 2,
                0xFFFFFFFF
            );

            g.fill(
                sx + 10 - i,
                sy + i,
                sx + 12 - i,
                sy + i + 2,
                0xFFFFFFFF
            );
        }

        // Sword guards
        g.fill(
            sx,
            sy + 8,
            sx + 5,
            sy + 10,
            0xFFBBBBBB
        );

        g.fill(
            sx + 7,
            sy + 8,
            sx + 12,
            sy + 10,
            0xFFBBBBBB
        );

        // Handles
        g.fill(
            sx,
            sy + 10,
            sx + 2,
            sy + 13,
            0xFF999999
        );

        g.fill(
            sx + 10,
            sy + 10,
            sx + 12,
            sy + 13,
            0xFF999999
        );
    }

    @Override
    public boolean mouseClicked(
            MouseButtonEvent event,
            boolean doubleClick
    ) {

        double mx = event.x();
        double my = event.y();

        int button = event.button();

        // Close button
        if (inside(
                mx, my,
                x + 294, y + 8,
                22, 22
        )) {
            onClose();
            return true;
        }

        // Combat tab
        if (inside(
                mx, my,
                x + 8, y + 47,
                78, 27
        )) {
            webSettings = false;
            listening = false;
            return true;
        }

        if (!webSettings) {

            if (inside(
                    mx, my,
                    x + 107, y + 67,
                    200, 49
            )) {

                if (button == 0) {

                    WebModule.enabled =
                        !WebModule.enabled;

                    return true;
                }

                if (button == 1) {

                    webSettings = true;
                    return true;
                }
            }

        } else if (button == 0) {

            // Back
            if (inside(
                    mx, my,
                    x + 107, y + 43,
                    65, 18
            )) {
                webSettings = false;
                listening = false;
                return true;
            }

            // Enabled
            if (inside(
                    mx, my,
                    x + 107, y + 65,
                    200, 22
            )) {
                WebModule.enabled =
                    !WebModule.enabled;

                return true;
            }

            // Keybind
            if (inside(
                    mx, my,
                    x + 107, y + 91,
                    200, 22
            )) {
                listening = true;
                return true;
            }

            // Prediction
            if (inside(
                    mx, my,
                    x + 107, y + 117,
                    200, 22
            )) {
                WebModule.prediction =
                    !WebModule.prediction;

                return true;
            }
        }

        return super.mouseClicked(
            event,
            doubleClick
        );
    }

    @Override
    public boolean keyPressed(KeyEvent event) {

        if (listening) {

            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {

                listening = false;
                return true;
            }

            if (event.key() != GLFW.GLFW_KEY_UNKNOWN) {

                MonochromeClient.webKey.setKey(
                    InputConstants.Type.KEYSYM
                        .getOrCreate(event.key())
                );

                KeyMapping.resetMapping();

                minecraft.options.save();

                listening = false;
            }

            return true;
        }

        if (event.key() == GLFW.GLFW_KEY_ESCAPE
                && webSettings) {

            webSettings = false;
            return true;
        }

        return super.keyPressed(event);
    }

    private boolean inside(
            double mx,
            double my,
            int rx,
            int ry,
            int rw,
            int rh
    ) {

        return mx >= rx
            && mx < rx + rw
            && my >= ry
            && my < ry + rh;
    }

    private void rounded(
            GuiGraphics g,
            int rx,
            int ry,
            int rw,
            int rh,
            int radius,
            int color
    ) {

        radius = Math.min(
            radius,
            Math.min(rw, rh) / 2
        );

        // Single central rectangle
        if (rh > radius * 2) {

            g.fill(
                rx,
                ry + radius,
                rx + rw,
                ry + rh - radius,
                color
            );
        }

        // Only calculate corner rows
        for (int i = 0; i < radius; i++) {

            double dy = radius - i - 0.5;

            int inset = (int) Math.ceil(
                radius - Math.sqrt(
                    radius * radius - dy * dy
                )
            );

            g.fill(
                rx + inset,
                ry + i,
                rx + rw - inset,
                ry + i + 1,
                color
            );

            g.fill(
                rx + inset,
                ry + rh - i - 1,
                rx + rw - inset,
                ry + rh - i,
                color
            );
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
