package com.monochrome;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MonochromeClient implements ClientModInitializer {

    public static final String MOD_ID = "monochrome";

    public static final String VERSION = "2.7.1";

    public static final Logger LOGGER =
        LoggerFactory.getLogger(MOD_ID);

    public static KeyMapping menuKey;

    public static KeyMapping webKey;

    public static KeyMapping triggerKey;

    private static int combatPauseTicks = 0;

    private static Object previousLevel;

    @Override
    public void onInitializeClient() {

        menuKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                "Open Monochrome",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.MISC
            )
        );

        webKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                "Monochrome Web",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_F12,
                KeyMapping.Category.MISC
            )
        );

        triggerKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                "Monochrome TriggerBot",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyMapping.Category.MISC
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(
            MonochromeClient::onClientTick
        );

        LOGGER.info(
            "Monochrome {} initialized - Visible Placement",
            VERSION
        );
    }

    private static void onClientTick(Minecraft mc) {

        if (mc.player == null || mc.level == null) {

            resetModules();

            previousLevel = null;

            drainKeys();

            return;
        }

        if (previousLevel != mc.level) {

            resetModules();

            previousLevel = mc.level;
        }

        while (menuKey.consumeClick()) {

            if (mc.screen == null) {

                WebModule.cancel();

                PlacementCamera.clear();

                mc.setScreen(new PremiumMenu());
            }
        }

        if (mc.screen != null) {

            WebModule.cancel();

            PlacementCamera.clear();

            drainCombatKeys();

            return;
        }

        if (!mc.isWindowActive()) {

            WebModule.cancel();

            AutoTrap.clear();

            PlacementCamera.clear();

            drainCombatKeys();

            return;
        }

        if (!mc.player.isAlive()
            || mc.player.isSpectator()) {

            resetModules();

            drainCombatKeys();

            return;
        }

        /*
         * Emergency stop:
         * Hold the normal sneak key.
         */

        if (mc.options.keyShift.isDown()) {

            boolean wasActive =
                WebModule.isBusy()
                || AutoTrap.isActive()
                || PlacementCamera.isRotating();

            WebModule.cancel();

            AutoTrap.clear();

            PlacementCamera.clear();

            combatPauseTicks = 4;

            drainCombatKeys();

            if (wasActive) {

                mc.player.displayClientMessage(
                    Component.literal(
                        "Monochrome • Placement stopped"
                    ),
                    true
                );
            }

            return;
        }

        while (triggerKey.consumeClick()) {

            TriggerBot.enabled = !TriggerBot.enabled;

            mc.player.displayClientMessage(
                Component.literal(
                    "TriggerBot • "
                    + (TriggerBot.enabled
                        ? "ON"
                        : "OFF")
                ),
                true
            );
        }

        while (webKey.consumeClick()) {

            if (WebModule.enabled) {

                WebModule.activate(mc);

            } else {

                mc.player.displayClientMessage(
                    Component.literal(
                        "WEB • Enable in COMBAT"
                    ),
                    true
                );
            }
        }

        /*
         * Priority 1: WEB targeting and rotation.
         */

        boolean webWasBusy = WebModule.isBusy();

        WebModule.tick(mc);

        /*
         * Priority 2: Compact trap construction.
         */

        boolean trapWasActive = AutoTrap.isActive();

        AutoTrap.tick(mc);

        /*
         * Priority 3: TriggerBot.
         *
         * Do not attack while automatically
         * rotating or placing blocks.
         */

        if (webWasBusy
            || trapWasActive
            || WebModule.isBusy()
            || AutoTrap.isActive()
            || PlacementCamera.isRotating()) {

            combatPauseTicks = 3;

            return;
        }

        if (combatPauseTicks > 0) {

            combatPauseTicks--;

            return;
        }

        TriggerBot.tick(mc);
    }

    private static void resetModules() {

        WebModule.cancel();

        AutoTrap.clear();

        PlacementCamera.clear();

        MovementPrediction.clear();

        combatPauseTicks = 0;
    }

    private static void drainCombatKeys() {

        while (webKey.consumeClick()) {
            // Discard pending clicks.
        }

        while (triggerKey.consumeClick()) {
            // Discard pending clicks.
        }
    }

    private static void drainKeys() {

        while (menuKey.consumeClick()) {
            // Discard pending clicks.
        }

        drainCombatKeys();
    }
}
