package com.omwaghmare.signlearn.data;

import java.util.*;

public final class QuizEngine {
    /** Tells the engine whether real sign media can be shown for a lesson. */
    public interface MediaCheck { boolean hasMedia(Lesson lesson); }

    public static final class Question {
        public final Lesson lesson;
        public final List<String> options;
        /** True: show the sign (illustration, photo, animation or video). False: show {@link #clue} instead. */
        public final boolean showsMedia;
        public final String prompt;
        /** Meaning-based clue; null when media is shown. Never contains the answer. */
        public final String clue;
        Question(Lesson l, List<String> o, boolean showsMedia, String prompt, String clue) {
            lesson = l; options = Collections.unmodifiableList(o); this.showsMedia = showsMedia; this.prompt = prompt; this.clue = clue;
        }
        public String answer() { return lesson.label; }
    }

    /** All questions belong to one level; the old cross-level quiz is intentionally retired. */
    public static List<Question> create(String level) { return create(level, Lesson::hasBuiltInVisual); }

    public static List<Question> create(String level, MediaCheck media) {
        List<Lesson> pool = new ArrayList<>(LessonCatalog.byLevel(level));
        Random random = new Random();
        Collections.shuffle(pool, random);
        List<Question> out = new ArrayList<>();
        int count = level.equals(LessonCatalog.NUMBERS) ? pool.size() : Math.min(8, pool.size());
        for (int i = 0; i < count; i++) {
            Lesson lesson = pool.get(i);
            List<String> options = new ArrayList<>();
            options.add(lesson.label);
            List<Lesson> distractors = new ArrayList<>(LessonCatalog.byLevel(level));
            Collections.shuffle(distractors, random);
            for (Lesson candidate : distractors)
                if (!candidate.label.equalsIgnoreCase(lesson.label) && !options.contains(candidate.label) && options.size() < 4) options.add(candidate.label);
            if (options.size() != 4) continue;
            Collections.shuffle(options, random);
            boolean showsMedia = media.hasMedia(lesson);
            out.add(new Question(lesson, options, showsMedia,
                    showsMedia ? mediaPrompt(level) : cluePrompt(level), showsMedia ? null : lesson.meaning));
        }
        return out;
    }

    public static String mediaPrompt(String level) {
        if (level.equals(LessonCatalog.NUMBERS)) return "Which number is this hand showing?";
        if (level.equals(LessonCatalog.ALPHABETS)) return "Which letter is this?";
        return "What does this sign mean?";
    }

    public static String cluePrompt(String level) {
        if (level.equals(LessonCatalog.NUMBERS)) return "Which number matches this clue?";
        if (level.equals(LessonCatalog.ALPHABETS)) return "Which letter matches this clue?";
        return "Which sign would you use here?";
    }

    /** Compatibility helper for callers that want to preview the combined local question bank. */
    public static List<Question> create() { List<Question> all = new ArrayList<>(); for (String level : LessonCatalog.LEVELS) all.addAll(create(level)); return all; }
    public static boolean isCorrect(String given, String answer) { return given != null && answer != null && given.trim().equalsIgnoreCase(answer.trim()); }
    public static int score(List<Boolean> results) { int n = 0; for (boolean b : results) if (b) n++; return n; }
    private QuizEngine() {}
}
