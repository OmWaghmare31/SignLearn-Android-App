package com.omwaghmare.signlearn.data;

import java.util.*;

/**
 * Single source of truth for lessons and their media slots. See assets/signs/isl/ASSET_MAP.md.
 *
 * <ul>
 *   <li>Numbers: photo at signAssetPath with 2–3 hand-position steps; the drawn hand ({@link #NUMBER_FINGERS})
 *       is only a fallback when a photo is missing.</li>
 *   <li>Alphabet: photo at signAssetPath (letter_a.png … letter_z.png); a drawn letter card if one is missing.</li>
 *   <li>Basic signs, Basic sentences: every lesson plays its own recorded clip at videoAssetPath, cropped
 *       from the original Basic Signs and Basic Sentences grid videos.</li>
 * </ul>
 */
public final class LessonCatalog {
    /**
     * Level ids. They are stored with saved progress and quiz history, so they never change; the names shown
     * on screen come from {@code LevelStyle} (Level 4 is shown as "Basic sentences").
     */
    public static final String NUMBERS = "Numbers", ALPHABETS = "Alphabets", BASIC_SIGNS = "Basic Signs", WORDS_SENTENCES = "Words & Sentences";
    /** Kept as aliases so saved progress from version 1 remains readable by existing screens. */
    public static final String WORDS = BASIC_SIGNS, EMOTIONS = WORDS_SENTENCES;
    public static final List<String> LEVELS = Collections.unmodifiableList(Arrays.asList(NUMBERS, ALPHABETS, BASIC_SIGNS, WORDS_SENTENCES));
    /** Basic Signs categories for the recorded clips; the level screen groups lessons under these headings. */
    static final String THINKING = "Thinking & learning", FEELINGS = "Feelings", IDEAS = "Everyday ideas";
    /** Basic sentences (Level 4) category for the recorded sentence clips. */
    static final String SENTENCES = "Everyday sentences";
    /**
     * Sentence clips show the sentence as a caption bubble on the right. The value is the fraction of the
     * frame width, from the left, that holds only the signer; quizzes show just that band so the caption
     * never gives the answer away.
     */
    private static final Map<String, Float> CAPTION_FREE_WIDTH = new HashMap<>();

    /**
     * Extended digits for the fallback drawn hand, in the order thumb, index, middle, ring, little finger,
     * read from the original ISL demonstration video.
     * 10 is the index finger with a small twist. Only drawn when a number photo is missing.
     */
    public static final boolean[][] NUMBER_FINGERS = {
            {false, true, false, false, false},  // 1
            {false, true, true, false, false},   // 2
            {false, true, true, true, false},    // 3
            {false, true, true, true, true},     // 4
            {true, true, true, true, true},      // 5
            {true, false, false, false, false},  // 6
            {true, true, false, false, false},   // 7
            {true, true, true, false, false},    // 8
            {true, true, true, true, false},     // 9
            {false, true, false, false, false}}; // 10 (with a twist)

    /**
     * Hand-position steps for numbers 1–10, describing exactly what the lesson photo
     * (signs/isl/numbers/number_XX.png) shows. The first step doubles as the short tip.
     */
    static final String[][] NUMBER_STEPS = {
            {"Raise your right hand at shoulder height, palm facing forward.",
                    "Point your index finger straight up.",
                    "Fold the other fingers down and rest your thumb over them."},
            {"Palm facing forward at shoulder height.",
                    "Raise your index and middle fingers in a V.",
                    "Your thumb holds the ring and little fingers down."},
            {"Palm facing forward at shoulder height.",
                    "Raise your index, middle and ring fingers together.",
                    "Your thumb holds the little finger down."},
            {"Palm facing forward at shoulder height.",
                    "Raise all four fingers, slightly apart.",
                    "Fold your thumb across the palm."},
            {"Palm facing forward at shoulder height.",
                    "Spread all five fingers wide, thumb out to the side."},
            {"Make a loose fist, palm facing forward.",
                    "Raise only your little finger.",
                    "Rest your thumb across the other folded fingers."},
            {"Turn your fist sideways, knuckles facing forward.",
                    "Lift your index finger and bend it into a hook.",
                    "Keep the other fingers curled, thumb resting against them."},
            {"Palm facing forward at shoulder height.",
                    "Raise your index, ring and little fingers.",
                    "Bend the middle finger down so its tip touches your thumb."},
            {"Palm facing forward at shoulder height.",
                    "Touch your index fingertip to your thumb to make a circle.",
                    "Keep the middle, ring and little fingers straight up."},
            {"Make a fist in front of your chest.",
                    "Point your thumb straight up.",
                    "Keep the four fingers curled, knuckles facing sideways."}};

