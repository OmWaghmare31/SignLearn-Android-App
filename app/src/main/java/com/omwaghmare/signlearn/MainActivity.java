package com.omwaghmare.signlearn;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.ColorRes;
import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;
import com.omwaghmare.signlearn.data.Lesson;
import com.omwaghmare.signlearn.data.LessonCatalog;
import com.omwaghmare.signlearn.data.QuizEngine;
import com.omwaghmare.signlearn.data.SignDb;
import com.omwaghmare.signlearn.data.VideoClip;
import com.omwaghmare.signlearn.ui.AspectRatioFrameLayout;
import com.omwaghmare.signlearn.ui.LessonArtworkView;
import com.omwaghmare.signlearn.ui.LessonVideoView;
import com.omwaghmare.signlearn.ui.LevelStyle;
import com.omwaghmare.signlearn.util.AuthUtil;
import java.io.InputStream;
import java.text.DateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Screen coordinator. Every screen is an XML layout (res/layout/screen_*.xml) inflated into the
 * root container; this class only binds data and wires navigation.
 */
public class MainActivity extends AppCompatActivity {
    private static final String SESSION = "user_id";
    private static final String STATE_PAGE = "page", STATE_LEVEL = "level", STATE_LESSON = "lesson";

    private final ExecutorService authExecutor = Executors.newSingleThreadExecutor();
    private final Map<String, Boolean> assetCache = new HashMap<>();
    private SignDb db;
    private LayoutInflater inflater;
    private FrameLayout root;
    private long userId = -1;
    private String page = "welcome", activeLevel = LessonCatalog.NUMBERS;
    private int lessonIndex = 0;
    private Runnable backAction;
    private LessonVideoView activeVideo;

    // Quiz state
    private List<QuizEngine.Question> questions = new ArrayList<>();
    private int quizIndex, quizCorrect, selectedOption = -1;
    private boolean quizAnswered;

