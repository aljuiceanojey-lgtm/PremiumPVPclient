package com.monochrome;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MonochromeClient implements ClientModInitializer {

    public static final String MOD_ID = "monochrome";

    public static final Logger LOGGER =
            LoggerFactory.getLogger(MOD_ID);

    private static KeyMapping openMenu;

    @Override
    public void onInitializeClient() {

        openMenu = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                "Open Monochrome Menu",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyMapping.Category.MISC
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {

            while (openMenu.consumeClick()) {

                if (client.screen == null
                        && client.player != null) {

                    client.setScreen(new PremiumMenu());
                }
            }
        });

        LOGGER.info("Monochrome loaded successfully!");
        LOGGER.info("Press RIGHT SHIFT to open the menu.");
    }
}