    public static final List<Lesson> ALL;

    static {
        List<Lesson> items = new ArrayList<>();
        for (int n = 1; n <= 10; n++) {
            String label = String.valueOf(n), file = String.format(Locale.ROOT, "number_%02d", n);
            String meaning = n == 1 ? "The number that comes just before 2." : "The number that comes right after " + (n - 1) + ".";
            String[] steps = NUMBER_STEPS[n - 1];
            items.add(new Lesson(NUMBERS, label, "Number", steps[steps.length - 1], meaning, "number_" + label,
                    "signs/isl/numbers/" + file + ".png", "videos/isl/numbers/" + file + ".mp4", Arrays.asList(steps)));
        }
        for (char c = 'A'; c <= 'Z'; c++) {
            String label = String.valueOf(c), file = "letter_" + Character.toLowerCase(c);
            String tip = "Match your hands to the photo. Most ISL letters use two hands.";
            items.add(new Lesson(ALPHABETS, label, "Letter", tip, letterClue(c), "letter_" + label,
                    "signs/isl/letters/" + file + ".png", "videos/isl/letters/" + file + ".mp4"));
        }
        // Recorded ISL clips, each cropped from the Basic Signs grid videos (videos/basic/<slug>.mp4).
        String watch = "Watch the hand shape and where it moves, then copy it. Tap 0.5× to slow it down.";
        String feel = "Copy the hands and the face — in ISL your expression carries the feeling.";
        add(items, BASIC_SIGNS, "Remember", THINKING, "Keep something in your mind so it is not lost later.", watch, "remember");
        add(items, BASIC_SIGNS, "Forget", THINKING, "Lose something from your memory.", watch, "forget");
        add(items, BASIC_SIGNS, "Confusion", THINKING, "The feeling of not understanding what is going on.", watch, "confusion");
        add(items, BASIC_SIGNS, "Pay attention", THINKING, "Focus carefully on what someone is saying or doing.", watch, "pay_attention");
        add(items, BASIC_SIGNS, "Explain", THINKING, "Make something clear so another person understands it.", watch, "explain");
        add(items, BASIC_SIGNS, "Example", THINKING, "One case that shows what you mean, like a sample.", watch, "example");
        add(items, BASIC_SIGNS, "Decide", THINKING, "Make a choice between two or more options.", watch, "decide");
        add(items, BASIC_SIGNS, "Happy", FEELINGS, "Feeling glad and cheerful.", feel, "happy");
        add(items, BASIC_SIGNS, "Sad", FEELINGS, "Feeling low, the opposite of cheerful.", feel, "sad");
        add(items, BASIC_SIGNS, "Angry", FEELINGS, "Feeling mad and upset at someone or something.", feel, "angry");
        add(items, BASIC_SIGNS, "Worried", FEELINGS, "Feeling uneasy because something bad might happen.", feel, "worried");
        add(items, BASIC_SIGNS, "Stress", FEELINGS, "Pressure and tension when there is too much to handle.", feel, "stress");
        add(items, BASIC_SIGNS, "Shy", FEELINGS, "Feeling nervous or quiet around new people.", feel, "shy");
        add(items, BASIC_SIGNS, "Jealous", FEELINGS, "Wanting what someone else has.", feel, "jealous");
        add(items, BASIC_SIGNS, "Fear", FEELINGS, "The feeling of being scared of danger.", feel, "fear");
        add(items, BASIC_SIGNS, "Ego", FEELINGS, "Too much pride in yourself; thinking you are better than others.", feel, "ego");
        add(items, BASIC_SIGNS, "Patience", FEELINGS, "Waiting calmly without getting upset.", feel, "patience");
        add(items, BASIC_SIGNS, "Responsibility", IDEAS, "A duty or task that you are trusted to take care of.", watch, "responsibility");
        add(items, BASIC_SIGNS, "Hold", IDEAS, "Keep something in your hand or stop it from moving.", watch, "hold");
        add(items, BASIC_SIGNS, "Postpone", IDEAS, "Move something to a later time instead of doing it now.", watch, "postpone");
        add(items, BASIC_SIGNS, "Different", IDEAS, "Not the same as something else.", watch, "different");
        add(items, BASIC_SIGNS, "Possible", IDEAS, "Something that can happen or can be done.", watch, "possible");
        add(items, BASIC_SIGNS, "Impossible", IDEAS, "Something that cannot happen or cannot be done at all.", watch, "impossible");
        add(items, BASIC_SIGNS, "Difficult", IDEAS, "Hard to do or hard to understand.", watch, "difficult");
        add(items, BASIC_SIGNS, "Culture", IDEAS, "The customs, art and way of life of a group of people.", watch, "culture");
        add(items, BASIC_SIGNS, "Above", IDEAS, "Higher than something else; over it.", watch, "above");
        add(items, BASIC_SIGNS, "Below", IDEAS, "Lower than something else; under it.", watch, "below");
        // Recorded sentence clips, each one row cropped from the stacked Basic Sentences videos (videos/sentences/<slug>.mp4).
        String copy = "Watch the signer, then copy the signs in order. Tap 0.5× to slow it down.";
        addSentence(items, "I like you a lot", "Tell someone you really enjoy being with them.", copy, "i_like_you_a_lot", 0.49f);
        addSentence(items, "Sorry, I fell asleep", "Apologise for dozing off and missing something.", copy, "sorry_i_fell_asleep", 0.50f);
        addSentence(items, "It's very cold outside", "Warn someone about the chilly weather before they go out.", copy, "its_very_cold_outside", 0.44f);
        addSentence(items, "Leave me alone", "Ask someone firmly to give you some space.", copy, "leave_me_alone", 0.49f);
        addSentence(items, "Please help yourself", "Invite a guest to take food or anything they need.", copy, "please_help_yourself", 0.44f);
        addSentence(items, "I hope so", "Say you wish something will turn out to be true.", copy, "i_hope_so", 0.55f);
        addSentence(items, "I hope you understand", "Ask someone kindly to accept your reasons.", copy, "i_hope_you_understand", 0.41f);
        addSentence(items, "I will call you later", "Promise to phone someone at another time.", copy, "i_will_call_you_later", 0.45f);
        ALL = Collections.unmodifiableList(items);
    }

