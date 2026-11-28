package io.github.jojo534765.aicoach.voice;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioFormat;

import com.google.gson.JsonParser;

import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatServerApi;
import de.maxhenkel.voicechat.api.audiochannel.AudioPlayer;
import de.maxhenkel.voicechat.api.audiochannel.EntityAudioChannel;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import de.maxhenkel.voicechat.api.opus.OpusEncoder;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vosk.Model;
import org.vosk.Recognizer;

import io.github.jojo534765.aicoach.chat.CoachChatHandler;
import io.github.jojo534765.aicoach.entity.CoachBotEntity;

/**
 * Local German STT (Vosk) and TTS (Piper) over the official Simple Voice Chat API.
 * Model files are downloaded only when the owner explicitly runs /coachbot voice setup.
 */
public final class CoachVoiceService {
    private static final Logger LOGGER = LoggerFactory.getLogger("aicoach-voice");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(15))
            .build();
    private static final ExecutorService INSTALLER = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "AI-Combat-Coach-Voice-Setup");
        thread.setDaemon(true);
        return thread;
    });
    private static final ExecutorService SPEECH_OUTPUT = Executors.newFixedThreadPool(2, r -> {
        Thread thread = new Thread(r, "AI-Combat-Coach-TTS");
        thread.setDaemon(true);
        return thread;
    });
    private static final ConcurrentHashMap<UUID, Session> SESSIONS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, EntityAudioChannel> CHANNELS = new ConcurrentHashMap<>();
    private static volatile VoicechatServerApi voicechat;
    private static volatile Model voskModel;
    private static volatile String lastInstallError;

    private static final Path VOICE_ROOT = FabricLoader.getInstance().getConfigDir()
            .resolve("ai-combat-coach").resolve("voice");
    private static final Path NATIVE_DIR = VOICE_ROOT.resolve("native");
    private static final Path VOSK_MODEL_DIR = VOICE_ROOT.resolve("models").resolve("vosk-model-small-de-0.15");
    private static final Path PIPER_DIR = VOICE_ROOT.resolve("piper");
    private static final Path PIPER_BINARY = PIPER_DIR.resolve("piper").resolve("piper");
    private static final Path PIPER_MODEL = VOICE_ROOT.resolve("piper-voice")
            .resolve("de_DE-thorsten-high.onnx");
    private static final Path PIPER_CONFIG = VOICE_ROOT.resolve("piper-voice")
            .resolve("de_DE-thorsten-high.onnx.json");

    private CoachVoiceService() {
    }

    public static void initialize(VoicechatApi api) {
        if (api instanceof VoicechatServerApi serverApi) {
            voicechat = serverApi;
            LOGGER.info("Simple Voice Chat API connected to AI Combat Coach");
            if (voiceFilesExist()) {
                tryLoadVosk();
            }
        }
    }

    public static void onMicrophonePacket(MicrophonePacketEvent event) {
        VoicechatServerApi api = voicechat;
        if (api == null || voskModel == null) {
            return;
        }
        var sender = event.getSenderConnection();
        if (sender == null || sender.getPlayer() == null) {
            return;
        }
        Object rawPlayer = sender.getPlayer().getPlayer();
        if (!(rawPlayer instanceof ServerPlayer player) || player.isRemoved()) {
            return;
        }
        if (findOwnedBot(player) == null) {
            return;
        }

        MinecraftServer server = ((ServerLevel) player.level()).getServer();
        byte[] opus = event.getPacket().getOpusEncodedData();
        if (opus == null || opus.length == 0) {
            return;
        }

        try {
            UUID playerId = player.getUUID();
            Session session = SESSIONS.get(playerId);
            if (session == null) {
                Session created = new Session(api);
                Session existing = SESSIONS.putIfAbsent(playerId, created);
                session = existing == null ? created : existing;
            }
            session.accept(opus, player, server);
        } catch (Exception exception) {
            LOGGER.warn("Could not process microphone packet for {}", player.getUUID().toString(), exception);
        }
    }

    public static void status(ServerPlayer player) {
        boolean apiReady = voicechat != null;
        boolean sttReady = voskModel != null;
        boolean ttsReady = Files.isExecutable(PIPER_BINARY) && Files.exists(PIPER_MODEL) && Files.exists(PIPER_CONFIG);
        String message = "Simple Voice Chat API: " + (apiReady ? "verbunden" : "nicht gefunden")
                + " | Spracherkennung: " + (sttReady ? "bereit" : "nicht eingerichtet")
                + " | Stimme: " + (ttsReady ? "bereit" : "nicht eingerichtet");
        if (lastInstallError != null) {
            message += " | Letzter Setup-Fehler: " + lastInstallError;
        }
        player.sendSystemMessage(Component.literal("§b[Combat Coach] §f" + message));
    }

    public static void setup(ServerPlayer player) {
        MinecraftServer server = ((ServerLevel) player.level()).getServer();
        player.sendSystemMessage(Component.literal(
                "§b[Combat Coach] §7Voice-Setup startet. Es werden Piper, ein deutsches Vosk-Modell und die Sprachbibliothek heruntergeladen (insgesamt ungefähr 200–300 MB)."));
        INSTALLER.submit(() -> {
            String message;
            try {
                if (!System.getProperty("os.name", "").toLowerCase().contains("linux")) {
                    throw new IllegalStateException("Das automatische Piper-Setup ist in dieser Version für Linux/Bazzite ausgelegt.");
                }
                Files.createDirectories(VOICE_ROOT);
                Files.createDirectories(NATIVE_DIR);
                Files.createDirectories(VOICE_ROOT.resolve("models"));
                Files.createDirectories(VOICE_ROOT.resolve("piper-voice"));
                Files.createDirectories(PIPER_DIR);

                Path nativeZip = VOICE_ROOT.resolve("vosk-linux-x86_64-0.3.45.zip");
                downloadIfMissing("https://github.com/alphacep/vosk-api/releases/download/v0.3.45/vosk-linux-x86_64-0.3.45.zip", nativeZip);
                if (!containsFile(NATIVE_DIR, "libvosk.so")) {
                    unzipSafely(nativeZip, NATIVE_DIR);
                }

                Path modelZip = VOICE_ROOT.resolve("vosk-model-small-de-0.15.zip");
                downloadIfMissing("https://alphacephei.com/vosk/models/vosk-model-small-de-0.15.zip", modelZip);
                if (!Files.isDirectory(VOSK_MODEL_DIR)) {
                    unzipSafely(modelZip, VOICE_ROOT.resolve("models"));
                }

                Path piperArchive = VOICE_ROOT.resolve("piper_linux_x86_64.tar.gz");
                downloadIfMissing("https://github.com/rhasspy/piper/releases/download/2023.11.14-2/piper_linux_x86_64.tar.gz", piperArchive);
                if (!Files.isExecutable(PIPER_BINARY)) {
                    Process process = new ProcessBuilder("tar", "-xzf", piperArchive.toString(), "-C", PIPER_DIR.toString())
                            .redirectErrorStream(true)
                            .start();
                    String tarOutput;
                    try (InputStream input = process.getInputStream()) {
                        tarOutput = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    }
                    if (!process.waitFor(180, TimeUnit.SECONDS) || process.exitValue() != 0) {
                        throw new IllegalStateException("Piper-Archiv konnte nicht entpackt werden: " + tarOutput);
                    }
                    PIPER_BINARY.toFile().setExecutable(true);
                }

                downloadIfMissing(
                        "https://huggingface.co/rhasspy/piper-voices/resolve/main/de/de_DE/thorsten/high/de_DE-thorsten-high.onnx",
                        PIPER_MODEL);
                downloadIfMissing(
                        "https://huggingface.co/rhasspy/piper-voices/resolve/main/de/de_DE/thorsten/high/de_DE-thorsten-high.onnx.json",
                        PIPER_CONFIG);

                loadVoskModel();
                lastInstallError = null;
                message = "Voice-Setup abgeschlossen. Prüfe mit /coachbot voice status. Sprich im Simple-Voice-Chat-Kanal mit dem Wort 'Coach' am Anfang.";
            } catch (Exception exception) {
                lastInstallError = exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
                message = "Voice-Setup fehlgeschlagen: " + lastInstallError;
                LOGGER.error("Voice setup failed", exception);
            }

            String result = message;
            server.execute(() -> {
                if (!player.isRemoved()) {
                    player.sendSystemMessage(Component.literal("§b[Combat Coach] §f" + result));
                }
            });
        });
    }

    public static void speakForOwner(ServerPlayer player, String text) {
        CoachBotEntity bot = findOwnedBot(player);
        if (bot != null) {
            speak(bot, player, text);
        }
    }

    public static void speak(CoachBotEntity bot, ServerPlayer owner, String text) {
        if (voicechat == null || !Files.isExecutable(PIPER_BINARY)
                || !Files.exists(PIPER_MODEL) || !Files.exists(PIPER_CONFIG)
                || text == null || text.isBlank()) {
            return;
        }
        String spoken = text.replaceAll("https?://\\S+", "Link in Chat")
                .replaceAll("\\[[0-9]+\\]", "")
                .replaceAll("[§]", "")
                .replaceAll("\\s+", " ")
                .trim();
        if (spoken.length() > 700) {
            spoken = spoken.substring(0, 700);
        }
        String finalText = spoken;
        MinecraftServer server = ((ServerLevel) owner.level()).getServer();
        SPEECH_OUTPUT.submit(() -> {
            try {
                Path wav = Files.createTempFile(VOICE_ROOT, "coach-voice-", ".wav");
                Process process = new ProcessBuilder(
                        PIPER_BINARY.toString(),
                        "--model", PIPER_MODEL.toString(),
                        "--output_file", wav.toString())
                        .redirectErrorStream(true)
                        .start();
                try (OutputStream output = process.getOutputStream()) {
                    output.write(finalText.getBytes(StandardCharsets.UTF_8));
                }
                String outputText;
                try (InputStream input = process.getInputStream()) {
                    outputText = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                }
                if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
                    throw new IllegalStateException("Piper fehlgeschlagen: " + outputText);
                }

                short[] pcm = readWavAndResample(wav, 48000);
                Files.deleteIfExists(wav);
                server.execute(() -> playAtBot(bot, owner, pcm));
            } catch (Exception exception) {
                LOGGER.warn("Piper speech output failed", exception);
            }
        });
    }

    private static void playAtBot(CoachBotEntity bot, ServerPlayer owner, short[] pcm) {
        VoicechatServerApi api = voicechat;
        if (api == null || bot.isRemoved() || owner.isRemoved() || pcm.length == 0) {
            return;
        }
        try {
            EntityAudioChannel channel = CHANNELS.computeIfAbsent(bot.getUUID(), ignored -> {
                EntityAudioChannel created = api.createEntityAudioChannel(UUID.randomUUID(), api.fromEntity(bot));
                if (created != null) {
                    created.setDistance(32.0F);
                    channelFilter(created, owner);
                }
                return created;
            });
            if (channel == null || channel.isClosed()) {
                return;
            }

            OpusEncoder encoder = api.createEncoder();
            AudioPlayer audioPlayer = api.createAudioPlayer(channel, encoder, pcm);
            audioPlayer.setOnStopped(encoder::close);
            audioPlayer.startPlaying();
        } catch (Exception exception) {
            LOGGER.warn("Could not play coach voice through Simple Voice Chat", exception);
        }
    }

    private static void channelFilter(EntityAudioChannel channel, ServerPlayer owner) {
        UUID ownerId = owner.getUUID();
        channel.setFilter(target -> target.getUuid().equals(ownerId));
    }

    private static short[] readWavAndResample(Path wav, int targetRate) throws Exception {
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(wav.toFile())) {
            AudioFormat format = audio.getFormat();
            if (format.getSampleSizeInBits() != 16) {
                throw new IllegalStateException("Piper-WAV hat kein 16-bit-PCM-Format.");
            }
            byte[] bytes = audio.readAllBytes();
            int channels = format.getChannels();
            int inputFrames = bytes.length / (2 * channels);
            short[] mono = new short[inputFrames];
            ByteBuffer buffer = ByteBuffer.wrap(bytes).order(format.isBigEndian()
                    ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);
            for (int frame = 0; frame < inputFrames; frame++) {
                int sum = 0;
                for (int channel = 0; channel < channels; channel++) {
                    sum += buffer.getShort();
                }
                mono[frame] = (short) (sum / channels);
            }

            int sourceRate = Math.round(format.getSampleRate());
            if (sourceRate == targetRate) {
                return mono;
            }
            int outputLength = Math.max(1, (int) Math.round(mono.length * (double) targetRate / sourceRate));
            short[] output = new short[outputLength];
            for (int i = 0; i < outputLength; i++) {
                double sourceIndex = i * (double) sourceRate / targetRate;
                int left = Math.min((int) sourceIndex, mono.length - 1);
                int right = Math.min(left + 1, mono.length - 1);
                double fraction = sourceIndex - left;
                output[i] = (short) Math.round(mono[left] * (1.0 - fraction) + mono[right] * fraction);
            }
            return output;
        }
    }

    private static CoachBotEntity findOwnedBot(ServerPlayer player) {
        return player.level().getEntitiesOfClass(
                        CoachBotEntity.class,
                        player.getBoundingBox().inflate(32.0D),
                        bot -> player.getUUID().equals(bot.getOwnerId()))
                .stream()
                .findFirst()
                .orElse(null);
    }

    private static boolean voiceFilesExist() {
        return Files.isDirectory(VOSK_MODEL_DIR) && containsFile(NATIVE_DIR, "libvosk.so");
    }

    private static void tryLoadVosk() {
        if (voiceFilesExist() && voskModel == null) {
            INSTALLER.submit(() -> {
                try {
                    loadVoskModel();
                } catch (Exception exception) {
                    lastInstallError = exception.getMessage();
                    LOGGER.warn("Could not load Vosk speech model", exception);
                }
            });
        }
    }

    private static synchronized void loadVoskModel() throws Exception {
        if (voskModel != null) {
            return;
        }
        Path library;
        try (var paths = Files.walk(NATIVE_DIR)) {
            library = paths
                    .filter(path -> path.getFileName() != null && path.getFileName().toString().equals("libvosk.so"))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("libvosk.so fehlt nach dem Setup."));
        }
        System.setProperty("jna.library.path", library.getParent().toString());
        voskModel = new Model(VOSK_MODEL_DIR.toString());
        LOGGER.info("German Vosk speech model loaded");
    }

    private static void downloadIfMissing(String url, Path target) throws Exception {
        if (Files.exists(target) && Files.size(target) > 1024) {
            return;
        }
        Files.createDirectories(target.getParent());
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofMinutes(8))
                .header("User-Agent", "AI-Combat-Coach/0.3")
                .GET()
                .build();
        HttpResponse<InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
        if (response.statusCode() != 200) {
            response.body().close();
            throw new IllegalStateException("Download fehlgeschlagen (HTTP " + response.statusCode() + "): " + url);
        }
        try (InputStream input = response.body(); OutputStream output = Files.newOutputStream(target)) {
            input.transferTo(output);
        }
        if (Files.size(target) < 1024) {
            throw new IllegalStateException("Download war unvollständig: " + target.getFileName());
        }
    }

    private static void unzipSafely(Path zipFile, Path destination) throws Exception {
        Files.createDirectories(destination);
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(zipFile))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path output = destination.resolve(entry.getName()).normalize();
                if (!output.startsWith(destination.normalize())) {
                    throw new IllegalStateException("Unsicherer Zip-Dateipfad: " + entry.getName());
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(output);
                } else {
                    Files.createDirectories(output.getParent());
                    Files.copy(zip, output, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                zip.closeEntry();
            }
        }
    }

    private static boolean containsFile(Path root, String fileName) {
        if (!Files.exists(root)) {
            return false;
        }
        try (var paths = Files.walk(root)) {
            return paths.anyMatch(path -> path.getFileName() != null && path.getFileName().toString().equals(fileName));
        } catch (Exception ignored) {
            return false;
        }
    }

    private static short[] downsample48kTo16k(short[] input) {
        if (input.length < 3) {
            return new short[0];
        }
        int outputLength = input.length / 3;
        short[] output = new short[outputLength];
        for (int i = 0; i < outputLength; i++) {
            int offset = i * 3;
            output[i] = (short) ((input[offset] + input[offset + 1] + input[offset + 2]) / 3);
        }
        return output;
    }

    private static final class Session {
        private final OpusDecoder decoder;
        private final Recognizer recognizer;
        private final ExecutorService queue;

        private Session(VoicechatServerApi api) throws Exception {
            decoder = api.createDecoder();
            recognizer = new Recognizer(voskModel, 16000.0F);
            queue = Executors.newSingleThreadExecutor(r -> {
                Thread thread = new Thread(r, "AI-Combat-Coach-STT");
                thread.setDaemon(true);
                return thread;
            });
        }

        private void accept(byte[] opus, ServerPlayer player, MinecraftServer server) {
            byte[] copy = opus.clone();
            queue.submit(() -> {
                try {
                    short[] decoded = decoder.decode(copy);
                    short[] pcm16k = downsample48kTo16k(decoded);
                    if (pcm16k.length == 0) {
                        return;
                    }
                    if (recognizer.acceptWaveForm(pcm16k, pcm16k.length)) {
                        String json = recognizer.getResult();
                        String transcript = JsonParser.parseString(json).getAsJsonObject()
                                .get("text").getAsString().trim();
                        if (!transcript.isBlank() && transcript.toLowerCase().contains("coach")) {
                            server.execute(() -> {
                                if (!player.isRemoved()) {
                                    CoachChatHandler.handleSpokenText(player, transcript);
                                }
                            });
                        }
                    }
                } catch (Exception exception) {
                    LOGGER.debug("Voice recognition frame failed", exception);
                }
            });
        }
    }
}
