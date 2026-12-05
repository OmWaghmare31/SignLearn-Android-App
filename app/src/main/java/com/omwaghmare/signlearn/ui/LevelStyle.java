package com.omwaghmare.signlearn.ui;

import com.omwaghmare.signlearn.R;
import com.omwaghmare.signlearn.data.LessonCatalog;

/** Visual identity of each learning level: title, copy, accent colours and icon. */
public final class LevelStyle {
    public final String id, title, description;
    public final int number;
    public final int accentColorRes, containerColorRes;
    /** Short text glyph for the icon badge, or null when {@link #iconRes} is used. */
    public final String glyph;
    public final int iconRes;

    private LevelStyle(String id, int number, String title, String description, int accent, int container, String glyph, int iconRes) {
        this.id = id; this.number = number; this.title = title; this.description = description;
        this.accentColorRes = accent; this.containerColorRes = container; this.glyph = glyph; this.iconRes = iconRes;
    }

    private static final LevelStyle NUMBERS = new LevelStyle(LessonCatalog.NUMBERS, 1, "Numbers 1–10",
            "Count from one to ten with one-handed ISL number signs.", R.color.level_numbers, R.color.level_numbers_container, "123", 0);
    private static final LevelStyle ALPHABETS = new LevelStyle(LessonCatalog.ALPHABETS, 2, "Alphabet A–Z",
            "Fingerspell every letter — the key to spelling names.", R.color.level_letters, R.color.level_letters_container, "Aa", 0);
    private static final LevelStyle BASIC = new LevelStyle(LessonCatalog.BASIC_SIGNS, 3, "Basic signs",
            "Everyday words, feelings and ideas, from thank you to remember.", R.color.level_basic, R.color.level_basic_container, null, R.drawable.ic_hand);
    private static final LevelStyle PHRASES = new LevelStyle(LessonCatalog.WORDS_SENTENCES, 4, "Basic sentences",
            "Greetings, phrases and everyday sentences to sign in full.", R.color.level_phrases, R.color.level_phrases_container, null, R.drawable.ic_chat);

    public static LevelStyle of(String levelId) {
        if (LessonCatalog.NUMBERS.equals(levelId)) return NUMBERS;
        if (LessonCatalog.ALPHABETS.equals(levelId)) return ALPHABETS;
        if (LessonCatalog.BASIC_SIGNS.equals(levelId)) return BASIC;
        return PHRASES;
    }
}
