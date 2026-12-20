package com.monochrome;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MonochromeClient implements ClientModInitializer {

    public static final String MOD_ID = "monochrome";

    public static final String MOD_NAME = "Monochrome";

    public static final String VERSION = "1.0.0";

    public static final Logger LOGGER =
            LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitializeClient() {

        LOGGER.info("=================================");

        LOGGER.info("       M O N O C H R O M E       ");

        LOGGER.info("        Premium Interface        ");

        LOGGER.info("         Minecraft 1.21.11       ");

        LOGGER.info("            Fabric               ");

        LOGGER.info("=================================");

        LOGGER.info("Monochrome initialized successfully!");
    }
}
