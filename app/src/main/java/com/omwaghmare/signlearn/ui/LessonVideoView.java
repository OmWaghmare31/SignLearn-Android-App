package com.omwaghmare.signlearn.ui;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.media.PlaybackParams;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.omwaghmare.signlearn.R;
import com.omwaghmare.signlearn.data.VideoClip;

/**
 * Muted, looping player for one sign. Plays a segment of a bundled asset straight from the APK
 * (no cache copy), can crop to the signer to hide burned-in captions, and offers 0.5× speed.
 * A TextureView is used instead of VideoView so the rounded media stage clips the picture.
 */
public class LessonVideoView extends FrameLayout implements TextureView.SurfaceTextureListener {
    private static final int TICK_MS = 40;

    private final TextureView texture;
    private final View spinner, controls, scrim, bigPlay, errorText;
    private final ImageButton playPause;
    private final TextView speed;
    private final LinearProgressIndicator progress;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private VideoClip clip;
    private boolean cropToSignArea;
    private MediaPlayer player;
    private Surface surface;
    private AssetFileDescriptor afd;
    private boolean prepared, playing = true, slow = false, released = false;
    private int videoW, videoH;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (player == null || !prepared) return;
            try {
                int pos = player.getCurrentPosition();
                int start = clip.startMs, end = clip.isSegment() ? clip.endMs : player.getDuration();
                if (clip.isSegment() && pos >= end) { player.seekTo(start, MediaPlayer.SEEK_CLOSEST); pos = start; }
                int span = Math.max(1, end - start);
                progress.setProgress(Math.max(0, Math.min(1000, (pos - start) * 1000 / span)));
            } catch (IllegalStateException ignored) { }
            handler.postDelayed(this, TICK_MS);
        }
    };

    public LessonVideoView(Context context) { this(context, null); }

    public LessonVideoView(Context context, AttributeSet attrs) {
        super(context, attrs);
        LayoutInflater.from(context).inflate(R.layout.view_lesson_video, this, true);
        texture = findViewById(R.id.video_texture);
        spinner = findViewById(R.id.video_spinner);
        controls = findViewById(R.id.video_controls);
        scrim = findViewById(R.id.video_scrim);
        bigPlay = findViewById(R.id.video_big_play);
        errorText = findViewById(R.id.video_error);
        playPause = findViewById(R.id.video_play_pause);
        speed = findViewById(R.id.video_speed);
        progress = findViewById(R.id.video_progress);
        progress.setMax(1000);
        texture.setSurfaceTextureListener(this);
        texture.setOpaque(false);
        playPause.setOnClickListener(v -> togglePlay());
        findViewById(R.id.video_replay).setOnClickListener(v -> replay());
        speed.setOnClickListener(v -> setSlow(!slow));
        setOnClickListener(v -> togglePlay());
        setClickable(true);
    }

    /** @param cropToSignArea true in quizzes: show only the signer band, hiding the caption. */
    public void setClip(VideoClip clip, boolean cropToSignArea) {
        this.clip = clip;
        this.cropToSignArea = cropToSignArea;
        if (texture.isAvailable()) openPlayer(texture.getSurfaceTexture());
    }

    public void pause() { if (playing) togglePlay(); }

    private void togglePlay() {
        playing = !playing;
        updatePlayUi();
        if (player == null || !prepared) return;
        try {
            if (playing) { player.start(); applySpeed(); } else player.pause();
        } catch (IllegalStateException ignored) { }
    }

    private void replay() {
        if (player == null || !prepared) return;
        try {
            player.seekTo(clip.startMs, MediaPlayer.SEEK_CLOSEST);
            if (!playing) togglePlay();
        } catch (IllegalStateException ignored) { }
    }

    private void setSlow(boolean value) {
        slow = value;
        speed.setText(slow ? "1×" : "0.5×");
        speed.setContentDescription(getContext().getString(slow ? R.string.video_play : R.string.video_slow));
        speed.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getContext().getColor(slow ? R.color.brand_bright : R.color.white_25)));
        if (playing) applySpeed();
    }

    private void applySpeed() {
        if (player == null || !prepared || !playing) return;
        try {
            PlaybackParams params = player.getPlaybackParams();
            player.setPlaybackParams(params.setSpeed(slow ? 0.5f : 1f));
        } catch (RuntimeException ignored) { }
    }

    private void updatePlayUi() {
        playPause.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        playPause.setContentDescription(getContext().getString(playing ? R.string.video_pause : R.string.video_play));
        bigPlay.setVisibility(playing || !prepared ? GONE : VISIBLE);
    }

    private void openPlayer(SurfaceTexture st) {
        if (clip == null || player != null || released) return;
        try {
            afd = getContext().getAssets().openFd(clip.assetPath);
            surface = new Surface(st);
            player = new MediaPlayer();
            player.setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
            player.setSurface(surface);
            player.setVolume(0f, 0f);
            player.setLooping(!clip.isSegment());
            player.setOnVideoSizeChangedListener((mp, w, h) -> { videoW = w; videoH = h; applyTransform(); });
            player.setOnPreparedListener(mp -> {
                prepared = true;
                videoW = mp.getVideoWidth(); videoH = mp.getVideoHeight();
                applyTransform();
                spinner.setVisibility(GONE);
                mp.seekTo(clip.startMs, MediaPlayer.SEEK_CLOSEST);
                if (playing) { mp.start(); applySpeed(); }
                updatePlayUi();
                handler.removeCallbacks(ticker);
                handler.post(ticker);
            });
            player.setOnErrorListener((mp, what, extra) -> { showError(); return true; });
            player.prepareAsync();
        } catch (Exception e) {
            showError();
        }
    }

    private void showError() {
        spinner.setVisibility(GONE);
        controls.setVisibility(GONE);
        scrim.setVisibility(GONE);
        bigPlay.setVisibility(GONE);
        errorText.setVisibility(VISIBLE);
        releasePlayer();
    }

    /** Fit the (optionally cropped) video inside this view without stretching. */
    private void applyTransform() {
        int vw = getWidth(), vh = getHeight();
        if (vw == 0 || vh == 0 || videoW == 0 || videoH == 0 || clip == null) return;
        float l = cropToSignArea ? clip.safeCropLeft : 0f, r = cropToSignArea ? clip.safeCropRight : 1f;
        float cropW = (r - l) * videoW;
        float scale = Math.min(vw / cropW, vh / (float) videoH);
        int tw = Math.round(cropW * scale), th = Math.round(videoH * scale);
        LayoutParams lp = (LayoutParams) texture.getLayoutParams();
        if (lp.width != tw || lp.height != th) {
            lp.width = tw; lp.height = th; lp.gravity = android.view.Gravity.CENTER;
            texture.setLayoutParams(lp);
        }
        // The texture stretches the full frame over tw×th; widen it to full width and shift so only [l, r] shows.
        Matrix m = new Matrix();
        float widen = 1f / (r - l);
        m.setScale(widen, 1f);
        m.postTranslate(-l * tw * widen, 0f);
        texture.setTransform(m);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        post(this::applyTransform);
    }

    @Override public void onSurfaceTextureAvailable(SurfaceTexture st, int width, int height) { openPlayer(st); }
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture st, int width, int height) { }
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture st) { releasePlayer(); return true; }
    @Override public void onSurfaceTextureUpdated(SurfaceTexture st) { }

    @Override protected void onDetachedFromWindow() {
        released = true;
        releasePlayer();
        super.onDetachedFromWindow();
    }

    private void releasePlayer() {
        handler.removeCallbacks(ticker);
        prepared = false;
        if (player != null) { try { player.release(); } catch (RuntimeException ignored) { } player = null; }
        if (surface != null) { surface.release(); surface = null; }
        if (afd != null) { try { afd.close(); } catch (Exception ignored) { } afd = null; }
    }
}
