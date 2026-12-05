package com.omwaghmare.signlearn.data;

/**
 * A segment of a bundled demonstration video (under app/src/main/assets) that shows one sign.
 *
 * <p>The bundled clips burn the answer ("3", "A") into the frame beside the signer, so
 * {@link #safeCropLeft}/{@link #safeCropRight} give the horizontal band (as a fraction of the
 * frame width) that contains the signer but not the caption. Quiz screens show only that band.
 */
public final class VideoClip {
    public final String assetPath;
    /** Name of the original source video the clip was cut from, for the asset map. */
    public final String sourceName;
    public final int startMs, endMs;
    public final float safeCropLeft, safeCropRight;

    public VideoClip(String assetPath, String sourceName, int startMs, int endMs, float safeCropLeft, float safeCropRight) {
        this.assetPath = assetPath;
        this.sourceName = sourceName;
        this.startMs = startMs;
        this.endMs = endMs;
        this.safeCropLeft = safeCropLeft;
        this.safeCropRight = safeCropRight;
    }

    /** A whole per-lesson clip with no caption to hide. */
    public static VideoClip whole(String assetPath) {
        return new VideoClip(assetPath, assetPath, 0, -1, 0f, 1f);
    }

    public boolean isSegment() { return endMs > startMs; }
}
