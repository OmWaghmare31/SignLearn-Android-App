package com.omwaghmare.signlearn.data;

import org.junit.Test;
import java.util.*;
import java.util.regex.Pattern;
import static org.junit.Assert.*;

public class QuizEngineTest {
    @Test public void checksAnswersWithoutCaseSensitivity() {
        assertTrue(QuizEngine.isCorrect(" a ", "A"));
        assertFalse(QuizEngine.isCorrect("B", "A"));
    }

    @Test public void everyLevelQuizUsesOnlyThatLevel() {
        for (String level : LessonCatalog.LEVELS) {
            List<QuizEngine.Question> questions = QuizEngine.create(level);
            assertFalse(questions.isEmpty());
            for (QuizEngine.Question q : questions) {
                assertEquals(level, q.lesson.level);
                assertEquals(4, new HashSet<>(q.options).size());
                assertTrue(q.options.contains(q.answer()));
            }
        }
    }

    @Test public void lessonMediaSlotsAreUniqueAndDescriptive() {
        Set<String> images = new HashSet<>();
        for (Lesson lesson : LessonCatalog.ALL) assertTrue("duplicate media slot: " + lesson.signAssetPath, images.add(lesson.signAssetPath));
        assertEquals(71, images.size());
        assertTrue(LessonCatalog.find(LessonCatalog.ALPHABETS, "Z").signAssetPath.endsWith("letter_z.png"));
    }

    @Test public void aLevelQuizUnlocksOnlyAfterAllLessonsAreComplete() {
        Set<String> done = new HashSet<>();
        List<Lesson> signs = LessonCatalog.byLevel(LessonCatalog.BASIC_SIGNS);
        assertFalse(LessonCatalog.isLevelComplete(LessonCatalog.BASIC_SIGNS, done));
        for (Lesson lesson : signs) {
            done.add(lesson.key());
            if (!lesson.equals(signs.get(signs.size() - 1))) assertFalse(LessonCatalog.isLevelComplete(LessonCatalog.BASIC_SIGNS, done));
        }
        assertTrue(LessonCatalog.isLevelComplete(LessonCatalog.BASIC_SIGNS, done));
        assertFalse(LessonCatalog.isLevelComplete("unknown", done));
    }

    @Test public void countsCorrectAnswers() { assertEquals(2, QuizEngine.score(Arrays.asList(true, false, true))); }

    @Test public void cluesNeverGiveAwayTheAnswer() {
        for (Lesson l : LessonCatalog.ALL) {
            assertNotNull(l.label + " needs a meaning clue", l.meaning);
            Pattern answer = Pattern.compile("(?<![\\p{L}\\p{N}])" + Pattern.quote(l.label.replace("…", "").trim()) + "(?![\\p{L}\\p{N}])", Pattern.CASE_INSENSITIVE);
            assertFalse("Clue for " + l.label + " contains the answer: " + l.meaning, answer.matcher(l.meaning).find());
        }
    }

    @Test public void numberHandShapesShowTheRightFingerCount() {
        assertEquals(10, LessonCatalog.NUMBER_FINGERS.length);
        for (int n = 1; n <= 10; n++) {
            boolean[] f = LessonCatalog.NUMBER_FINGERS[n - 1];
            assertEquals(5, f.length);
            int up = 0;
            for (boolean b : f) if (b) up++;
            if (n <= 5) assertEquals("fingers up for " + n, n, up);
            else if (n <= 9) { assertTrue(n + " uses the thumb", f[0]); assertEquals("fingers up for " + n, n - 6, up - 1); }
            else assertEquals("10 is one finger with a twist", 1, up);
        }
    }

    @Test public void onlyBasicSignsAndPhrasesUseMotionDemos() {
        for (Lesson l : LessonCatalog.ALL) {
            boolean staticLevel = l.level.equals(LessonCatalog.NUMBERS) || l.level.equals(LessonCatalog.ALPHABETS);
            assertEquals(l.key(), staticLevel, l.isStaticSign());
            assertEquals(l.key(), !staticLevel, l.hasMotionDemo());
            assertFalse(l.key() + " has a non-empty tip", l.tip == null || l.tip.trim().isEmpty());
        }
    }

    @Test public void quizShowsTheSignAndFallsBackToAClue() {
        for (QuizEngine.Question q : QuizEngine.create(LessonCatalog.ALPHABETS, l -> false)) {
            assertFalse(q.showsMedia);
            assertEquals(QuizEngine.cluePrompt(LessonCatalog.ALPHABETS), q.prompt);
            assertEquals(q.lesson.meaning, q.clue);
        }
        for (String level : Arrays.asList(LessonCatalog.NUMBERS, LessonCatalog.BASIC_SIGNS, LessonCatalog.WORDS_SENTENCES))
            for (QuizEngine.Question q : QuizEngine.create(level)) {
                assertTrue(level + " always has a built-in visual", q.showsMedia);
                assertNull(q.clue);
                assertEquals(QuizEngine.mediaPrompt(level), q.prompt);
            }
        assertEquals(10, QuizEngine.create(LessonCatalog.NUMBERS).size());
    }

