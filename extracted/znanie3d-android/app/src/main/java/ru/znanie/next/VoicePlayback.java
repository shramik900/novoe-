package ru.znanie.next;

import android.content.Context;
import android.media.MediaPlayer;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Plays branded speech returned by the Cloudflare voice service.
 * Speech synthesis happens in the cloud; Android is only an audio player.
 */
public final class VoicePlayback {
    private static MediaPlayer player;
    private static File currentFile;

    private VoicePlayback() {}

    public interface Callback { void done(String error); }

    public static void speak(Context context, String text, String voice, String language, Callback callback) {
        stop();
        CloudSyncClient.synthesizeSpeech(context.getApplicationContext(), text, voice, language, (audio, error) -> {
            if (error != null) {
                if (callback != null) callback.done(error);
                return;
            }
            File file = new File(context.getCacheDir(), "znayka-voice-" + System.currentTimeMillis() + ".mp3");
            try (FileOutputStream output = new FileOutputStream(file)) {
                output.write(audio);
                output.flush();
                MediaPlayer next = new MediaPlayer();
                next.setDataSource(file.getAbsolutePath());
                next.setOnPreparedListener(mp -> mp.start());
                next.setOnCompletionListener(mp -> {
                    mp.release();
                    if (file.exists()) file.delete();
                    if (player == mp) player = null;
                    if (currentFile == file) currentFile = null;
                });
                next.setOnErrorListener((mp, what, extra) -> {
                    mp.release();
                    if (file.exists()) file.delete();
                    if (player == mp) player = null;
                    if (currentFile == file) currentFile = null;
                    if (callback != null) callback.done("Не удалось воспроизвести аудио. Попробуй ещё раз.");
                    return true;
                });
                player = next;
                currentFile = file;
                next.prepareAsync();
                if (callback != null) callback.done(null);
            } catch (Exception e) {
                if (file.exists()) file.delete();
                if (callback != null) callback.done("Ошибка воспроизведения голоса: " + e.getMessage());
            }
        });
    }

    public static void stop() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
        if (currentFile != null) {
            try { currentFile.delete(); } catch (Exception ignored) {}
            currentFile = null;
        }
    }
}
