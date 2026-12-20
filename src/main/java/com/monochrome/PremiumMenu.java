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

    private float hoverAnimation = 0f;

    private long openedAt;

    private long previousFrame;

    public PremiumMenu() {

        super(
            Component.literal("Monochrome")
        );
    }

    @Override
    protected void init() {

        x = (width - W) / 2;

        y = (height - H) / 2;

        openedAt = System.nanoTime();

        previousFrame = openedAt;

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
        // Custom liquid background.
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
            (now - previousFrame)
                / 1_000_000_000f
        );

        previousFrame = now;

        float progress = Math.min(
            1f,
            (now - openedAt)
                / 250_000_000f
        );

        float ease =
            1f - (float) Math.pow(
                1f - progress,
                3
            );

        x = (width - W) / 2;

        y = (height - H) / 2
            + (int) ((1f - ease) * 15);

        float toggleTarget =
            WebModule.enabled ? 1f : 0f;

        toggleAnimation +=

            (toggleTarget - toggleAnimation)

            * (1f - (float) Math.exp(-16f * dt));

        boolean cardHovered = inside(

            mouseX,
            mouseY,

            x + 107,
            y + 67,

            200,
            49
        );

        float hoverTarget =
            cardHovered ? 1f : 0f;

        hoverAnimation +=

            (hoverTarget - hoverAnimation)

            * (1f - (float) Math.exp(-14f * dt));

        // Optimized moving liquid background.
        LiquidBackground.render(
            g,
            width,
            height
        );

        drawPanel(g);

        drawHeader(g, mouseX, mouseY);

        drawSidebar(g);

        if (webSettings) {

            drawWebSettings(
                g,
                mouseX,
                mouseY
            );

        } else {

            drawCombat(g);
        }

        drawFooter(g);

        super.render(
            g,
            mouseX,
            mouseY,
            delta
        );
    }

    private void drawPanel(
            GuiGraphics g
    ) {

        // Soft shadow.
        rounded(
            g,

            x - 3,
            y + 3,

            W + 6,
            H + 3,

            11,

            0x40000000
        );

        // Outer glass border.
        rounded(
            g,

            x,
            y,

            W,
            H,

            10,

            0x47FFFFFF
        );

        // Transparent dark glass.
        rounded(
            g,

            x + 1,
            y + 1,

            W - 2,
            H - 2,

            9,

            0xC9090909
        );
    }

    private void drawHeader(
            GuiGraphics g,
            int mouseX,
            int mouseY
    ) {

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

        boolean closeHovered = inside(

            mouseX,
            mouseY,

            x + 294,
            y + 8,

            22,
            22
        );

        if (closeHovered) {

            rounded(

                g,

                x + 294,
                y + 8,

                20,
                20,

                5,

                0x30FFFFFF
            );
        }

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
    }

    private void drawSidebar(
            GuiGraphics g
    ) {

        // Sidebar divider.
        g.fill(

            x + 94,
            y + 44,

            x + 95,
            y + 173,

            0x25FFFFFF
        );

        // Selected category.
        rounded(

            g,

            x + 8,
            y + 47,

            78,
            27,

            5,

            0x28FFFFFF
        );

        // Category accent.
        g.fill(

            x + 8,
            y + 53,

            x + 10,
            y + 68,

            0xDDFFFFFF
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
    }

    private void drawCombat(
            GuiGraphics g
    ) {

        g.drawString(

            font,

            "COMBAT",

            x + 108,
            y + 49,

            0xFFFFFFFF
        );

        int alpha = (int) (

            20

            + hoverAnimation * 20

            + toggleAnimation * 22
        );

        int cardColor =

            (alpha << 24)

            | 0xFFFFFF;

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

            0xFFBBBBBB
        );

        drawSwitch(

            g,

            x + 268,
            y + 83
        );

        g.drawString(

            font,

            "Target: "
                + WebModule.getTargetName(),

            x + 109,
            y + 126,

            0xFFBBBBBB
        );

        String keyName =

            MonochromeClient.webKey
                .getTranslatedKeyMessage()
                .getString();

        g.drawString(

            font,

            "Keybind: " + keyName,

            x + 109,
            y + 139,

            0xFFBBBBBB
        );

        g.drawString(

            font,

            "LMB Toggle   RMB Settings",

            x + 109,
            y + 159,

            0xFF999999
        );
    }

    private void drawWebSettings(
            GuiGraphics g,
            int mouseX,
            int mouseY
    ) {

        boolean backHovered = inside(

            mouseX,
            mouseY,

            x + 107,
            y + 43,

            65,
            18
        );

        g.drawString(

            font,

            "< BACK",

            x + 107,
            y + 48,

            backHovered
                ? 0xFFFFFFFF
                : 0xFFAAAAAA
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

            WebModule.enabled
                ? "ON"
                : "OFF",

            y + 65,

            mouseX,
            mouseY
        );

        String keyName = listening

            ? "Press key..."

            : MonochromeClient.webKey
                .getTranslatedKeyMessage()
                .getString();

        drawSetting(

            g,

            "Keybind",

            keyName,

            y + 91,

            mouseX,
            mouseY
        );

        drawSetting(

            g,

            "Prediction",

            WebModule.prediction
                ? "ON"
                : "OFF",

            y + 117,

            mouseX,
            mouseY
        );

        drawSetting(

            g,

            "Target",

            WebModule.getTargetName(),

            y + 143,

            mouseX,
            mouseY
        );
    }

    private void drawSetting(
            GuiGraphics g,
            String label,
            String value,
            int rowY,
            int mouseX,
            int mouseY
    ) {

        boolean hovered = inside(

            mouseX,
            mouseY,

            x + 107,
            rowY,

            200,
            22
        );

        int color = hovered

            ? 0x32FFFFFF

            : 0x19FFFFFF;

        rounded(

            g,

            x + 107,
            rowY,

            200,
            22,

            5,

            color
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

        int backgroundAlpha =

            (int) (70 + toggleAnimation * 150);

        int backgroundColor =

            (backgroundAlpha << 24)

            | 0xFFFFFF;

        rounded(

            g,

            sx,
            sy,

            28,
            14,

            7,

            backgroundColor
        );

        int offset =

            (int) (toggleAnimation * 14);

        int shade =

            (int) (255 - toggleAnimation * 235);

        int knobColor =

            0xFF000000

            | (shade << 16)

            | (shade << 8)

            | shade;

        rounded(

            g,

            sx + 2 + offset,
            sy + 2,

            10,
            10,

            5,

            knobColor
        );
    }

    private void drawCombatLogo(
            GuiGraphics g,
            int sx,
            int sy
    ) {

        // Crossed sword blades.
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

        // Guards.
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

        // Handles.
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

        // Close menu.
        if (button == 0 && inside(

                mx,
                my,

                x + 294,
                y + 8,

                22,
                22
        )) {

            onClose();

            return true;
        }

        // Combat category.
        if (button == 0 && inside(

                mx,
                my,

                x + 8,
                y + 47,

                78,
                27
        )) {

            webSettings = false;

            listening = false;

            return true;
        }

        if (!webSettings) {

            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 67,

                    200,
                    49
            )) {

                // Left click toggle.
                if (button == 0) {

                    WebModule.enabled =
                        !WebModule.enabled;

                    return true;
                }

                // Right click settings.
                if (button == 1) {

                    webSettings = true;

                    listening = false;

                    return true;
                }
            }

        } else if (button == 0) {

            // Back button.
            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 43,

                    65,
                    18
            )) {

                webSettings = false;

                listening = false;

                return true;
            }

            // Enabled setting.
            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 65,

                    200,
                    22
            )) {

                listening = false;

                WebModule.enabled =
                    !WebModule.enabled;

                return true;
            }

            // Keybind setting.
            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 91,

                    200,
                    22
            )) {

                listening = true;

                return true;
            }

            // Prediction setting.
            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 117,

                    200,
                    22
            )) {

                listening = false;

                WebModule.prediction =
                    !WebModule.prediction;

                return true;
            }

            // Target selector.
            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 143,

                    200,
                    22
            )) {

                listening = false;

                WebModule.cycleTarget();

                return true;
            }
        }

        return super.mouseClicked(
            event,
            doubleClick
        );
    }

    @Override
    public boolean keyPressed(
            KeyEvent event
    ) {

        if (listening) {

            if (event.key()
                    == GLFW.GLFW_KEY_ESCAPE) {

                listening = false;

                return true;
            }

            if (event.key()
                    != GLFW.GLFW_KEY_UNKNOWN) {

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

        if (event.key()
                == GLFW.GLFW_KEY_ESCAPE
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

        // Central rectangle.
        if (rh > radius * 2) {

            g.fill(

                rx,
                ry + radius,

                rx + rw,
                ry + rh - radius,

                color
            );
        }

        // Rounded corner rows.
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

    @Override
    public boolean shouldCloseOnEsc() {

        return true;
    }

    private void drawFooter(
            GuiGraphics g
    ) {

        g.fill(

            x + 12,
            y + 179,

            x + W - 12,
            y + 180,

            0x30FFFFFF
        );

        g.drawString(

            font,

            "V2.1",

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
    }
}