    @Test public void everyNumberHasTwoOrThreeHandSteps() {
        for (Lesson l : LessonCatalog.byLevel(LessonCatalog.NUMBERS)) {
            assertTrue(l.label + " has 2–3 steps", l.steps.size() >= 2 && l.steps.size() <= 3);
            for (String step : l.steps) assertFalse(l.label + " step is blank", step.trim().isEmpty());
        }
        for (Lesson l : LessonCatalog.ALL) if (!l.level.equals(LessonCatalog.NUMBERS)) assertTrue(l.key() + " uses the tip only", l.steps.isEmpty());
    }

    @Test public void numberAndLetterPhotosAreBundledAndMappedInOrder() {
        // Gradle runs local unit tests from the app module directory.
        java.io.File assets = new java.io.File("src/main/assets");
        for (Lesson l : LessonCatalog.byLevel(LessonCatalog.NUMBERS))
            assertTrue("missing " + l.signAssetPath, new java.io.File(assets, l.signAssetPath).isFile());
        List<Lesson> letters = LessonCatalog.byLevel(LessonCatalog.ALPHABETS);
        assertEquals(26, letters.size());
        for (Lesson l : letters) {
            assertEquals("signs/isl/letters/letter_" + l.label.toLowerCase(Locale.ROOT) + ".png", l.signAssetPath);
            assertTrue("missing " + l.signAssetPath, new java.io.File(assets, l.signAssetPath).isFile());
        }
    }

    @Test public void basicSignsClipsAreBundledOneVideoPerSign() {
        String[] clips = {"remember", "confusion", "responsibility", "hold", "forget", "pay_attention", "explain", "example", "postpone",
                "happy", "sad", "angry", "worried", "stress", "shy", "jealous", "fear", "ego",
                "patience", "decide", "different", "possible", "impossible", "difficult", "culture", "above", "below"};
        java.io.File assets = new java.io.File("src/main/assets");
        Set<String> videos = new HashSet<>();
        for (Lesson l : LessonCatalog.byLevel(LessonCatalog.BASIC_SIGNS)) {
            assertTrue(l.key() + " video lives in videos/basic/", l.videoAssetPath.startsWith("videos/basic/"));
            assertTrue("duplicate video " + l.videoAssetPath, videos.add(l.videoAssetPath));
        }
        assertEquals(27, videos.size());
        for (String slug : clips) {
            String path = "videos/basic/" + slug + ".mp4";
            assertTrue("no lesson uses " + path, videos.contains(path));
            assertTrue("missing " + path, new java.io.File(assets, path).isFile());
            assertTrue("missing thumbnail for " + slug, new java.io.File(assets, "signs/isl/basic/" + slug + ".png").isFile());
        }
    }

    @Test public void sentenceClipsAreBundledAndQuizHidesTheirCaption() {
        String[] slugs = {"i_like_you_a_lot", "sorry_i_fell_asleep", "its_very_cold_outside", "leave_me_alone",
                "please_help_yourself", "i_hope_so", "i_hope_you_understand", "i_will_call_you_later"};
        java.io.File assets = new java.io.File("src/main/assets");
        List<Lesson> phrases = LessonCatalog.byLevel(LessonCatalog.WORDS_SENTENCES);
        assertEquals(8, phrases.size());
        for (String slug : slugs) {
            Lesson match = null;
            for (Lesson l : phrases) if (l.illustrationKey.equals(slug)) match = l;
            assertNotNull("no lesson for " + slug, match);
            assertEquals("videos/sentences/" + slug + ".mp4", match.videoAssetPath);
            assertTrue("missing " + match.videoAssetPath, new java.io.File(assets, match.videoAssetPath).length() > 0);
            assertTrue("missing thumbnail " + match.signAssetPath, new java.io.File(assets, match.signAssetPath).isFile());
            float right = LessonCatalog.quizCropRight(match);
            assertTrue(slug + " quiz band hides the caption but keeps the signer", right > 0.3f && right < 0.6f);
        }
        for (Lesson l : LessonCatalog.byLevel(LessonCatalog.BASIC_SIGNS)) assertEquals(1f, LessonCatalog.quizCropRight(l), 0f);
    }

    @Test public void everyMotionLessonPlaysItsOwnRecordedClip() {
        // The placeholder signs and phrases were removed: no Level 3-4 lesson may fall back to drawn art.
        java.io.File assets = new java.io.File("src/main/assets");
        for (String level : new String[]{LessonCatalog.BASIC_SIGNS, LessonCatalog.WORDS_SENTENCES})
            for (Lesson l : LessonCatalog.byLevel(level)) {
                assertTrue(l.key() + " has no clip", new java.io.File(assets, l.videoAssetPath).length() > 0);
                assertTrue(l.key() + " has no thumbnail", new java.io.File(assets, l.signAssetPath).isFile());
            }
        assertEquals(71, LessonCatalog.ALL.size());
    }
}
