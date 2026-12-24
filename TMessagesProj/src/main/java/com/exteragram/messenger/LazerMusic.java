package com.exteragram.messenger;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.AudioAttributes;
import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.Choreographer;
import android.view.View;
import android.view.ViewGroup;

import org.telegram.messenger.FileLog;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;

/** Музыка в своём профиле: локальное воспроизведение и пульсация аватарки. */
public final class LazerMusic implements Choreographer.FrameCallback {

    private static final int FRAME_MS = 50;
    private static final int MAX_FRAMES = 36000; // 30 минут
    private static final int[] COLORS = {0xFF2AABEE, 0xFF34C759, 0xFFB659FF, 0xFFFF2D55};

    private static LazerMusic active;

    private final View avatar;
    private final float[] bass = new float[MAX_FRAMES];
    private final float[] rms = new float[MAX_FRAMES];
    private volatile int frames;
    private volatile boolean cancelled;
    private volatile float bassPeak = 0.01f;
    private volatile float rmsPeak = 0.01f;
    private MediaPlayer player;
    private boolean prepared;
    private float level;
    private float bassLevel;

    private LazerMusic(View avatar) {
        this.avatar = avatar;
    }

    public static void start(Context context, View avatar) {
        release();
        if (context == null || avatar == null || !LazerExtraConfig.getLazerProfileMusicEnabled()) return;
        final String value = LazerExtraConfig.getLazerProfileMusicUri();
        if (value.isEmpty()) return;
        final LazerMusic music = new LazerMusic(avatar);
        final Context app = context.getApplicationContext();
        final Uri uri = Uri.parse(value);
        try {
            music.player = new MediaPlayer();
            music.player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
            music.player.setDataSource(app, uri);
            music.player.setLooping(true);
            music.player.setOnPreparedListener(p -> {
                if (music.cancelled) return;
                music.prepared = true;
                p.start();
            });
            music.player.prepareAsync();
        } catch (Exception e) {
            FileLog.e(e);
            music.destroy();
            return;
        }
        active = music;
        if (avatar.getParent() instanceof ViewGroup) ((ViewGroup) avatar.getParent()).setClipChildren(false);
        final Thread thread = new Thread(() -> music.analyze(app, uri), "lazer-music");
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
        Choreographer.getInstance().postFrameCallback(music);
    }

    /** Останавливает только музыку, запущенную для этой аватарки. */
    public static void stop(View avatar) {
        if (active != null && active.avatar == avatar) release();
    }

    private static void release() {
        if (active != null) {
            active.destroy();
            active = null;
        }
    }

    private void destroy() {
        cancelled = true;
        Choreographer.getInstance().removeFrameCallback(this);
        if (player != null) {
            try { player.release(); } catch (Exception e) { FileLog.e(e); }
            player = null;
        }
        avatar.setScaleX(1f);
        avatar.setScaleY(1f);
        avatar.setRotation(0f);
        avatar.invalidate();
    }

    @Override
    public void doFrame(long time) {
        if (cancelled || player == null) return;
        final int mode = LazerExtraConfig.getLazerProfileMusicMode();
        float target = 0;
        bassLevel = 0;
        if (prepared && frames > 0 && mode != 0) {
            final int i = Math.min(frames - 1, player.getCurrentPosition() / FRAME_MS);
            final float b = Math.min(1f, bass[i] / bassPeak * LazerExtraConfig.getLazerProfileMusicBassSens() / 50f);
            float average = 0;
            final int from = Math.max(0, i - 20);
            for (int k = from; k <= i; k++) average += rms[k];
            average /= (i - from + 1);
            final float r = Math.min(1f, Math.max(0, rms[i] - average * 0.8f) / rmsPeak * 3f * LazerExtraConfig.getLazerProfileMusicRhythmSens() / 50f);
            target = mode == 1 ? b : mode == 2 ? r : (b > 0.55f ? b : r);
            if (mode == 1 || (mode == 3 && b > 0.55f)) bassLevel = b;
        }
        level += (target - level) * (target > level ? 0.5f : 0.15f);
        final float max = Math.max(100, Math.min(130, LazerExtraConfig.getLazerProfileMusicScale())) / 100f;
        final float scale = 1f + (max - 1f) * level;
        avatar.setScaleX(scale);
        avatar.setScaleY(scale);
        avatar.setRotation(LazerExtraConfig.getLazerProfileMusicSway() ? (float) Math.sin(time / 250_000_000.0) * 5f * level : 0f);
        avatar.invalidate();
        Choreographer.getInstance().postFrameCallback(this);
    }