    // ───────────────────────────── lifecycle ─────────────────────────────

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        root = findViewById(R.id.root);
        inflater = LayoutInflater.from(this);
        db = new SignDb(this);
        userId = getPreferences(MODE_PRIVATE).getLong(SESSION, -1);
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (backAction != null) { backAction.run(); return; }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });
        if (userId < 1) { showWelcome(); return; }
        String savedPage = state == null ? "home" : state.getString(STATE_PAGE, "home");
        if (state != null) { activeLevel = state.getString(STATE_LEVEL, activeLevel); lessonIndex = state.getInt(STATE_LESSON, 0); }
        switch (savedPage) {
            case "lesson": showLesson(activeLevel, lessonIndex); break;
            case "level": case "quiz": case "result": showLevel(); break;
            case "progress": showProgress(); break;
            case "about": showAbout(); break;
            default: showHome();
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(STATE_PAGE, page);
        out.putString(STATE_LEVEL, activeLevel);
        out.putInt(STATE_LESSON, lessonIndex);
    }

    @Override protected void onPause() { super.onPause(); if (activeVideo != null) activeVideo.pause(); }

    @Override protected void onDestroy() { authExecutor.shutdownNow(); db.close(); super.onDestroy(); }

    // ───────────────────────────── helpers ─────────────────────────────

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private int color(@ColorRes int res) { return ContextCompat.getColor(this, res); }
    private ColorStateList tint(@ColorRes int res) { return ColorStateList.valueOf(color(res)); }
    private static int percent(int part, int whole) { return whole <= 0 ? 0 : Math.round(part * 100f / whole); }

    /** Inflates a screen layout, swaps it in with a short fade/slide, and wires the shared toolbar. */
    private View setScreen(@LayoutRes int layout, String pageName, String title, Runnable back) {
        activeVideo = null;
        page = pageName;
        backAction = back;
        View v = inflater.inflate(layout, root, false);
        root.removeAllViews();
        root.addView(v);
        v.setAlpha(0f);
        v.setTranslationY(dp(14));
        v.animate().alpha(1f).translationY(0f).setDuration(240).setInterpolator(new DecelerateInterpolator()).start();
        TextView toolbarTitle = v.findViewById(R.id.toolbar_title);
        if (toolbarTitle != null) toolbarTitle.setText(title);
        ImageButton backButton = v.findViewById(R.id.btn_back);
        if (backButton != null) {
            if (back == null) backButton.setVisibility(View.GONE);
            else backButton.setOnClickListener(x -> back.run());
        }
        boolean auth = "welcome".equals(pageName) || "login".equals(pageName) || "register".equals(pageName);
        getWindow().setStatusBarColor(ContextCompat.getColor(this, auth ? R.color.brand_deep : R.color.surface));
        new WindowInsetsControllerCompat(getWindow(), getWindow().getDecorView()).setAppearanceLightStatusBars(!auth);
        hideKeyboard();
        return v;
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus != null) ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(focus.getWindowToken(), 0);
    }

    private String text(TextInputLayout layout) {
        return layout.getEditText() == null || layout.getEditText().getText() == null ? "" : layout.getEditText().getText().toString();
    }

    private boolean assetExists(String path) {
        Boolean cached = assetCache.get(path);
        if (cached != null) return cached;
        boolean exists;
        try (InputStream ignored = getAssets().open(path)) { exists = true; } catch (Exception e) { exists = false; }
        assetCache.put(path, exists);
        return exists;
    }

    /**
     * Real video is only offered for the motion levels (Basic Signs, Basic sentences) and only when a
     * per-lesson .mp4 has been added to assets; otherwise those lessons play the character animation.
     */
    private VideoClip videoFor(Lesson lesson) {
        if (!lesson.hasMotionDemo() || !assetExists(lesson.videoAssetPath)) return null;
        return new VideoClip(lesson.videoAssetPath, lesson.videoAssetPath, 0, -1, 0f, LessonCatalog.quizCropRight(lesson));
    }

    private final Map<String, Float> videoAspectCache = new HashMap<>();

    /** Width / height of a bundled clip, read once from its metadata (portrait sign clips, wide sentence clips). */
    private float videoAspect(String path) {
        Float cached = videoAspectCache.get(path);
        if (cached != null) return cached;
        float aspect = 3f / 4f;
        android.media.MediaMetadataRetriever r = new android.media.MediaMetadataRetriever();
        try (android.content.res.AssetFileDescriptor fd = getAssets().openFd(path)) {
            r.setDataSource(fd.getFileDescriptor(), fd.getStartOffset(), fd.getLength());
            int w = Integer.parseInt(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH));
            int h = Integer.parseInt(r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT));
            if (w > 0 && h > 0) aspect = (float) w / h;
        } catch (Exception ignored) {
        } finally {
            try { r.release(); } catch (Exception ignored) { }
        }
        videoAspectCache.put(path, aspect);
        return aspect;
    }

    private boolean hasSignMedia(Lesson lesson) { return lesson.hasBuiltInVisual() || assetExists(lesson.signAssetPath); }

    private static FrameLayout.LayoutParams fill() {
        return new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    /**
     * Puts the lesson's visual on the stage and returns it.
     * Numbers and letters: the sign photo; a drawn hand / letter card only if the photo is missing.
     * Basic signs / phrases: real video if bundled, otherwise the looping character animation.
     */
    private View showVisual(AspectRatioFrameLayout stage, Lesson lesson, boolean quiz) {
        stage.removeAllViews();
        stage.setAspectRatio(4f / 3f);
        View visual;
        if (lesson.hasMotionDemo()) {
            VideoClip clip = videoFor(lesson);
            if (clip != null) {
                LessonVideoView video = new LessonVideoView(this);
                // Quizzes show only the signer band, hiding any burned-in sentence caption.
                video.setClip(clip, quiz);
                activeVideo = video;
                visual = video;
                float aspect = videoAspect(clip.assetPath);
                stage.setAspectRatio(quiz ? aspect * (clip.safeCropRight - clip.safeCropLeft) : aspect);
            } else {
                // Every Basic Signs / Basic sentences lesson ships with a clip; this only guards a missing file.
                LessonArtworkView art = new LessonArtworkView(this);
                art.setContent(lesson.level, lesson.level.equals(LessonCatalog.BASIC_SIGNS) ? "level_basic" : "level_phrases", "");
                visual = art;
            }
            visual.setContentDescription(quiz ? getString(R.string.visual_quiz) : getString(R.string.visual_motion, lesson.label));
        } else {
            ImageView photo = signPhoto(lesson);
            if (photo != null) {
                visual = photo;
            } else {
                LessonArtworkView art = new LessonArtworkView(this);
                art.setContent(lesson.level, lesson.illustrationKey, lesson.label);
                visual = art;
            }
            String desc = lesson.level.equals(LessonCatalog.NUMBERS) ? getString(R.string.visual_number, lesson.label)
                    : photo != null ? getString(R.string.visual_letter, lesson.label) : getString(R.string.visual_letter_card, lesson.label);
            visual.setContentDescription(quiz ? getString(R.string.visual_quiz) : desc);
        }
        stage.addView(visual, fill());
        return visual;
    }

    private ImageView signPhoto(Lesson lesson) {
        if (!assetExists(lesson.signAssetPath)) return null;
        try (InputStream in = getAssets().open(lesson.signAssetPath)) {
            Bitmap bitmap = BitmapFactory.decodeStream(in);
            if (bitmap == null) return null;
            ImageView image = new ImageView(this);
            image.setImageBitmap(bitmap);
            image.setScaleType(ImageView.ScaleType.FIT_CENTER);
            image.setBackgroundColor(color(R.color.white));
            return image;
        } catch (Exception e) { return null; }
    }

    private Set<String> completedKeys() { return new HashSet<>(db.completed(userId)); }

    private int completedCount(String level, Set<String> keys) {
        int count = 0;
        for (Lesson l : LessonCatalog.byLevel(level)) if (keys.contains(l.key())) count++;
        return count;
    }

    private int indexOfLesson(Lesson target) {
        List<Lesson> list = LessonCatalog.byLevel(target.level);
        for (int i = 0; i < list.size(); i++) if (list.get(i).key().equals(target.key())) return i;
        return 0;
    }

    private void bindLevelIcon(View parent, LevelStyle s) {
        View bg = parent.findViewById(R.id.icon_bg);
        bg.setBackgroundTintList(tint(s.containerColorRes));
        TextView glyph = parent.findViewById(R.id.icon_text);
        ImageView icon = parent.findViewById(R.id.icon_image);
        if (s.glyph != null) {
            glyph.setVisibility(View.VISIBLE); glyph.setText(s.glyph); glyph.setTextColor(color(s.accentColorRes));
            icon.setVisibility(View.GONE);
        } else {
            icon.setVisibility(View.VISIBLE); icon.setImageResource(s.iconRes); icon.setImageTintList(tint(s.accentColorRes));
            glyph.setVisibility(View.GONE);
        }
    }

    private void styleProgress(LinearProgressIndicator p, LevelStyle s, int value, int max) {
        p.setIndicatorColor(color(s.accentColorRes));
        p.setTrackColor(color(s.containerColorRes));
        p.setMax(Math.max(1, max));
        p.setProgressCompat(value, true);
    }

    // ───────────────────────────── welcome & auth ─────────────────────────────

    private void showWelcome() {
        View v = setScreen(R.layout.screen_welcome, "welcome", null, null);
        v.findViewById(R.id.btn_register).setOnClickListener(x -> showRegister());
        v.findViewById(R.id.btn_login).setOnClickListener(x -> showLogin());
    }

    private void setBusy(MaterialButton button, View spinner, boolean busy, String busyText, String idleText) {
        button.setEnabled(!busy);
        button.setText(busy ? busyText : idleText);
        spinner.setVisibility(busy ? View.VISIBLE : View.GONE);
    }

    private void showError(TextView error, String message) {
        error.setText(message);
        error.setVisibility(message == null || message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void showRegister() {
        View v = setScreen(R.layout.screen_register, "register", getString(R.string.create_account), this::showWelcome);
        TextInputLayout first = v.findViewById(R.id.layout_first), last = v.findViewById(R.id.layout_last),
                user = v.findViewById(R.id.layout_username), pass = v.findViewById(R.id.layout_password), confirm = v.findViewById(R.id.layout_confirm);
        TextView error = v.findViewById(R.id.auth_error);
        View spinner = v.findViewById(R.id.auth_progress);
        MaterialButton submit = v.findViewById(R.id.btn_submit);
        submit.setOnClickListener(x -> {
            hideKeyboard();
            String f = text(first), l = text(last), u = text(user), p = text(pass), c = text(confirm);
            first.setError(AuthUtil.nonEmpty(f) ? null : getString(R.string.error_required));
            last.setError(AuthUtil.nonEmpty(l) ? null : getString(R.string.error_required));
            user.setError(AuthUtil.nonEmpty(u) ? null : getString(R.string.error_required));
            pass.setError(p.length() >= 8 ? null : getString(R.string.error_password_short));
            confirm.setError(p.equals(c) ? null : getString(R.string.error_password_match));
            if (!AuthUtil.validRegistration(f, l, u, p, c)) return;
            showError(error, null);
            setBusy(submit, spinner, true, getString(R.string.creating_account), getString(R.string.create_account));
            authExecutor.execute(() -> {
                boolean ok = false;
                try { ok = db.register(f, l, u, p); } catch (RuntimeException ignored) { }
                boolean result = ok;
                runOnUiThread(() -> {
                    if (isFinishing() || !page.equals("register")) return;
                    setBusy(submit, spinner, false, getString(R.string.creating_account), getString(R.string.create_account));
                    if (result) { showLogin(); Snackbar.make(root, R.string.account_created, Snackbar.LENGTH_LONG).show(); }
                    else showError(error, getString(R.string.error_username_taken));
                });
            });
        });
        v.findViewById(R.id.btn_switch).setOnClickListener(x -> showLogin());
    }

    private void showLogin() {
        View v = setScreen(R.layout.screen_login, "login", getString(R.string.sign_in), this::showWelcome);
        TextInputLayout user = v.findViewById(R.id.layout_username), pass = v.findViewById(R.id.layout_password);
        TextView error = v.findViewById(R.id.auth_error);
        View spinner = v.findViewById(R.id.auth_progress);
        MaterialButton submit = v.findViewById(R.id.btn_submit);
        submit.setOnClickListener(x -> {
            hideKeyboard();
            String u = text(user), p = text(pass);
            if (!AuthUtil.nonEmpty(u) || !AuthUtil.nonEmpty(p)) { showError(error, getString(R.string.error_login_empty)); return; }
            showError(error, null);
            setBusy(submit, spinner, true, getString(R.string.signing_in), getString(R.string.sign_in));
            authExecutor.execute(() -> {
                long id = -1;
                try { id = db.userId(u, p); } catch (RuntimeException ignored) { }
                long result = id;
                runOnUiThread(() -> {
                    if (isFinishing() || !page.equals("login")) return;
                    setBusy(submit, spinner, false, getString(R.string.signing_in), getString(R.string.sign_in));
                    if (result < 0) { showError(error, getString(R.string.error_login)); return; }
                    userId = result;
                    getPreferences(MODE_PRIVATE).edit().putLong(SESSION, userId).apply();
                    showHome();
                });
            });
        });
        v.findViewById(R.id.btn_switch).setOnClickListener(x -> showRegister());
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_body)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.log_out, (d, w) -> {
                    userId = -1;
                    getPreferences(MODE_PRIVATE).edit().remove(SESSION).apply();
                    showWelcome();
                }).show();
    }

    // ───────────────────────────── home ─────────────────────────────

    private void showHome() {
        if (userId < 1) { showWelcome(); return; }
        View v = setScreen(R.layout.screen_home, "home", null, null);
        Set<String> done = completedKeys();
        int total = LessonCatalog.ALL.size(), finished = 0;
        for (Lesson l : LessonCatalog.ALL) if (done.contains(l.key())) finished++;

        ((TextView) v.findViewById(R.id.home_greeting)).setText(getString(R.string.home_greeting, db.displayName(userId)));
        ((TextView) v.findViewById(R.id.home_progress_label)).setText(getString(R.string.lessons_complete_of, finished, total));
        ((TextView) v.findViewById(R.id.home_progress_percent)).setText(getString(R.string.percent, percent(finished, total)));
        LinearProgressIndicator bar = v.findViewById(R.id.home_progress);
        bar.setMax(total);
        bar.setProgressCompat(finished, true);

        MaterialButton cont = v.findViewById(R.id.btn_continue);
        Lesson next = null;
        for (Lesson l : LessonCatalog.ALL) if (!done.contains(l.key())) { next = l; break; }
        if (next == null) { cont.setText(R.string.all_lessons_done); cont.setOnClickListener(x -> showProgress()); }
        else {
            Lesson target = next;
            cont.setText(finished == 0 ? getString(R.string.start_learning) : getString(R.string.continue_with, LevelStyle.of(target.level).title, target.label));
            cont.setOnClickListener(x -> showLesson(target.level, indexOfLesson(target)));
        }

        LinearLayout list = v.findViewById(R.id.level_list);
        for (String id : LessonCatalog.LEVELS) list.addView(levelCard(list, id, done));
        v.findViewById(R.id.action_progress).setOnClickListener(x -> showProgress());
        v.findViewById(R.id.action_about).setOnClickListener(x -> showAbout());
        v.findViewById(R.id.btn_logout).setOnClickListener(x -> confirmLogout());
    }

    private View levelCard(ViewGroup parent, String id, Set<String> done) {
        View card = inflater.inflate(R.layout.item_level_card, parent, false);
        LevelStyle s = LevelStyle.of(id);
        bindLevelIcon(card, s);
        TextView kicker = card.findViewById(R.id.level_kicker);
        kicker.setText(getString(R.string.level_kicker, s.number));
        kicker.setTextColor(color(s.accentColorRes));
        ((TextView) card.findViewById(R.id.level_title)).setText(s.title);
        ((TextView) card.findViewById(R.id.level_desc)).setText(s.description);
        int total = LessonCatalog.byLevel(id).size(), c = completedCount(id, done);
        styleProgress(card.findViewById(R.id.level_progress), s, c, total);
        ((TextView) card.findViewById(R.id.level_count)).setText(getString(R.string.count_of, c, total));

        TextView status = card.findViewById(R.id.level_status);
        SignDb.QuizAttempt best = db.bestQuiz(userId, id);
        String statusText;
        int statusIcon = 0;
        if (c == total) {
            statusText = best != null ? getString(R.string.status_quiz_best, best.score, best.total) : getString(R.string.status_quiz_ready);
            statusIcon = R.drawable.ic_trophy;
        } else if (c == 0) statusText = getString(R.string.status_not_started);
        else { statusText = getString(R.string.status_left, total - c); statusIcon = R.drawable.ic_lock; }
        status.setText(statusText);
        status.setTextColor(color(s.accentColorRes));
        status.setBackgroundTintList(tint(s.containerColorRes));
        android.graphics.drawable.Drawable icon = statusIcon == 0 ? null : ContextCompat.getDrawable(this, statusIcon);
        if (icon != null) { icon = icon.mutate(); icon.setBounds(0, 0, dp(16), dp(16)); icon.setTint(color(s.accentColorRes)); }
        status.setCompoundDrawablesRelative(icon, null, null, null);

        card.setOnClickListener(x -> openLevel(id));
        card.setContentDescription("Level " + s.number + ", " + s.title + ", " + c + " of " + total + " lessons complete. " + statusText);
        return card;
    }

    // ───────────────────────────── level ─────────────────────────────

    private void openLevel(String level) { activeLevel = level; showLevel(); }

    private void showLevel() {
        LevelStyle s = LevelStyle.of(activeLevel);
        View v = setScreen(R.layout.screen_level, "level", s.title, this::showHome);
        Set<String> done = completedKeys();
        List<Lesson> items = LessonCatalog.byLevel(activeLevel);
        int completed = completedCount(activeLevel, done);

        ((MaterialCardView) v.findViewById(R.id.level_header)).setCardBackgroundColor(color(s.containerColorRes));
        bindLevelIcon(v, s);
        v.findViewById(R.id.icon_bg).setBackgroundTintList(tint(R.color.white));
        TextView kicker = v.findViewById(R.id.level_kicker);
        kicker.setText(getString(R.string.level_kicker, s.number));
        kicker.setTextColor(color(s.accentColorRes));
        ((TextView) v.findViewById(R.id.level_title)).setText(s.title);
        ((TextView) v.findViewById(R.id.level_desc)).setText(s.description);
        LinearProgressIndicator progress = v.findViewById(R.id.level_progress);
        styleProgress(progress, s, completed, items.size());
        progress.setTrackColor(color(R.color.white));
        ((TextView) v.findViewById(R.id.level_count)).setText(getString(R.string.count_of, completed, items.size()));

        boolean grid = activeLevel.equals(LessonCatalog.NUMBERS) || activeLevel.equals(LessonCatalog.ALPHABETS);
        if (grid) {
            GridLayout g = v.findViewById(R.id.lesson_grid);
            g.setVisibility(View.VISIBLE);
            g.setColumnCount(activeLevel.equals(LessonCatalog.NUMBERS) ? 5 : 4);
            for (Lesson lesson : items) g.addView(lessonTile(g, lesson, done.contains(lesson.key()), s));
        } else {
            LinearLayout list = v.findViewById(R.id.lesson_list);
            list.setVisibility(View.VISIBLE);
            String category = null;
            for (Lesson lesson : items) {
                if (!lesson.category.equals(category)) { category = lesson.category; list.addView(sectionHeader(list, category, s)); }
                list.addView(lessonRow(list, lesson, done.contains(lesson.key())));
            }
        }

        ImageView quizIcon = v.findViewById(R.id.quiz_icon);
        TextView quizSub = v.findViewById(R.id.quiz_sub);
        MaterialButton quizButton = v.findViewById(R.id.btn_quiz);
        int questionCount = activeLevel.equals(LessonCatalog.NUMBERS) ? items.size() : Math.min(8, items.size());
        boolean unlocked = completed == items.size();
        quizIcon.setImageResource(unlocked ? R.drawable.ic_trophy : R.drawable.ic_lock);
        quizIcon.setImageTintList(tint(unlocked ? s.accentColorRes : R.color.muted));
        quizIcon.setBackgroundTintList(tint(unlocked ? s.containerColorRes : R.color.surface_variant));
        if (unlocked) {
            SignDb.QuizAttempt best = db.bestQuiz(userId, activeLevel);
            quizSub.setText(best == null ? getString(R.string.quiz_ready_body, questionCount) : getString(R.string.quiz_best_body, questionCount, best.score, best.total));
            quizButton.setText(R.string.start_quiz);
            quizButton.setIconResource(R.drawable.ic_play);
            quizButton.setOnClickListener(x -> startQuiz(activeLevel));
        } else {
            quizSub.setText(getString(R.string.quiz_locked_body, items.size() - completed));
            quizButton.setText(R.string.locked);
            quizButton.setIconResource(R.drawable.ic_lock);
            quizButton.setEnabled(false);
        }
    }

    private View lessonTile(GridLayout grid, Lesson lesson, boolean done, LevelStyle s) {
        MaterialCardView tile = (MaterialCardView) inflater.inflate(R.layout.item_lesson_tile, grid, false);
        GridLayout.LayoutParams lp = new GridLayout.LayoutParams(GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
        lp.width = 0;
        lp.height = dp(activeLevel.equals(LessonCatalog.NUMBERS) ? 64 : 72);
        lp.setMargins(dp(5), dp(5), dp(5), dp(5));
        tile.setLayoutParams(lp);
        TextView label = tile.findViewById(R.id.tile_label);
        label.setText(lesson.label);
        label.setTextColor(color(done ? R.color.white : s.accentColorRes));
        if (done) { tile.setCardBackgroundColor(color(s.accentColorRes)); tile.setStrokeWidth(0); }
        ImageView check = tile.findViewById(R.id.tile_check);
        check.setVisibility(done ? View.VISIBLE : View.GONE);
        check.setImageTintList(tint(R.color.white));
        tile.setContentDescription(lesson.category + " " + lesson.label + (done ? ", completed" : ""));
        tile.setOnClickListener(x -> showLesson(activeLevel, indexOfLesson(lesson)));
        return tile;
    }

    private TextView sectionHeader(ViewGroup parent, String title, LevelStyle s) {
        TextView h = new TextView(this);
        h.setText(title);
        h.setTextAppearance(R.style.Text_SignLearn_Kicker);
        h.setTextColor(color(s.accentColorRes));
        androidx.core.view.ViewCompat.setAccessibilityHeading(h, true);
        h.setPadding(dp(4), dp(parent.getChildCount() == 0 ? 0 : 14), dp(4), dp(8));
        return h;
    }

    private View lessonRow(ViewGroup parent, Lesson lesson, boolean done) {
        View row = inflater.inflate(R.layout.item_lesson_row, parent, false);
        ImageView thumb = signPhoto(lesson);
        if (thumb != null) {
            ImageView photo = row.findViewById(R.id.row_photo);
            photo.setImageDrawable(thumb.getDrawable());
            photo.setImageTintList(null);
            photo.setPadding(0, 0, 0, 0);
        }
        ((TextView) row.findViewById(R.id.row_title)).setText(lesson.label);
        ((TextView) row.findViewById(R.id.row_sub)).setText(lesson.category);
        ImageView state = row.findViewById(R.id.row_state);
        state.setImageResource(done ? R.drawable.ic_check_circle : R.drawable.ic_chevron_right);
        state.setImageTintList(tint(done ? R.color.success : R.color.muted));
        row.setContentDescription(lesson.label + ", " + lesson.category + (done ? ", completed" : ""));
        row.setOnClickListener(x -> showLesson(lesson.level, indexOfLesson(lesson)));
        return row;
    }

    // ───────────────────────────── lesson ─────────────────────────────

    private void showLesson(String level, int index) {
        activeLevel = level;
        List<Lesson> lessons = LessonCatalog.byLevel(level);
        if (lessons.isEmpty()) return;
        lessonIndex = Math.max(0, Math.min(index, lessons.size() - 1));
        Lesson lesson = lessons.get(lessonIndex);
        LevelStyle s = LevelStyle.of(level);
        View v = setScreen(R.layout.screen_lesson, "lesson", s.title, this::showLevel);

        TextView step = v.findViewById(R.id.lesson_step);
        step.setText(getString(R.string.lesson_step, lessonIndex + 1, lessons.size()));
        step.setTextColor(color(s.accentColorRes));
        step.setBackgroundTintList(tint(s.containerColorRes));
        ((TextView) v.findViewById(R.id.lesson_title)).setText(lesson.label);
        TextView tip = v.findViewById(R.id.lesson_tip);
        tip.setText(lesson.tip);
        ImageView tipIcon = v.findViewById(R.id.tip_icon);
        tipIcon.setImageTintList(tint(s.accentColorRes));
        tipIcon.setBackgroundTintList(tint(s.containerColorRes));

        AspectRatioFrameLayout stage = v.findViewById(R.id.media_stage);
        showVisual(stage, lesson, false);
        if (!lesson.steps.isEmpty()) {
            // Numbers: 2–3 numbered hand-position steps replace the one-line tip.
            v.findViewById(R.id.tip_card).setVisibility(View.GONE);
            LinearLayout stepsCard = v.findViewById(R.id.steps_card);
            stepsCard.setVisibility(View.VISIBLE);
            for (int i = 0; i < lesson.steps.size(); i++) {
                View item = inflater.inflate(R.layout.item_step, stepsCard, false);
                TextView num = item.findViewById(R.id.step_number);
                num.setText(String.valueOf(i + 1));
                num.setTextColor(color(s.accentColorRes));
                num.setBackgroundTintList(tint(s.containerColorRes));
                ((TextView) item.findViewById(R.id.step_text)).setText(lesson.steps.get(i));
                item.setContentDescription("Step " + (i + 1) + ": " + lesson.steps.get(i));
                stepsCard.addView(item);
            }
        }

        MaterialButton prev = v.findViewById(R.id.btn_prev), next = v.findViewById(R.id.btn_next), complete = v.findViewById(R.id.btn_complete);
        prev.setEnabled(lessonIndex > 0);
        next.setEnabled(lessonIndex < lessons.size() - 1);
        prev.setOnClickListener(x -> showLesson(level, lessonIndex - 1));
        next.setOnClickListener(x -> showLesson(level, lessonIndex + 1));
        bindCompleteButton(complete, completedKeys().contains(lesson.key()));
        complete.setOnClickListener(x -> {
            if (completedKeys().contains(lesson.key())) return;
            db.complete(userId, lesson.key());
            bindCompleteButton(complete, true);
            complete.animate().scaleX(1.05f).scaleY(1.05f).setDuration(120).withEndAction(() -> complete.animate().scaleX(1f).scaleY(1f).setDuration(160).start()).start();
            boolean levelDone = LessonCatalog.isLevelComplete(level, completedKeys());
            View anchor = v.findViewById(R.id.btn_complete);
            if (levelDone) {
                Snackbar.make(root, R.string.level_complete_unlocked, Snackbar.LENGTH_LONG).setAnchorView(anchor)
                        .setAction(R.string.start_quiz, a -> startQuiz(level)).show();
            } else if (lessonIndex < lessons.size() - 1) {
                Snackbar.make(root, getString(R.string.saved_progress, lesson.label), Snackbar.LENGTH_SHORT).setAnchorView(anchor)
                        .setAction(R.string.next, a -> showLesson(level, lessonIndex + 1)).show();
            }
        });
    }

    private void bindCompleteButton(MaterialButton button, boolean done) {
        button.setText(done ? R.string.completed : R.string.mark_complete);
        button.setIconResource(done ? R.drawable.ic_check_circle : R.drawable.ic_check);
        button.setBackgroundTintList(tint(done ? R.color.success : R.color.brand));
    }

    // ───────────────────────────── quiz ─────────────────────────────

    private void startQuiz(String level) {
        if (!LessonCatalog.isLevelComplete(level, completedKeys())) { openLevel(level); return; }
        activeLevel = level;
        questions = QuizEngine.create(level, this::hasSignMedia);
        quizIndex = 0;
        quizCorrect = 0;
        showQuizQuestion();
    }

    private void confirmLeaveQuiz() {
        if (quizIndex == 0 && !quizAnswered) { showLevel(); return; }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.leave_quiz_title)
                .setMessage(R.string.leave_quiz_body)
                .setNegativeButton(R.string.keep_going, null)
                .setPositiveButton(R.string.leave, (d, w) -> showLevel())
                .show();
    }

    private void showQuizQuestion() {
        if (quizIndex >= questions.size()) { showQuizResult(); return; }
        QuizEngine.Question q = questions.get(quizIndex);
        quizAnswered = false;
        selectedOption = -1;
        LevelStyle s = LevelStyle.of(activeLevel);
        View v = setScreen(R.layout.screen_quiz, "quiz", getString(R.string.quiz_title, s.title), this::confirmLeaveQuiz);
        ImageButton close = v.findViewById(R.id.btn_back);
        close.setImageResource(R.drawable.ic_close);
        close.setContentDescription(getString(R.string.close));

        ((TextView) v.findViewById(R.id.quiz_counter)).setText(getString(R.string.question_of, quizIndex + 1, questions.size()));
        ((TextView) v.findViewById(R.id.quiz_score)).setText(getString(R.string.correct_so_far, quizCorrect));
        LinearProgressIndicator progress = v.findViewById(R.id.quiz_progress);
        progress.setMax(questions.size());
        progress.setProgressCompat(quizIndex, false);
        progress.post(() -> progress.setProgressCompat(quizIndex + 1, true));
        ((TextView) v.findViewById(R.id.quiz_prompt)).setText(q.prompt);

        if (q.showsMedia) {
            v.findViewById(R.id.quiz_media_card).setVisibility(View.VISIBLE);
            // Numbers and letters quiz on the sign photo; motion levels on the animation/video.
            showVisual(v.findViewById(R.id.quiz_stage), q.lesson, true);
        } else {
            v.findViewById(R.id.clue_card).setVisibility(View.VISIBLE);
            ((TextView) v.findViewById(R.id.quiz_clue)).setText(q.clue);
            LessonArtworkView clueArt = v.findViewById(R.id.clue_art);
            // Letter cards draw the answer, so clue questions always get a neutral "?" card.
            clueArt.setContent(q.lesson.level, "quiz_clue", "");
            clueArt.setContentDescription(getString(R.string.clue_art_desc));
        }

        LinearLayout options = v.findViewById(R.id.quiz_options);
        MaterialButton action = v.findViewById(R.id.btn_quiz_action);
        action.setEnabled(false);
        List<MaterialCardView> cards = new ArrayList<>();
        for (int i = 0; i < q.options.size(); i++) {
            MaterialCardView card = (MaterialCardView) inflater.inflate(R.layout.item_quiz_option, options, false);
            String letter = String.valueOf((char) ('A' + i));
            ((TextView) card.findViewById(R.id.option_letter)).setText(letter);
            ((TextView) card.findViewById(R.id.option_text)).setText(q.options.get(i));
            card.setContentDescription(getString(R.string.option_desc, letter, q.options.get(i)));
            int index = i;
            card.setOnClickListener(x -> {
                if (quizAnswered) return;
                selectedOption = index;
                for (int j = 0; j < cards.size(); j++) styleOption(cards.get(j), j == index ? OptionState.SELECTED : OptionState.IDLE);
                action.setEnabled(true);
            });
            cards.add(card);
            options.addView(card);
        }

        action.setText(R.string.check_answer);
        action.setOnClickListener(x -> {
            if (!quizAnswered) {
                if (selectedOption < 0) return;
                quizAnswered = true;
                boolean correct = QuizEngine.isCorrect(q.options.get(selectedOption), q.answer());
                if (correct) quizCorrect++;
                for (int j = 0; j < cards.size(); j++) {
                    boolean isAnswer = QuizEngine.isCorrect(q.options.get(j), q.answer());
                    styleOption(cards.get(j), isAnswer ? OptionState.CORRECT : j == selectedOption ? OptionState.WRONG : OptionState.DIMMED);
                    cards.get(j).setClickable(false);
                }
                ((TextView) v.findViewById(R.id.quiz_score)).setText(getString(R.string.correct_so_far, quizCorrect));
                showFeedback(v, correct, q.answer());
                action.setText(quizIndex == questions.size() - 1 ? R.string.see_results : R.string.next_question);
            } else {
                quizIndex++;
                showQuizQuestion();
            }
        });
    }

    private enum OptionState { IDLE, SELECTED, CORRECT, WRONG, DIMMED }

    private void styleOption(MaterialCardView card, OptionState state) {
        TextView letter = card.findViewById(R.id.option_letter);
        ImageView icon = card.findViewById(R.id.option_icon);
        int stroke = R.color.line, bg = R.color.white, badge = R.color.surface_variant, badgeText = R.color.muted;
        int strokeWidth = dp(1.5f), iconRes = 0;
        float alpha = 1f;
        switch (state) {
            case SELECTED: stroke = R.color.brand; bg = R.color.brand_container; badge = R.color.brand; badgeText = R.color.white; strokeWidth = dp(2); break;
            case CORRECT: stroke = R.color.success; bg = R.color.success_container; badge = R.color.success; badgeText = R.color.white; strokeWidth = dp(2); iconRes = R.drawable.ic_check_circle; break;
            case WRONG: stroke = R.color.error; bg = R.color.error_container; badge = R.color.error; badgeText = R.color.white; strokeWidth = dp(2); iconRes = R.drawable.ic_close; break;
            case DIMMED: alpha = 0.55f; break;
            default: break;
        }
        card.setStrokeColor(color(stroke));
        card.setStrokeWidth(strokeWidth);
        card.setCardBackgroundColor(color(bg));
        letter.setBackgroundTintList(tint(badge));
        letter.setTextColor(color(badgeText));
        card.setAlpha(alpha);
        if (iconRes != 0) {
            icon.setVisibility(View.VISIBLE);
            icon.setImageResource(iconRes);
            icon.setImageTintList(tint(state == OptionState.CORRECT ? R.color.success : R.color.error));
            icon.setScaleX(0f); icon.setScaleY(0f);
            icon.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(new android.view.animation.OvershootInterpolator()).start();
        } else icon.setVisibility(View.GONE);
        card.setSelected(state == OptionState.SELECTED);
    }

    private void showFeedback(View screen, boolean correct, String answer) {
        MaterialCardView card = screen.findViewById(R.id.feedback_card);
        card.setCardBackgroundColor(color(correct ? R.color.success_container : R.color.error_container));
        ImageView icon = screen.findViewById(R.id.feedback_icon);
        icon.setImageResource(correct ? R.drawable.ic_check_circle : R.drawable.ic_info);
        icon.setImageTintList(tint(correct ? R.color.success : R.color.error));
        TextView text = screen.findViewById(R.id.feedback_text);
        text.setText(correct ? getString(R.string.feedback_correct) : getString(R.string.feedback_wrong, answer));
        text.setTextColor(color(correct ? R.color.success : R.color.error));
        card.setVisibility(View.VISIBLE);
        card.setAlpha(0f);
        card.setTranslationY(dp(8));
        card.animate().alpha(1f).translationY(0).setDuration(200).start();
    }

    private void showQuizResult() {
        int total = questions.size();
        db.saveQuiz(userId, activeLevel, quizCorrect, total);
        SignDb.QuizAttempt best = db.bestQuiz(userId, activeLevel);
        LevelStyle s = LevelStyle.of(activeLevel);
        View v = setScreen(R.layout.screen_result, "result", getString(R.string.quiz_results), this::showLevel);
        int pct = percent(quizCorrect, total);

        CircularProgressIndicator ring = v.findViewById(R.id.result_ring);
        ring.setMax(100);
        ring.setIndicatorColor(color(pct >= 70 ? R.color.success : s.accentColorRes));
        ring.setProgressCompat(0, false);
        ring.postDelayed(() -> ring.setProgressCompat(pct, true), 200);

        TextView score = v.findViewById(R.id.result_score);
        ValueAnimator count = ValueAnimator.ofInt(0, quizCorrect);
        count.setDuration(700);
        count.setStartDelay(200);
        count.addUpdateListener(a -> score.setText(getString(R.string.count_of, (int) a.getAnimatedValue(), total)));
        score.setText(getString(R.string.count_of, 0, total));
        count.start();
        ((TextView) v.findViewById(R.id.result_percent)).setText(getString(R.string.percent, pct));
        ((ImageView) v.findViewById(R.id.result_icon)).setImageTintList(tint(pct >= 70 ? R.color.gold : R.color.outline));

        int title, message;
        if (pct == 100) { title = R.string.result_perfect; message = R.string.result_perfect_body; }
        else if (pct >= 70) { title = R.string.result_great; message = R.string.result_great_body; }
        else if (pct >= 40) { title = R.string.result_good; message = R.string.result_good_body; }
        else { title = R.string.result_start; message = R.string.result_start_body; }
        ((TextView) v.findViewById(R.id.result_title)).setText(title);
        ((TextView) v.findViewById(R.id.result_message)).setText(message);
        ((TextView) v.findViewById(R.id.stat_correct)).setText(String.valueOf(quizCorrect));
        ((TextView) v.findViewById(R.id.stat_missed)).setText(String.valueOf(total - quizCorrect));
        ((TextView) v.findViewById(R.id.stat_best)).setText(best == null ? "—" : getString(R.string.count_of, best.score, best.total));

        v.findViewById(R.id.btn_retry).setOnClickListener(x -> startQuiz(activeLevel));
        v.findViewById(R.id.btn_review).setOnClickListener(x -> showLevel());
        v.findViewById(R.id.btn_home).setOnClickListener(x -> showHome());
    }

    // ───────────────────────────── progress & about ─────────────────────────────

    private void showProgress() {
        View v = setScreen(R.layout.screen_progress, "progress", getString(R.string.progress_title), this::showHome);
        Set<String> done = completedKeys();
        Set<String> currentKeys = new HashSet<>();
        int total = 0, finished = 0;
        for (Lesson l : LessonCatalog.ALL) { total++; currentKeys.add(l.key()); if (done.contains(l.key())) finished++; }
        ((TextView) v.findViewById(R.id.progress_percent)).setText(getString(R.string.percent, percent(finished, total)));
        ((TextView) v.findViewById(R.id.progress_summary)).setText(getString(R.string.lessons_complete_of, finished, total));
        LinearProgressIndicator overall = v.findViewById(R.id.progress_overall);
        overall.setMax(total);
        overall.setProgressCompat(finished, true);

        LinearLayout levels = v.findViewById(R.id.progress_levels);
        for (String id : LessonCatalog.LEVELS) {
            LevelStyle s = LevelStyle.of(id);
            View card = inflater.inflate(R.layout.item_progress_level, levels, false);
            bindLevelIcon(card, s);
            int c = completedCount(id, done), n = LessonCatalog.byLevel(id).size();
            ((TextView) card.findViewById(R.id.level_title)).setText(s.title);
            ((TextView) card.findViewById(R.id.level_count)).setText(getString(R.string.count_of, c, n));
            styleProgress(card.findViewById(R.id.level_progress), s, c, n);
            SignDb.QuizAttempt best = db.bestQuiz(userId, id);
            TextView status = card.findViewById(R.id.level_status);
            status.setText(best == null ? getString(R.string.progress_no_quiz) : getString(R.string.status_quiz_best, best.score, best.total));
            status.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_trophy, 0, 0, 0);
            status.setCompoundDrawableTintList(tint(best == null ? R.color.outline : R.color.gold));
            card.setOnClickListener(x -> openLevel(id));
            levels.addView(card);
        }

        LinearLayout history = v.findViewById(R.id.quiz_history);
        List<SignDb.QuizAttempt> attempts = db.quizAttempts(userId, 20);
        v.findViewById(R.id.quiz_empty).setVisibility(attempts.isEmpty() ? View.VISIBLE : View.GONE);
        DateFormat dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        for (SignDb.QuizAttempt a : attempts) {
            View row = inflater.inflate(R.layout.item_quiz_history, history, false);
            boolean known = LessonCatalog.LEVELS.contains(a.level);
            LevelStyle s = LevelStyle.of(a.level);
            int pct = percent(a.score, a.total);
            TextView badge = row.findViewById(R.id.history_percent);
            badge.setText(getString(R.string.percent, pct));
            badge.setBackgroundTintList(tint(pct >= 70 ? R.color.success_container : known ? s.containerColorRes : R.color.surface_variant));
            badge.setTextColor(color(pct >= 70 ? R.color.success : known ? s.accentColorRes : R.color.muted));
            ((TextView) row.findViewById(R.id.history_level)).setText(known ? getString(R.string.quiz_title, s.title) : a.level + " quiz");
            ((TextView) row.findViewById(R.id.history_date)).setText(dateFormat.format(new Date(a.createdAt)));
            ((TextView) row.findViewById(R.id.history_score)).setText(getString(R.string.count_of, a.score, a.total));
            history.addView(row);
        }

        List<String> legacy = new ArrayList<>();
        for (String key : done) if (!currentKeys.contains(key)) legacy.add("•  " + key);
        if (!legacy.isEmpty()) {
            v.findViewById(R.id.legacy_container).setVisibility(View.VISIBLE);
            ((TextView) v.findViewById(R.id.legacy_list)).setText(String.join("\n", legacy));
        }
    }

    private void showAbout() {
        View v = setScreen(R.layout.screen_about, "about", getString(R.string.about_title), this::showHome);
        String version = "";
        try { version = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Exception ignored) { }
        ((TextView) v.findViewById(R.id.about_version)).setText(getString(R.string.about_version, version));
    }
}
