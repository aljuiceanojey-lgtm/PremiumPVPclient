package com.monochrome;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MonochromeClient
        implements ClientModInitializer {

    public static final String MOD_ID =
        "monochrome";

    public static final String VERSION =
        "2.6.0";

    public static final Logger LOGGER =
        LoggerFactory.getLogger(MOD_ID);

    public static KeyMapping menuKey;

    public static KeyMapping webKey;

    public static KeyMapping triggerKey;

    private static int webPriorityTicks;

    @Override
    public void onInitializeClient() {

        menuKey =
            KeyBindingHelper.registerKeyBinding(

                new KeyMapping(

                    "Open Monochrome",

                    InputConstants.Type.KEYSYM,

                    GLFW.GLFW_KEY_RIGHT_SHIFT,

                    KeyMapping.Category.MISC
                )
            );

        webKey =
            KeyBindingHelper.registerKeyBinding(

                new KeyMapping(

                    "Monochrome Web",

                    InputConstants.Type.KEYSYM,

                    GLFW.GLFW_KEY_F12,

                    KeyMapping.Category.MISC
                )
            );

        triggerKey =
            KeyBindingHelper.registerKeyBinding(

                new KeyMapping(

                    "Monochrome TriggerBot",

                    InputConstants.Type.KEYSYM,

                    GLFW.GLFW_KEY_UNKNOWN,

                    KeyMapping.Category.MISC
                )
            );

        ClientTickEvents.END_CLIENT_TICK.register(
            client -> {

                while (menuKey.consumeClick()) {

                    if (client.player != null

                            && client.screen == null) {

                        client.setScreen(
                            new PremiumMenu()
                        );
                    }
                }

                while (triggerKey.consumeClick()) {

                    if (client.player != null

                            && client.screen == null) {

                        TriggerBot.enabled =
                            !TriggerBot.enabled;
                    }
                }

                while (webKey.consumeClick()) {

                    if (client.player != null

                            && client.level != null

                            && client.screen == null

                            && WebModule.enabled) {

                        WebModule.activate(client);

                        webPriorityTicks = 14;
                    }
                }

                WebModule.tick(client);

                AutoTrap.tick(client);

                if (webPriorityTicks > 0) {

                    webPriorityTicks--;

                } else {

                    TriggerBot.tick(client);
                }

                if (client.player == null) {

                    webPriorityTicks = 0;

                    AutoTrap.clear();
                }
            }
        );

        LOGGER.info(
            "Monochrome V{} initialized!",
            VERSION
        );
    }
        }
