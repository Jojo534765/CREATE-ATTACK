package io.github.jojo534765.aicoach.chat;

import java.util.Comparator;
import java.util.Locale;

import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import io.github.jojo534765.aicoach.entity.CoachBotEntity;

/**
 * Early rule-based chat interface. This is deliberately labelled as scripted:
 * the local language model and speech pipeline are future work.
 */
public final class CoachChatHandler {
    private CoachChatHandler() {
    }

    public static void register() {
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, boundChatType) -> {
            CoachBotEntity bot = findOwnedBot(sender);
            if (bot == null) {
                return;
            }

            String input = message.signedContent();
            if (input == null || input.isBlank()) {
                return;
            }

            String normalized = input.toLowerCase(Locale.ROOT)
                    .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                    .replaceAll("\\s+", " ")
                    .trim();

            if (!shouldRespond(normalized)) {
                return;
            }

            handleMessage(bot, sender, normalized);
        });
    }

    private static CoachBotEntity findOwnedBot(ServerPlayer player) {
        return player.level().getEntitiesOfClass(
                        CoachBotEntity.class,
                        player.getBoundingBox().inflate(32.0D),
                        bot -> player.getUUID().equals(bot.getOwnerId())
                ).stream()
                .min(Comparator.comparingDouble(player::distanceToSqr))
                .orElse(null);
    }

    private static boolean shouldRespond(String text) {
        return text.contains("coach")
                || text.contains("combat coach")
                || text.contains("speer")
                || text.contains("beibring")
                || text.contains("beibring")
                || text.contains("unterricht")
                || text.contains("trainier")
                || text.contains("kämpf")
                || text.contains("angriff")
                || text.contains("attack")
                || text.contains("hilfe")
                || text.equals("hi")
                || text.equals("hallo")
                || text.equals("hey");
    }

    private static void handleMessage(CoachBotEntity bot, ServerPlayer player, String text) {
        if (containsAny(text, "stopp", "stop", "hör auf", "hoer auf")) {
            bot.stopCombatAndResumeFollowing();
            bot.setLesson("", 0);
            reply(player, "Alles klar. Ich höre auf und folge dir wieder.");
            return;
        }

        if (containsAny(text, "beibring", "beibringen", "unterricht", "lehr", "teach")
                && text.contains("speer")) {
            startSpearLesson(bot, player);
            return;
        }

        if (containsAny(text, "kämpf", "kampf", "angriff", "attack", "greif mich", "spar")) {
            bot.setFollowingOwner(false);
            bot.setTarget(player);
            bot.setAggressive(true);
            reply(player, "Sparring gestartet! Ich komme auf dich zu und greife im Nahkampf an. Schreib 'Coach stopp', um aufzuhören.");
            return;
        }

        if (containsAny(text, "weiter", "next", "fortfahren") && "spear_dash".equals(bot.getActiveLesson())) {
            advanceSpearLesson(bot, player);
            return;
        }

        if (containsAny(text, "hallo", "hi", "hey", "guten tag", "moin")) {
            reply(player, "Hallo! Ich kann dir schon auf einfache Textanweisungen antworten. Sag zum Beispiel: 'Coach, bring mir Speer-Dash bei' oder 'Coach, kämpf gegen mich'.");
            return;
        }

        if (containsAny(text, "hilfe", "was kannst du", "was kannst du schon")) {
            reply(player, "Im Moment kann ich im Textchat auf einfache Befehle reagieren, dein kopiertes Equipment tragen, dir einen ersten Speer-Textkurs geben und im Sparring zurückkämpfen. Ein echtes Sprachmodell, Sprachausgabe und Tastenanalyse sind noch nicht eingebaut.");
            return;
        }

        if (text.contains("speer")) {
            reply(player, "Du möchtest etwas über Speere wissen? Bitte sag genauer: 'Coach, bring mir Speer-Dash bei'. Mein erster Unterricht ist aktuell textbasiert.");
            return;
        }

        reply(player, "Ich habe deine Chatnachricht erhalten. Mein Textdialog ist noch regelbasiert und kein vollständiges KI-Sprachmodell. Frag mich nach Hilfe oder nach dem Speer-Dash-Kurs.");
    }

    public static void startSpearLesson(CoachBotEntity bot, ServerPlayer player) {
        bot.setLesson("spear_dash", 1);
        bot.setTarget(null);
        bot.setAggressive(false);
        bot.setFollowingOwner(false);
        reply(player, "Speer-Dash-Unterricht – Schritt 1/3: Stelle den Speer in einen gut erreichbaren Hotbar-Slot und halte ihn bereit. Nutze /coachbot mirror, wenn ich dein neues Setup kopieren soll. Schreib 'Coach weiter', wenn du bereit bist. Hinweis: Eine animierte Dash-Vorführung und die Messung deiner Tasteneingaben sind noch nicht integriert.");
    }

    private static void advanceSpearLesson(CoachBotEntity bot, ServerPlayer player) {
        int step = bot.getLessonStep();
        if (step <= 1) {
            bot.setLesson("spear_dash", 2);
            reply(player, "Schritt 2/3: Übe zuerst den schnellen Wechsel auf den Speer und den Angriff. Achte auf deine Blickrichtung, den Abstand zum Ziel und den Moment des Angriffs. Wiederhole es einige Male und beobachte, wann der Angriff wirklich ausgelöst wird. Schreib danach 'Coach weiter'.");
        } else if (step == 2) {
            bot.setLesson("spear_dash", 3);
            reply(player, "Schritt 3/3: Jetzt vergleiche deine Versuche: War der Wechsel schnell genug? Warst du in Reichweite? Hast du den Angriff zu früh oder zu spät ausgelöst? Ich kann deine Tasten noch nicht live sehen; beschreibe mir, was passiert ist, dann helfe ich dir beim Eingrenzen.");
        } else {
            bot.setLesson("", 0);
            bot.setFollowingOwner(true);
            reply(player, "Der erste Textkurs ist abgeschlossen. Eine echte Bewegungsdemonstration und automatische Bewertung kommt mit dem Skill- und Player-Analyzer-Modul.");
        }
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }

    private static void reply(ServerPlayer player, String message) {
        player.sendSystemMessage(Component.literal("§b[Combat Coach] §f" + message));
    }
}
