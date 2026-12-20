package com.monochrome;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MonochromeClient
        implements ClientModInitializer {

    public static final String MOD_ID =
        "monochrome";

    public static final String VERSION =
        "2.7.0";

    public static final Logger LOGGER =
        LoggerFactory.getLogger(MOD_ID);

    public static KeyMapping menuKey;

    public static KeyMapping webKey;

    public static KeyMapping triggerKey;

    public static KeyMapping cameraKey;

    private static int webPriorityTicks;

    @Override
    public void onInitializeClient() {

        registerKeybinds();

        registerMenuButton();

        registerClientTicks();

        LOGGER.info(
            "Monochrome V{} initialized!",
            VERSION
        );
    }

    private void registerKeybinds() {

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

        cameraKey =
            KeyBindingHelper.registerKeyBinding(

                new KeyMapping(

                    "Monochrome Camera Lock",

                    InputConstants.Type.KEYSYM,

                    GLFW.GLFW_KEY_UNKNOWN,

                    KeyMapping.Category.MISC
                )
            );
    }

    private void registerMenuButton() {

        ScreenEvents.AFTER_INIT.register(

            (client, screen, scaledWidth, scaledHeight) -> {

                if (!(screen instanceof PremiumMenu)) {

                    return;
                }

                int panelX =
                    (scaledWidth - 320) / 2;

                int panelY =
                    (scaledHeight - 228) / 2;

                Button cameraButton =
                    Button.builder(

                        Component.literal(
                            PlacementCamera.getDisplayName()
                        ),

                        button -> {

                            PlacementCamera.toggle();

                            button.setMessage(

                                Component.literal(

                                    PlacementCamera
                                        .getDisplayName()
                                )
                            );
                        }

                    ).bounds(

                        panelX + 8,

                        panelY + 84,

                        78,

                        20

                    ).build();

                Screens.getButtons(screen)
                    .add(cameraButton);
            }
        );
    }

    private void registerClientTicks() {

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

                while (cameraKey.consumeClick()) {

                    if (client.player != null

                            && client.screen == null) {

                        PlacementCamera.toggle();

                        client.player.displayClientMessage(

                            Component.literal(

                                PlacementCamera
                                    .getDisplayName()
                            ),

                            true
                        );
                    }
                }

                while (triggerKey.consumeClick()) {

                    if (client.player != null

                            && client.screen == null) {

                        TriggerBot.enabled =

                            !TriggerBot.enabled;

                        client.player.displayClientMessage(

                            Component.literal(

                                "TriggerBot: "

                                    + (TriggerBot.enabled

                                        ? "ON"

                                        : "OFF")
                            ),

                            true
                        );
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

                PlacementCamera.tick(client);

                if (webPriorityTicks > 0) {

                    webPriorityTicks--;

                } else {

                    TriggerBot.tick(client);
                }

                if (client.player == null) {

                    webPriorityTicks = 0;

                    PlacementCamera.clear();

                    AutoTrap.clear();
                }
            }
        );
    }
        }
