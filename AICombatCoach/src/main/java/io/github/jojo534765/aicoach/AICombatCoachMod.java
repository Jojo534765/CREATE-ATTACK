package io.github.jojo534765.aicoach;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;

import io.github.jojo534765.aicoach.chat.CoachChatHandler;
import io.github.jojo534765.aicoach.command.CoachCommands;
import io.github.jojo534765.aicoach.entity.CoachEntityTypes;

public final class AICombatCoachMod implements ModInitializer {
    public static final String MOD_ID = "aicoach";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        CoachEntityTypes.initialize();
        CoachCommands.register();
        CoachChatHandler.register();
        LOGGER.info("AI Combat Coach 0.3.0 initialized: local Ollama retrieval chat and Simple Voice Chat integration");
    }
}
