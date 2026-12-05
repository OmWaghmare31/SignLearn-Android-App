package com.omwaghmare.signlearn.data;

import java.util.Collections;
import java.util.List;

public class Lesson {
    public final String level, label, category, illustrationKey, signAssetPath, videoAssetPath;
    /** One or two friendly lines shown under the visual. */
    public final String tip;
    /** What the sign means or when to use it. Never contains the label, so it can serve as a quiz clue. */
    public final String meaning;
    /** Short hand-position steps shown under the photo (Numbers). Empty when the tip alone is enough. */
    public final List<String> steps;

    public Lesson(String level, String label, String category, String tip, String meaning,
                  String illustrationKey, String signAssetPath, String videoAssetPath) {
        this(level, label, category, tip, meaning, illustrationKey, signAssetPath, videoAssetPath, Collections.<String>emptyList());
    }

    public Lesson(String level, String label, String category, String tip, String meaning,
                  String illustrationKey, String signAssetPath, String videoAssetPath, List<String> steps) {
        this.steps = Collections.unmodifiableList(steps);
        this.level = level; this.label = label; this.category = category; this.tip = tip;
        this.meaning = meaning; this.illustrationKey = illustrationKey;
        this.signAssetPath = signAssetPath; this.videoAssetPath = videoAssetPath;
    }

    /** Numbers and letters are held hand shapes: taught with illustrations/photos, never video. */
    public boolean isStaticSign() { return level.equals(LessonCatalog.NUMBERS) || level.equals(LessonCatalog.ALPHABETS); }

    /** Signs with movement get a looping character animation (or a real video when one is added). */
    public boolean hasMotionDemo() { return !isStaticSign(); }

    /** True when the app can always show this sign without any asset: drawn number hands and motion animations. */
    public boolean hasBuiltInVisual() { return level.equals(LessonCatalog.NUMBERS) || hasMotionDemo(); }

    public String key() { return level + ":" + label; }
}
