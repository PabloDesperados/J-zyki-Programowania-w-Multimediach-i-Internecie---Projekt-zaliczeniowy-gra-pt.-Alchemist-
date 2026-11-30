
package alchemist;

import java.io.ByteArrayInputStream;
import java.net.URL;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
/**
 *
 * @author pawel
 */
public class SoundManager {
    
    private static Clip bgMusicClip;
    private static boolean muted = false;

    public static void startBackgroundMusic() {
        if (muted) return;
        try {
            if (bgMusicClip != null && bgMusicClip.isRunning()) return;

            URL url = SoundManager.class.getResource("/alchemist/resources/bg_music.wav");
            AudioInputStream ais;
            if (url != null) {
                ais = AudioSystem.getAudioInputStream(url);
            } else {
                // Delikatna, nastrojowa pętla syntezowana w pamięci, jeśli brak pliku bg_music.wav
                ais = createAmbientLoopStream();
            }
            bgMusicClip = AudioSystem.getClip();
            bgMusicClip.open(ais);
            bgMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            System.err.println("Błąd muzyki w tle: " + e.getMessage());
        }
    }

    public static void stopBackgroundMusic() {
        if (bgMusicClip != null) {
            bgMusicClip.stop();
            bgMusicClip.close();
            bgMusicClip = null;
        }
    }

    public static void toggleMute() {
        muted = !muted;
        if (muted) {
            stopBackgroundMusic();
        } else {
            startBackgroundMusic();
        }
    }

    public static boolean isMuted() {
        return muted;
    }

    // Odtwarzanie dźwięków zdarzeń (strzał, złapanie składnika, trafienie, nowy poziom)
    public static void playEvent(String eventName) {
        if (muted) return;
        new Thread(() -> {
            try {
                URL url = SoundManager.class.getResource("/alchemist/resources/" + eventName + ".wav");
                AudioInputStream ais;
                if (url != null) {
                    ais = AudioSystem.getAudioInputStream(url);
                } else {
                    ais = createSynthEffect(eventName);
                }
                Clip clip = AudioSystem.getClip();
                clip.open(ais);
                clip.start();
            } catch (Exception ignored) {
            }
        }).start();
    }

    // Generator prostych efektów dźwiękowych PCM 16-bit (gdy nie dodano własnych plików .wav)
    private static AudioInputStream createSynthEffect(String type) {
        float sampleRate = 22050f;
        int durationMs = switch (type) {
            case "levelup" -> 380;
            case "hit" -> 220;
            default -> 130;
        };
        int numSamples = (int) (sampleRate * durationMs / 1000);
        byte[] data = new byte[numSamples * 2];

        for (int i = 0; i < numSamples; i++) {
            double t = i / sampleRate;
            double progress = (double) i / numSamples;
            double freq = switch (type) {
                case "shoot" -> 880.0 - (520.0 * progress);     // Opadający gwizd magicznej iskry
                case "catch" -> 440.0 + (440.0 * progress);     // Wznoszący plusk składnika
                case "hit" -> 160.0 - (70.0 * progress);        // Niski dźwięk uderzenia
                case "levelup" -> (progress < 0.5) ? 523.25 : 659.25; // Dwutonowe fanfary (C5 -> E5)
                default -> 440.0;
            };
            double envelope = Math.sin(Math.PI * progress); // Płynne narastanie i wygaszanie
            short sample = (short) (Math.sin(2.0 * Math.PI * freq * t) * 7500 * envelope);
            data[i * 2] = (byte) (sample & 0xff);
            data[i * 2 + 1] = (byte) ((sample >> 8) & 0xff);
        }

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        return new AudioInputStream(new ByteArrayInputStream(data), format, numSamples);
    }

    // Spokojny podkład dźwiękowy w pętli (jeśli brak własnego pliku bg_music.wav)
    private static AudioInputStream createAmbientLoopStream() {
        float sampleRate = 22050f;
        int numSamples = (int) (sampleRate * 4); // 4-sekundowa pętla
        byte[] data = new byte[numSamples * 2];
        double[] notes = {220.0, 261.63, 329.63, 293.66}; // A3, C4, E4, D4

        for (int i = 0; i < numSamples; i++) {
            double t = i / sampleRate;
            int noteIdx = (int) (t) % notes.length;
            double localT = t - Math.floor(t);
            double env = Math.sin(Math.PI * localT);
            short sample = (short) (Math.sin(2.0 * Math.PI * notes[noteIdx] * t) * 2200 * env);
            data[i * 2] = (byte) (sample & 0xff);
            data[i * 2 + 1] = (byte) ((sample >> 8) & 0xff);
        }

        AudioFormat format = new AudioFormat(sampleRate, 16, 1, true, false);
        return new AudioInputStream(new ByteArrayInputStream(data), format, numSamples);
    }
}