    private static final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    /** Кольцо свечения при басе, рисуется из dispatchDraw аватарки. */
    public static void drawGlow(Canvas canvas, View view) {
        final LazerMusic m = active;
        if (m == null || m.avatar != view || !LazerExtraConfig.getLazerProfileMusicGlow() || m.bassLevel < 0.2f) return;
        final int color = COLORS[Math.max(0, Math.min(3, LazerExtraConfig.getLazerProfileMusicColor()))];
        paint.setStyle(Paint.Style.STROKE);
        for (int i = 1; i <= 3; i++) {
            paint.setColor(color);
            paint.setAlpha((int) (m.bassLevel * (110 - i * 25)));
            paint.setStrokeWidth(dp(3) * i);
            canvas.drawCircle(view.getWidth() / 2f, view.getHeight() / 2f, view.getWidth() / 2f - dp(3) * i / 2f, paint);
        }
    }

    /** Декодирует трек в PCM и считает огибающую низких частот (20–250 Гц) и общий RMS. */
    private void analyze(Context context, Uri uri) {
        final MediaExtractor extractor = new MediaExtractor();
        MediaCodec codec = null;
        try {
            extractor.setDataSource(context, uri, null);
            MediaFormat format = null;
            for (int i = 0; i < extractor.getTrackCount(); i++) {
                final MediaFormat f = extractor.getTrackFormat(i);
                final String mime = f.getString(MediaFormat.KEY_MIME);
                if (mime != null && mime.startsWith("audio/")) {
                    format = f;
                    extractor.selectTrack(i);
                    break;
                }
            }
            if (format == null) return;
            int rate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE);
            int channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
            codec = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME));
            codec.configure(format, null, null, 0);
            codec.start();
            final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
            boolean inputDone = false;
            double low = 0, sub = 0, bassSum = 0, sum = 0;
            int count = 0;
            while (!cancelled && frames < MAX_FRAMES) {
                if (!inputDone) {
                    final int in = codec.dequeueInputBuffer(10000);
                    if (in >= 0) {
                        final ByteBuffer buffer = codec.getInputBuffer(in);
                        final int size = extractor.readSampleData(buffer, 0);
                        if (size < 0) {
                            codec.queueInputBuffer(in, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                            inputDone = true;
                        } else {
                            codec.queueInputBuffer(in, 0, size, extractor.getSampleTime(), 0);
                            extractor.advance();
                        }
                    }
                }
                final int out = codec.dequeueOutputBuffer(info, 10000);
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    rate = codec.getOutputFormat().getInteger(MediaFormat.KEY_SAMPLE_RATE);
                    channels = codec.getOutputFormat().getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                } else if (out >= 0) {
                    final ByteBuffer buffer = codec.getOutputBuffer(out);
                    buffer.position(info.offset);
                    buffer.limit(info.offset + info.size);
                    final ShortBuffer pcm = buffer.order(ByteOrder.nativeOrder()).asShortBuffer();
                    final double a250 = 1 - Math.exp(-2 * Math.PI * 250 / rate);
                    final double a20 = 1 - Math.exp(-2 * Math.PI * 20 / rate);
                    final int perFrame = Math.max(1, rate * FRAME_MS / 1000);
                    while (pcm.remaining() >= channels && frames < MAX_FRAMES) {
                        double sample = 0;
                        for (int c = 0; c < channels; c++) sample += pcm.get();
                        sample /= channels * 32768.0;
                        low += a250 * (sample - low);
                        sub += a20 * (sample - sub);
                        final double band = low - sub;
                        bassSum += band * band;
                        sum += sample * sample;
                        if (++count >= perFrame) {
                            final float b = (float) Math.sqrt(bassSum / count);
                            final float r = (float) Math.sqrt(sum / count);
                            bass[frames] = b;
                            rms[frames] = r;
                            if (b > bassPeak) bassPeak = b;
                            if (r > rmsPeak) rmsPeak = r;
                            frames++;
                            bassSum = 0;
                            sum = 0;
                            count = 0;
                        }
                    }
                    codec.releaseOutputBuffer(out, false);
                    if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break;
                }
            }
        } catch (Exception e) {
            FileLog.e(e); // без анализа музыка играет, аватарка не пульсирует
        } finally {
            if (codec != null) {
                try { codec.release(); } catch (Exception e) { FileLog.e(e); }
            }
            extractor.release();
        }
    }
}
