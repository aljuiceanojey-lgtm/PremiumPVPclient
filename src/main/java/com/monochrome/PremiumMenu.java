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

    private int page = 0;

    private int listening = 0;

    private long openedAt;

    private long lastFrame;

    private final float[] switches =
        new float[2];

    private final float[] hover =
        new float[2];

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

        lastFrame = openedAt;

        switches[0] =
            WebModule.enabled ? 1F : 0F;

        switches[1] =
            TriggerBot.enabled ? 1F : 0F;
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
            int mx,
            int my,
            float delta
    ) {

        long now = System.nanoTime();

        float dt = Math.min(

            0.1F,

            (now - lastFrame)
                / 1_000_000_000F
        );

        lastFrame = now;

        float progress = Math.min(

            1F,

            (now - openedAt)
                / 240_000_000F
        );

        float ease =

            1F - (float) Math.pow(
                1F - progress,
                3
            );

        x = (width - W) / 2;

        y = (height - H) / 2

            + (int) ((1F - ease) * 14);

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

        if (page == 0) {

            combat(g, mx, my, dt);

        } else {

            settings(g, mx, my);
        }

        footer(g);

        super.render(
            g,
            mx,
            my,
            delta
        );
    }

    private void header(
            GuiGraphics g,
            int mx,
            int my
    ) {

        text(
            g,
            "M O N O C H R O M E",
            15,
            15,
            0xFFFFFFFF
        );

        text(
            g,
            "PREMIUM",
            241,
            15,
            0xFFAAAAAA
        );

        if (inside(mx, my, 294, 8, 22, 22)) {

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

        text(
            g,
            "X",
            301,
            15,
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

        text(
            g,
            "COMBAT",
            34,
            56,
            0xFFFFFFFF
        );

        int active = 0;

        if (WebModule.enabled) {

            active++;
        }

        if (TriggerBot.enabled) {

            active++;
        }

        text(
            g,
            "Active: " + active,
            15,
            181,
            0xFF999999
        );
    }

    private void combat(
            GuiGraphics g,
            int mx,
            int my,
            float dt
    ) {

        text(
            g,
            "COMBAT",
            108,
            49,
            0xFFFFFFFF
        );

        card(
            g,
            0,
            "WEB",
            "Smart prediction",
            65,
            WebModule.enabled,
            mx,
            my,
            dt
        );

        card(
            g,
            1,
            "TRIGGERBOT",
            "Crosshair attack",
            121,
            TriggerBot.enabled,
            mx,
            my,
            dt
        );

        text(
            g,
            "LMB Toggle   RMB Settings",
            109,
            183,
            0xFF999999
        );
    }

    private void card(
            GuiGraphics g,
            int index,
            String name,
            String description,
            int row,
            boolean enabled,
            int mx,
            int my,
            float dt
    ) {

        boolean hovered = inside(

            mx,
            my,

            107,
            row,

            200,
            48
        );

        float target = enabled ? 1F : 0F;

        switches[index] +=

            (target - switches[index])

            * (1F - (float) Math.exp(-16F * dt));

        hover[index] +=

            ((hovered ? 1F : 0F) - hover[index])

            * (1F - (float) Math.exp(-14F * dt));

        int alpha = (int) (

            20

            + hover[index] * 23

            + switches[index] * 22
        );

        rounded(
            g,
            x + 107,
            y + row,
            200,
            48,
            7,
            (alpha << 24) | 0xFFFFFF
        );

        text(
            g,
            name,
            118,
            row + 11,
            0xFFFFFFFF
        );

        text(
            g,
            description,
            118,
            row + 28,
            0xFFBBBBBB
        );

        drawSwitch(

            g,

            x + 268,

            y + row + 17,

            switches[index]
        );
    }

    private void settings(
            GuiGraphics g,
            int mx,
            int my
    ) {

        text(
            g,
            "< BACK",
            107,
            48,
            0xFFCCCCCC
        );

        String title = switch (page) {

            case 1 -> "WEB 1/2";

            case 2 -> "TRAP 2/2";

            default -> "TRIGGERBOT";
        };

        text(
            g,
            title,
            296 - font.width(title),
            48,
            0xFFFFFFFF
        );

        if (page == 1) {

            setting(
                g,
                "Enabled",
                onOff(WebModule.enabled),
                0,
                mx,
                my
            );

            setting(
                g,
                "Keybind",
                keyName(
                    MonochromeClient.webKey,
                    1
                ),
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
                "Auto Swap",
                onOff(WebModule.autoSwap),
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

            navigation(
                g,
                "TRAP SETTINGS >",
                mx,
                my
            );

        } else if (page == 2) {

            setting(
                g,
                "Auto Trap",
                onOff(WebModule.autoTrap),
                0,
                mx,
                my
            );

            setting(
                g,
                "BOT Trap",
                onOff(AutoTrap.botTrap),
                1,
                mx,
                my
            );

            setting(
                g,
                "Block ESP",
                onOff(AutoTrap.blockESP),
                2,
                mx,
                my
            );

            setting(
                g,
                "Trap Blocks",
                AutoTrap.getBlockModeName(),
                3,
                mx,
                my
            );

            setting(
                g,
                "Build Roof",
                onOff(AutoTrap.buildRoof),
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

            navigation(
                g,
                "< WEB SETTINGS",
                mx,
                my
            );

        } else if (page == 3) {

            setting(
                g,
                "Enabled",
                onOff(TriggerBot.enabled),
                0,
                mx,
                my
            );

            setting(
                g,
                "Target",
                TriggerBot.getTargetName(),
                1,
                mx,
                my
            );

            setting(
                g,
                "Weapon Only",
                onOff(TriggerBot.weaponOnly),
                2,
                mx,
                my
            );

            setting(
                g,
                "Full Cooldown",
                onOff(TriggerBot.fullCooldown),
                3,
                mx,
                my
            );

            setting(
                g,
                "Ignore Invisible",
                onOff(TriggerBot.ignoreInvisible),
                4,
                mx,
                my
            );

            setting(
                g,
                "Ignore Teams",
                onOff(TriggerBot.ignoreTeammates),
                5,
                mx,
                my
            );

            setting(
                g,
                "Keybind",
                keyName(
                    MonochromeClient.triggerKey,
                    2
                ),
                6,
                mx,
                my
            );
        }
    }

    private void navigation(
            GuiGraphics g,
            String label,
            int mx,
            int my
    ) {

        boolean hovered =
            inside(mx, my, 107, 182, 200, 18);

        g.drawCenteredString(
            font,
            label,
            x + 207,
            y + 187,
            hovered
                ? 0xFFFFFFFF
                : 0xFFAAAAAA
        );
    }

    private String keyName(
            KeyMapping mapping,
            int type
    ) {

        if (listening == type) {

            return "Press key...";
        }

        return mapping
            .getTranslatedKeyMessage()
            .getString();
    }

    private void setting(
            GuiGraphics g,
            String label,
            String value,
            int index,
            int mx,
            int my
    ) {

        int row = 62 + index * 20;

        boolean hovered = inside(

            mx,

            my,

            107,

            row,

            200,

            18
        );

        rounded(
            g,
            x + 107,
            y + row,
            200,
            18,
            4,
            hovered
                ? 0x35FFFFFF
                : 0x19FFFFFF
        );

        text(
            g,
            label,
            115,
            row + 5,
            0xFFDDDDDD
        );

        text(
            g,
            value,
            296 - font.width(value),
            row + 5,
            0xFFFFFFFF
        );
    }

    private void drawSwitch(
            GuiGraphics g,
            int sx,
            int sy,
            float animation
    ) {

        int alpha = (int) (

            70 + animation * 150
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
            (int) (animation * 14);

        int shade =
            (int) (255 - animation * 235);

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

        if (button == 0

                && inside(mx, my, 294, 8, 22, 22)) {

            onClose();

            return true;
        }

        if (button == 0

                && inside(mx, my, 8, 47, 78, 27)) {

            page = 0;

            listening = 0;

            return true;
        }

        if (page == 0) {

            if (inside(mx, my, 107, 65, 200, 48)) {

                if (button == 0) {

                    toggleWeb();

                } else if (button == 1) {

                    page = 1;
                }

                return true;
            }

            if (inside(mx, my, 107, 121, 200, 48)) {

                if (button == 0) {

                    TriggerBot.enabled =
                        !TriggerBot.enabled;

                } else if (button == 1) {

                    page = 3;
                }

                return true;
            }

        } else if (button == 0) {

            if (inside(mx, my, 107, 43, 65, 18)) {

                page = page == 2 ? 1 : 0;

                listening = 0;

                return true;
            }

            if (page != 3

                    && inside(
                        mx,
                        my,
                        107,
                        182,
                        200,
                        18
                    )) {

                page = page == 1 ? 2 : 1;

                listening = 0;

                return true;
            }

            int rows = page == 3 ? 7 : 6;

            for (int index = 0;

                    index < rows;

                    index++) {

                int row = 62 + index * 20;

                if (!inside(

                        mx,

                        my,

                        107,

                        row,

                        200,

                        18
                )) {

                    continue;
                }

                listening = 0;

                if (page == 1) {

                    webSetting(index);

                } else if (page == 2) {

                    trapSetting(index);

                } else {

                    triggerSetting(index);
                }

                return true;
            }
        }

        return super.mouseClicked(
            event,
            doubleClick
        );
    }

    private void webSetting(int index) {

        switch (index) {

            case 0 -> toggleWeb();

            case 1 -> listening = 1;

            case 2 -> WebModule.prediction =
                !WebModule.prediction;

            case 3 -> WebModule.cycleTarget();

            case 4 -> WebModule.autoSwap =
                !WebModule.autoSwap;

            case 5 -> toggleBot();
        }
    }

    private void trapSetting(int index) {

        switch (index) {

            case 0 -> {

                WebModule.autoTrap =
                    !WebModule.autoTrap;

                if (!WebModule.autoTrap) {

                    AutoTrap.botTrap = false;

                    AutoTrap.clear();
                }
            }

            case 1 -> toggleBot();

            case 2 -> AutoTrap.blockESP =
                !AutoTrap.blockESP;

            case 3 -> AutoTrap.cycleBlockMode();

            case 4 -> {

                AutoTrap.buildRoof =
                    !AutoTrap.buildRoof;

                AutoTrap.clear();
            }

            case 5 -> AutoTrap.clear();
        }
    }

    private void triggerSetting(int index) {

        switch (index) {

            case 0 -> TriggerBot.enabled =
                !TriggerBot.enabled;

            case 1 -> TriggerBot.cycleTarget();

            case 2 -> TriggerBot.weaponOnly =
                !TriggerBot.weaponOnly;

            case 3 -> TriggerBot.fullCooldown =
                !TriggerBot.fullCooldown;

            case 4 -> TriggerBot.ignoreInvisible =
                !TriggerBot.ignoreInvisible;

            case 5 -> TriggerBot.ignoreTeammates =
                !TriggerBot.ignoreTeammates;

            case 6 -> listening = 2;
        }
    }

    private void toggleWeb() {

        WebModule.enabled =
            !WebModule.enabled;

        if (!WebModule.enabled) {

            AutoTrap.clear();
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

        if (listening != 0) {

            if (event.key()
                    == GLFW.GLFW_KEY_ESCAPE) {

                listening = 0;

                return true;
            }

            if (event.key()
                    != GLFW.GLFW_KEY_UNKNOWN) {

                KeyMapping mapping =

                    listening == 1

                        ? MonochromeClient.webKey

                        : MonochromeClient.triggerKey;

                int key = event.key();

                if (key == GLFW.GLFW_KEY_BACKSPACE

                        || key == GLFW.GLFW_KEY_DELETE) {

                    mapping.setKey(
                        InputConstants.UNKNOWN
                    );

                } else {

                    mapping.setKey(

                        InputConstants.Type.KEYSYM
                            .getOrCreate(key)
                    );
                }

                KeyMapping.resetMapping();

                minecraft.options.save();

                listening = 0;
            }

            return true;
        }

        if (event.key() == GLFW.GLFW_KEY_ESCAPE

                && page != 0) {

            page = page == 2 ? 1 : 0;

            return true;
        }

        return super.keyPressed(event);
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

        text(
            g,
            "V2.6",
            15,
            211,
            0xFFAAAAAA
        );

        text(
            g,
            "FABRIC 1.21.11",
            228,
            211,
            0xFFAAAAAA
        );
    }

    private void text(
            GuiGraphics g,
            String value,
            int tx,
            int ty,
            int color
    ) {

        g.drawString(

            font,

            value,

            x + tx,

            y + ty,

            color
        );
    }

    private String onOff(boolean enabled) {

        return enabled ? "ON" : "OFF";
    }

    private boolean inside(
            double mx,
            double my,
            int rx,
            int ry,
            int rw,
            int rh
    ) {

        return mx >= x + rx

            && mx < x + rx + rw

            && my >= y + ry

            && my < y + ry + rh;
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

                    radius * radius

                    - dy * dy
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
}
