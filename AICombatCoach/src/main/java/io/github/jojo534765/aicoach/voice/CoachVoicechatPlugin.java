package io.github.jojo534765.aicoach.voice;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;

/** Simple Voice Chat plugin entry point for the AI Combat Coach. */
public final class CoachVoicechatPlugin implements VoicechatPlugin {
    @Override
    public String getPluginId() {
        return "aicoach_voice";
    }

    @Override
    public void initialize(VoicechatApi api) {
        CoachVoiceService.initialize(api);
    }

    @Override
    public void registerEvents(EventRegistration registration) {
        registration.registerEvent(MicrophonePacketEvent.class, CoachVoiceService::onMicrophonePacket);
    }
}
