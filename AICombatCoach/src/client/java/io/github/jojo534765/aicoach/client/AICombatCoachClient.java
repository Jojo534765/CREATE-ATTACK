package io.github.jojo534765.aicoach.client;
import net.fabricmc.api.ClientModInitializer;import net.minecraft.client.renderer.entity.EntityRenderers;import io.github.jojo534765.aicoach.client.render.CoachBotRenderer;import io.github.jojo534765.aicoach.entity.CoachEntityTypes;
public final class AICombatCoachClient implements ClientModInitializer{@Override public void onInitializeClient(){EntityRenderers.register(CoachEntityTypes.COACH_BOT,CoachBotRenderer::new);}}
