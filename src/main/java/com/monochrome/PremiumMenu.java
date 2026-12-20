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
    private static final int H = 228;

    private int x;
    private int y;

    private boolean webSettings;

    private boolean listening;

    private int page;

    private float toggleAnimation;

    private float hoverAnimation;

    private long openedAt;

    private long previousFrame;

    public PremiumMenu() {

        super(Component.literal("Monochrome"));
    }

    @Override
    protected void init() {

        x = (width - W) / 2;

        y = (height - H) / 2;

        openedAt = System.nanoTime();

        previousFrame = openedAt;

        toggleAnimation = WebModule.enabled
            ? 1F
            : 0F;
    }

    @Override
    public void renderBackground(
            GuiGraphics g,
            int mouseX,
            int mouseY,
            float delta
    ) {
    }

    @Override
    public void render(
            GuiGraphics g,
            int mx,
            int my,
            float delta
    ) {

        long now = System.nanoTime();

        float dt = Math.min(

            0.1F,

            (now - previousFrame)
                / 1_000_000_000F
        );

        previousFrame = now;

        float progress = Math.min(

            1F,

            (now - openedAt)
                / 240_000_000F
        );

        float ease = 1F

            - (float) Math.pow(
                1F - progress,
                3
            );

        x = (width - W) / 2;

        y = (height - H) / 2

            + (int) ((1F - ease) * 14);

        boolean hovered = inside(

            mx,
            my,

            x + 107,
            y + 67,

            200,
            49
        );

        float target = WebModule.enabled
            ? 1F
            : 0F;

        toggleAnimation +=

            (target - toggleAnimation)

            * (1F - (float) Math.exp(-16F * dt));

        hoverAnimation +=

            ((hovered ? 1F : 0F) - hoverAnimation)

            * (1F - (float) Math.exp(-14F * dt));

        LiquidBackground.render(
            g,
            width,
            height
        );

        rounded(
            g,
            x - 3,
            y + 3,
            W + 6,
            H + 3,
            11,
            0x40000000
        );

        rounded(
            g,
            x,
            y,
            W,
            H,
            10,
            0x47FFFFFF
        );

        rounded(
            g,
            x + 1,
            y + 1,
            W - 2,
            H - 2,
            9,
            0xC9090909
        );

        header(g, mx, my);

        sidebar(g);

        if (webSettings) {

            settings(g, mx, my);

        } else {

            combat(g);
        }

        footer(g);

        super.render(g, mx, my, delta);
    }

    private void header(
            GuiGraphics g,
            int mx,
            int my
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

        if (inside(
                mx,
                my,
                x + 294,
                y + 8,
                22,
                22
        )) {

            rounded(
                g,
                x + 294,
                y + 8,
                20,
                20,
                5,
                0x35FFFFFF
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

    private void sidebar(
            GuiGraphics g
    ) {

        g.fill(
            x + 94,
            y + 44,
            x + 95,
            y + 196,
            0x25FFFFFF
        );

        rounded(
            g,
            x + 8,
            y + 47,
            78,
            27,
            5,
            0x28FFFFFF
        );

        g.fill(
            x + 8,
            y + 53,
            x + 10,
            y + 68,
            0xDDFFFFFF
        );

        swords(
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

    private void combat(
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

        rounded(
            g,
            x + 107,
            y + 67,
            200,
            49,
            7,
            (alpha << 24) | 0xFFFFFF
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
            "Smart prediction",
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
            "Target: " + WebModule.getTargetName(),
            x + 109,
            y + 126,
            0xFFBBBBBB
        );

        g.drawString(
            font,
            "Auto Trap: " + onOff(WebModule.autoTrap),
            x + 109,
            y + 139,
            0xFFBBBBBB
        );

        g.drawString(
            font,
            "BOT Trap: " + onOff(AutoTrap.botTrap),
            x + 109,
            y + 152,
            0xFFBBBBBB
        );

        g.drawString(
            font,
            "Status: " + AutoTrap.getStatus(),
            x + 109,
            y + 165,
            0xFFBBBBBB
        );

        g.drawString(
            font,
            "LMB Toggle   RMB Settings",
            x + 109,
            y + 183,
            0xFF999999
        );
    }

    private void settings(
            GuiGraphics g,
            int mx,
            int my
    ) {

        g.drawString(
            font,
            "< BACK",
            x + 107,
            y + 48,
            0xFFCCCCCC
        );

        g.drawString(
            font,
            page == 0
                ? "WEB SETTINGS 1/2"
                : "TRAP SETTINGS 2/2",
            x + 190,
            y + 48,
            0xFFFFFFFF
        );

        if (page == 0) {

            setting(
                g,
                "Enabled",
                onOff(WebModule.enabled),
                0,
                mx,
                my
            );

            String key = listening

                ? "Press key..."

                : MonochromeClient.webKey
                    .getTranslatedKeyMessage()
                    .getString();

            setting(
                g,
                "Keybind",
                key,
                1,
                mx,
                my
            );

            setting(
                g,
                "Prediction",
                WebModule.prediction
                    ? "SMART"
                    : "OFF",
                2,
                mx,
                my
            );

            setting(
                g,
                "Target",
                WebModule.getTargetName(),
                3,
                mx,
                my
            );

            setting(
                g,
                "Auto Trap",
                onOff(WebModule.autoTrap),
                4,
                mx,
                my
            );

            setting(
                g,
                "BOT Trap",
                onOff(AutoTrap.botTrap),
                5,
                mx,
                my
            );

        } else {

            setting(
                g,
                "BOT Trap",
                onOff(AutoTrap.botTrap),
                0,
                mx,
                my
            );

            setting(
                g,
                "Block ESP",
                onOff(AutoTrap.blockESP),
                1,
                mx,
                my
            );

            setting(
                g,
                "Trap Blocks",
                AutoTrap.getBlockModeName(),
                2,
                mx,
                my
            );

            setting(
                g,
                "Build Roof",
                onOff(AutoTrap.buildRoof),
                3,
                mx,
                my
            );

            setting(
                g,
                "Emergency Stop",
                "SHIFT",
                4,
                mx,
                my
            );

            setting(
                g,
                "Stop Bot",
                "STOP",
                5,
                mx,
                my
            );
        }

        boolean hover = inside(

            mx,
            my,

            x + 107,
            y + 182,

            200,
            18
        );

        g.drawCenteredString(

            font,

            page == 0
                ? "NEXT PAGE >"
                : "< PREVIOUS PAGE",

            x + 207,

            y + 187,

            hover
                ? 0xFFFFFFFF
                : 0xFFAAAAAA
        );
    }

    private void setting(
            GuiGraphics g,
            String label,
            String value,
            int index,
            int mx,
            int my
    ) {

        int rowY = y + 62 + index * 20;

        boolean hover = inside(

            mx,
            my,

            x + 107,
            rowY,

            200,
            18
        );

        rounded(
            g,
            x + 107,
            rowY,
            200,
            18,
            4,
            hover
                ? 0x35FFFFFF
                : 0x19FFFFFF
        );

        g.drawString(
            font,
            label,
            x + 115,
            rowY + 5,
            0xFFDDDDDD
        );

        g.drawString(
            font,
            value,
            x + 296 - font.width(value),
            rowY + 5,
            0xFFFFFFFF
        );
    }

    private String onOff(
            boolean value
    ) {

        return value ? "ON" : "OFF";
    }

    private void drawSwitch(
            GuiGraphics g,
            int sx,
            int sy
    ) {

        int alpha = (int) (

            70 + toggleAnimation * 150
        );

        rounded(
            g,
            sx,
            sy,
            28,
            14,
            7,
            (alpha << 24) | 0xFFFFFF
        );

        int offset =
            (int) (toggleAnimation * 14);

        int shade = (int) (

            255 - toggleAnimation * 235
        );

        int color =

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
            color
        );
    }

    private void swords(
            GuiGraphics g,
            int sx,
            int sy
    ) {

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

            page = 0;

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

                if (button == 0) {

                    WebModule.enabled =
                        !WebModule.enabled;

                    if (!WebModule.enabled) {

                        AutoTrap.clear();
                    }

                    return true;
                }

                if (button == 1) {

                    webSettings = true;

                    page = 0;

                    listening = false;

                    return true;
                }
            }

        } else if (button == 0) {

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

                page = 0;

                return true;
            }

            if (inside(

                    mx,
                    my,

                    x + 107,
                    y + 182,

                    200,
                    18
            )) {

                page = page == 0 ? 1 : 0;

                listening = false;

                return true;
            }

            for (int index = 0; index < 6; index++) {

                int rowY = y + 62 + index * 20;

                if (!inside(

                        mx,
                        my,

                        x + 107,
                        rowY,

                        200,
                        18
                )) {

                    continue;
                }

                listening = false;

                if (page == 0) {

                    handleWebSetting(index);

                } else {

                    handleTrapSetting(index);
                }

                return true;
            }
        }

        return super.mouseClicked(
            event,
            doubleClick
        );
    }

    private void handleWebSetting(
            int index
    ) {

        switch (index) {

            case 0 -> {

                WebModule.enabled =
                    !WebModule.enabled;

                if (!WebModule.enabled) {

                    AutoTrap.clear();
                }
            }

            case 1 -> listening = true;

            case 2 -> WebModule.prediction =
                !WebModule.prediction;

            case 3 -> WebModule.cycleTarget();

            case 4 -> {

                WebModule.autoTrap =
                    !WebModule.autoTrap;

                if (!WebModule.autoTrap) {

                    AutoTrap.botTrap = false;

                    AutoTrap.clear();
                }
            }

            case 5 -> toggleBot();
        }
    }

    private void handleTrapSetting(
            int index
    ) {

        switch (index) {

            case 0 -> toggleBot();

            case 1 -> AutoTrap.blockESP =
                !AutoTrap.blockESP;

            case 2 -> AutoTrap.cycleBlockMode();

            case 3 -> {

                AutoTrap.buildRoof =
                    !AutoTrap.buildRoof;

                AutoTrap.clear();
            }

            case 4 -> {
                // Emergency stop is the sneak key.
            }

            case 5 -> AutoTrap.clear();
        }
    }

    private void toggleBot() {

        AutoTrap.botTrap =
            !AutoTrap.botTrap;

        if (AutoTrap.botTrap) {

            WebModule.enabled = true;

            WebModule.autoTrap = true;

        } else {

            AutoTrap.clear();
        }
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

            if (page == 1) {

                page = 0;

            } else {

                webSettings = false;
            }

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

        if (rh > radius * 2) {

            g.fill(
                rx,
                ry + radius,
                rx + rw,
                ry + rh - radius,
                color
            );
        }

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

    private void footer(
            GuiGraphics g
    ) {

        g.fill(
            x + 12,
            y + 203,
            x + W - 12,
            y + 204,
            0x30FFFFFF
        );

        g.drawString(
            font,
            "V2.4",
            x + 15,
            y + 211,
            0xFFAAAAAA
        );

        g.drawString(
            font,
            "FABRIC 1.21.11",
            x + 228,
            y + 211,
            0xFFAAAAAA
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
