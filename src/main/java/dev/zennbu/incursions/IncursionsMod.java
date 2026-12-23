package dev.zennbu.incursions;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class IncursionsMod implements ModInitializer {
    public static final String MOD_ID = "incursions";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("Incursions loaded. Awaiting the client-side cinematic controller.");
    }
}