    private static String letterClue(char c) {
        if (c == 'A') return "The first letter of the alphabet, just before B.";
        if (c == 'Z') return "The last letter of the alphabet, right after Y.";
        return "The letter between " + (char) (c - 1) + " and " + (char) (c + 1) + ".";
    }

    private static void add(List<Lesson> out, String level, String label, String category, String meaning, String tip, String slug) {
        String folder = level.equals(BASIC_SIGNS) ? "basic" : "phrases";
        // signs/isl/<folder>/<slug>.png is the list thumbnail; videos/<folder>/<slug>.mp4 the optional real clip.
        out.add(new Lesson(level, label, category, tip, meaning, slug,
                "signs/isl/" + folder + "/" + slug + ".png", "videos/" + folder + "/" + slug + ".mp4"));
    }

    private static void addSentence(List<Lesson> out, String label, String meaning, String tip, String slug, float captionFreeWidth) {
        out.add(new Lesson(WORDS_SENTENCES, label, SENTENCES, tip, meaning, slug,
                "signs/isl/sentences/" + slug + ".png", "videos/sentences/" + slug + ".mp4"));
        CAPTION_FREE_WIDTH.put(slug, captionFreeWidth);
    }

    /** Right edge (0–1) of the band to show in a quiz; 1 when the clip has no caption. */
    public static float quizCropRight(Lesson lesson) {
        Float right = CAPTION_FREE_WIDTH.get(lesson.illustrationKey);
        return right == null ? 1f : right;
    }

    public static List<Lesson> byLevel(String level) { List<Lesson> out = new ArrayList<>(); for (Lesson lesson : ALL) if (lesson.level.equals(level)) out.add(lesson); return out; }
    public static Lesson find(String level, String label) { for (Lesson lesson : ALL) if (lesson.level.equals(level) && lesson.label.equalsIgnoreCase(label)) return lesson; return null; }
    public static boolean isLevelComplete(String level, Set<String> completedKeys) {
        List<Lesson> lessons = byLevel(level);
        if (lessons.isEmpty()) return false;
        for (Lesson lesson : lessons) if (!completedKeys.contains(lesson.key())) return false;
        return true;
    }
    private LessonCatalog() {}
}
