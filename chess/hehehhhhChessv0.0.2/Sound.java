import javax.sound.sampled.*;

/**
 * Kurze, synthetisch erzeugte Klaenge (keine Audiodateien noetig): Zug, Schlagen, Schach, Partieende.
 * Ohne Soundkarte wird einfach nichts abgespielt.
 */
final class Sound {
    enum Effect { MOVE, CAPTURE, CHECK, CASTLE, END, ILLEGAL }

    private static final float RATE = 44100f;
    private static final java.util.Map<Effect, Clip> clips = new java.util.EnumMap<Effect, Clip>(Effect.class);
    private static boolean broken;
    private static final java.util.concurrent.ExecutorService player =
            java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "sound"); t.setDaemon(true); return t; });

    private Sound() {}

    static void play(final Effect effect) {
        if (broken) return;
        player.execute(() -> {
            try {
                Clip clip;
                synchronized (clips) {
                    clip = clips.get(effect);
                    if (clip == null) {
                        byte[] pcm = render(effect);
                        AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);
                        clip = AudioSystem.getClip();
                        clip.open(format, pcm, 0, pcm.length);
                        clips.put(effect, clip);
                    }
                }
                clip.stop();
                clip.setFramePosition(0);
                clip.start();
            } catch (Throwable ex) {
                broken = true;   // kein Audiogeraet: still weiterspielen
            }
        });
    }

    /** Holzartiges "Klock": kurzes, gefiltertes Rauschen plus gedaempfter Ton. */
    private static double[] knock(double freq, double lengthSec, double gain, long seed) {
        int n = (int) (RATE * lengthSec);
        double[] out = new double[n];
        java.util.Random r = new java.util.Random(seed);
        double lp = 0;
        for (int i = 0; i < n; i++) {
            double t = i / RATE;
            double env = Math.exp(-t * 55);
            lp += (r.nextDouble() * 2 - 1 - lp) * 0.25;               // Tiefpass-Rauschen
            double tone = Math.sin(2 * Math.PI * freq * t) * Math.exp(-t * 38);
            double tone2 = Math.sin(2 * Math.PI * freq * 2.7 * t) * Math.exp(-t * 90) * 0.35;
            out[i] = gain * (lp * 0.9 * env + (tone + tone2) * 0.55);
        }
        return out;
    }

    private static double[] ping(double[] freqs, double lengthSec, double gain) {
        int n = (int) (RATE * lengthSec);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = i / RATE, v = 0;
            for (int k = 0; k < freqs.length; k++) {
                double start = k * 0.07;
                if (t < start) continue;
                double tt = t - start;
                v += Math.sin(2 * Math.PI * freqs[k] * tt) * Math.exp(-tt * 7) * Math.min(1, tt * 400);
            }
            out[i] = gain * v / freqs.length;
        }
        return out;
    }

    private static double[] mix(double[] a, double[] b, int offset) {
        double[] out = new double[Math.max(a.length, b.length + offset)];
        for (int i = 0; i < a.length; i++) out[i] += a[i];
        for (int i = 0; i < b.length; i++) out[i + offset] += b[i];
        return out;
    }

    private static byte[] render(Effect e) {
        double[] s;
        switch (e) {
            case CAPTURE: s = mix(knock(430, 0.14, 0.9, 7), knock(300, 0.12, 0.8, 9), (int) (RATE * 0.035)); break;
            case CHECK: s = mix(knock(520, 0.10, 0.7, 3), ping(new double[]{880, 1320}, 0.35, 0.45), (int) (RATE * 0.02)); break;
            case CASTLE: s = mix(knock(560, 0.10, 0.75, 4), knock(520, 0.10, 0.75, 5), (int) (RATE * 0.09)); break;
            case END: s = ping(new double[]{523.25, 659.25, 783.99}, 0.9, 0.55); break;
            case ILLEGAL: s = ping(new double[]{196}, 0.18, 0.4); break;
            default: s = knock(560, 0.12, 0.85, 1);
        }
        byte[] pcm = new byte[s.length * 2];
        for (int i = 0; i < s.length; i++) {
            int v = (int) Math.max(-32767, Math.min(32767, s[i] * 26000));
            pcm[2 * i] = (byte) v; pcm[2 * i + 1] = (byte) (v >> 8);
        }
        return pcm;
    }
}
