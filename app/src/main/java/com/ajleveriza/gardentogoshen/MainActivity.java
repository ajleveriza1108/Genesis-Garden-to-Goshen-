package com.ajleveriza.gardentogoshen;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Build;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.text.Editable;
import android.text.SpannableString;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StrikethroughSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** All screens. A screen is a method that rebuilds the view; Back returns to the one before. */
public class MainActivity extends Activity {
    private static final String[] ACTIVITIES = {"read", "color", "trace", "maze", "match", "words", "verse", "quiz", "journal"};
    private static final String[] LABELS = {"Read the Story", "Color It", "Trace It", "Maze", "Match It", "Word Search", "Fill in the Verse", "Quiz", "My Journal"};
    private static final int[] COLOURS = {Ui.SUN, Ui.CORAL, Ui.SKY, Ui.LEAF, Ui.BERRY, Ui.GRAPE, Ui.SUN, Ui.SKY, Ui.LEAF};
    private static final String[] PICTURES = {"scroll", "fruit", "star", "tree", "heart", "leaf", "dove", "sun", "rainbow"};
    private static final String[] STICKERS = {"star", "heart", "dove", "rainbow", "lion", "tree"};
    private static final String COVER = "day; rainbow 50 54 46; cloud 8 54 12; cloud 92 54 12; ground; tree 10 42 14; ark 50 50 30; giraffe 86 48 15; lion 72 64 9; sheep 24 66 8; dove 74 18 7";

    private Data data;
    private SharedPreferences prefs;
    private TextToSpeech speech;
    private boolean speechReady;
    private FrameLayout root;
    private final ArrayList<Runnable> stack = new ArrayList<>();
    private boolean reflow;
    private int homeScroll;
    private ScrollView homeView;
    private int readPage;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Ui.init(this);
        data = Data.load(this);
        prefs = getSharedPreferences("progress", MODE_PRIVATE);
        speech = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            @Override public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS) return;
                speech.setLanguage(Locale.US);
                speech.setSpeechRate(.85f);
                speechReady = true;
            }
        });
        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.CREAM);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                int[] p = {in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(), in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom()};
                avoidCutout(in, p);
                v.setPadding(p[0], p[1], p[2], p[3]);
                return in;
            }
        });
        setContentView(root);
        go(this::home);
    }

    /** Keeps content clear of a camera notch (Android 9 and newer). */
    private static void avoidCutout(WindowInsets in, int[] p) {
        if (Build.VERSION.SDK_INT < 28) return;
        try {
            Object cut = WindowInsets.class.getMethod("getDisplayCutout").invoke(in);
            if (cut == null) return;
            String[] sides = {"Left", "Top", "Right", "Bottom"};
            for (int i = 0; i < 4; i++)
                p[i] = Math.max(p[i], (Integer) cut.getClass().getMethod("getSafeInset" + sides[i]).invoke(cut));
        } catch (Exception ignored) {
            // keep the ordinary insets
        }
    }

    @Override protected void onPause() {
        hush();
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (speech != null) speech.shutdown();
        super.onDestroy();
    }

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (reflow && !stack.isEmpty()) stack.get(stack.size() - 1).run();
    }

    @Override public void onBackPressed() {
        if (stack.size() > 1) back();
        else super.onBackPressed();
    }

    private void go(Runnable screen) {
        hush();
        if (homeView != null) {   // remember where the map was scrolled
            homeScroll = homeView.getScrollY();
            homeView = null;
        }
        stack.add(screen);
        screen.run();
    }

    private void back() {
        hush();
        if (stack.size() > 1) stack.remove(stack.size() - 1);
        stack.get(stack.size() - 1).run();
    }

    // ---------- speech and words ----------
    private void say(String s, int mode) {
        if (!speechReady) {
            Toast.makeText(this, "Read to me needs a text-to-speech voice on this device.", Toast.LENGTH_SHORT).show();
            return;
        }
        speech.speak(s.replace("LORD", "Lord").replace("GOD", "God"), mode, null, "s" + System.nanoTime());
    }

    private void speak(String s) { say(s, TextToSpeech.QUEUE_FLUSH); }

    private void hush() {
        if (speech != null) speech.stop();
    }

    /** Makes every word tappable: hard words are underlined and explained, the rest are read aloud. */
    private void words(TextView view, CharSequence text) {
        SpannableString s = new SpannableString(text);
        Matcher m = Pattern.compile("[A-Za-z]+(?:['’][a-z]+)?").matcher(text);
        while (m.find()) {
            final String word = m.group();
            final String[] meaning = data.glossary.get(word.toLowerCase(Locale.US));
            s.setSpan(new ClickableSpan() {
                @Override public void onClick(View v) {
                    if (meaning == null) speak(word);
                    else explain(word, meaning);
                }

                @Override public void updateDrawState(TextPaint p) {
                    if (meaning != null) {
                        p.setColor(0xFF1565A8);
                        p.setUnderlineText(true);
                    }
                }
            }, m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        view.setText(s);
        view.setMovementMethod(LinkMovementMethod.getInstance());
        view.setHighlightColor(0x55FFC94A);
    }

    private void explain(final String word, final String[] meaning) {
        speak(word);
        new AlertDialog.Builder(this)
                .setTitle(word + "  (" + meaning[0] + ")")
                .setMessage("It means: " + meaning[1] + ".")
                .setPositiveButton("OK", null)
                .setNeutralButton("Hear it again", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) { speak(word); }
                }).show();
    }

    // ---------- layout helpers ----------
    private int dp(float v) { return Ui.dp(this, v); }

    private boolean tablet() { return getResources().getConfiguration().screenWidthDp >= 600; }

    /** Header with a back button; returns the area below it. */
    private LinearLayout screen(String title, String subtitle, int accent) {
        reflow = false;
        root.removeAllViews();
        LinearLayout page = Ui.column(this);
        LinearLayout bar = Ui.row(this);
        float r = dp(26);
        android.graphics.drawable.GradientDrawable back = Ui.gradient(Ui.mix(accent, Ui.WHITE, .2f), accent, 0);
        back.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        bar.setBackground(back);
        bar.setElevation(dp(4));
        bar.setPadding(dp(10), dp(8), dp(14), dp(12));
        Button b = Ui.button(this, "‹", Ui.WHITE, v -> back());
        b.setTextSize(28);
        b.setPadding(0, 0, 0, dp(8));
        b.setContentDescription("Back");
        bar.addView(b, new LinearLayout.LayoutParams(dp(56), dp(60)));
        LinearLayout names = Ui.column(this);
        names.setPadding(dp(12), 0, 0, 0);
        names.addView(Ui.heading(this, title, 21));
        if (subtitle != null) names.addView(Ui.text(this, subtitle, 14, Ui.NAVY));
        bar.addView(names, Ui.share(this, 0));
        page.addView(bar, Ui.wide(this, 0));
        LinearLayout body = Ui.column(this);
        page.addView(body, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        root.addView(page);
        return body;
    }

    /** A scrolling column that stays a comfortable width on tablets. */
    private LinearLayout scroll(LinearLayout body) {
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        FrameLayout holder = new FrameLayout(this);
        LinearLayout col = new LinearLayout(this) {
            @Override protected void onMeasure(int wSpec, int hSpec) {
                if (MeasureSpec.getSize(wSpec) > dp(720)) wSpec = MeasureSpec.makeMeasureSpec(dp(720), MeasureSpec.EXACTLY);
                super.onMeasure(wSpec, hSpec);
            }
        };
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(6), dp(14), dp(24));
        holder.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        sv.addView(holder);
        body.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return col;
    }

    /** Picture or game above (or beside) its controls; returns the controls column. */
    private LinearLayout split(LinearLayout body, View main) {
        Split s = new Split(this);
        LinearLayout.LayoutParams m = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
        m.setMargins(dp(8), dp(8), dp(8), dp(4));
        s.addView(main, m);
        ScrollView side = new ScrollView(this);
        LinearLayout col = Ui.column(this);
        col.setPadding(dp(12), dp(4), dp(12), dp(12));
        side.addView(col);
        s.addView(side, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        body.addView(s, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return col;
    }

    private LinearLayout card(LinearLayout into, int top) {
        LinearLayout c = Ui.card(this);
        into.addView(c, Ui.wide(this, top));
        return c;
    }

    // ---------- progress ----------
    private boolean isDone(Data.Story s, String activity) { return prefs.getBoolean("done_" + s.no + "_" + activity, false); }

    private void done(Data.Story s, String activity) { prefs.edit().putBoolean("done_" + s.no + "_" + activity, true).apply(); }

    private int count(Data.Story s) {
        int n = 0;
        for (String a : ACTIVITIES) if (isDone(s, a)) n++;
        return n;
    }

    private void celebrate(Data.Story s, String activity) {
        done(s, activity);
        LinearLayout box = Ui.column(this);
        box.setPadding(dp(20), dp(20), dp(20), dp(8));
        box.addView(ArtView.icon(this, "star"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(110)));
        TextView t = Ui.heading(this, "Well done!", 26);
        t.setGravity(Gravity.CENTER);
        box.addView(t, Ui.wide(this, 8));
        new AlertDialog.Builder(this).setView(box)
                .setPositiveButton("More activities", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) { back(); }
                })
                .setNegativeButton("Stay here", null).show();
    }

    // ---------- home ----------
    private void home() {
        reflow = true;
        if (homeView != null) homeScroll = homeView.getScrollY();
        root.removeAllViews();
        final ScrollView sv = new ScrollView(this);
        LinearLayout col = Ui.column(this);
        col.setPadding(dp(12), dp(10), dp(12), dp(24));
        LinearLayout hero = card(col, 0);
        hero.setBackground(Ui.gradient(0xFFFFFFFF, 0xFFDDF1FF, dp(26)));
        String banner = Data.picture(this, "cover", 1200) != null ? "cover" : "1.1-6";
        ArtView cover = ArtView.scene(this, COVER, banner, 1200);
        int artHeight = dp(tablet() ? 300 : 210);
        hero.addView(cover, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, artHeight));
        TextView name = Ui.heading(this, "Genesis: Garden to Goshen", tablet() ? 34 : 27);
        name.setGravity(Gravity.CENTER);
        hero.addView(name, Ui.wide(this, 10));
        TextView sub = Ui.text(this, "Walk through Genesis, one story at a time.", 15, Ui.SOFT);
        sub.setGravity(Gravity.CENTER);
        hero.addView(sub, Ui.wide(this, 2));
        LinearLayout buttons = Ui.row(this);
        buttons.addView(Ui.button(this, "My Journal", Ui.SUN, v -> go(this::journalBook)), Ui.share(this, 4));
        buttons.addView(Ui.button(this, "About", Ui.SKY, v -> go(this::about)), Ui.share(this, 4));
        col.addView(buttons, Ui.wide(this, 8));

        float[] progress = new float[JourneyView.OPEN];
        int[] total = new int[JourneyView.OPEN], complete = new int[JourneyView.OPEN];
        for (Data.Story s : data.stories) {
            total[s.stop()]++;
            if (count(s) == ACTIVITIES.length) complete[s.stop()]++;
        }
        for (int i = 0; i < progress.length; i++) progress[i] = total[i] == 0 ? 0 : complete[i] / (float) total[i];
        col.addView(new JourneyView(this, progress, n -> {
            if (n >= JourneyView.OPEN) {
                Toast.makeText(this, JourneyView.NAMES[n] + " is coming soon.", Toast.LENGTH_SHORT).show();
                return;
            }
            go(() -> stop(n));
        }), Ui.wide(this, 8));
        sv.addView(col);
        root.addView(sv);
        homeView = sv;
        sv.post(new Runnable() {
            @Override public void run() { sv.scrollTo(0, homeScroll); }
        });
    }

    private void about() {
        LinearLayout col = scroll(screen("About", null, Ui.SKY));
        LinearLayout c = card(col, 8);
        c.addView(Ui.heading(this, "Genesis: Garden to Goshen", 20));
        c.addView(Ui.text(this, "Test version 0.2.1: Beginnings (Genesis 1–11).\n\n"
                + "Scripture: King James Version.\n\n"
                + "Story words are written simply for children. Always read the Bible passage too.\n\n"
                + "Fonts: Baloo 2 and Nunito (SIL Open Font License).\n\n"
                + "No ads. No internet permission. Progress and drawings stay on this device.", 16, Ui.NAVY), Ui.wide(this, 8));
    }

    // ---------- stop and story ----------
    private void stop(final int stop) {
        LinearLayout col = scroll(screen(JourneyView.NAMES[stop], "Stop " + (stop + 1) + " of 24", JourneyView.colour(stop)));
        reflow = true;
        for (final Data.Story s : data.stories) {
            if (s.stop() != stop) continue;
            LinearLayout c = card(col, 12);
            c.setOrientation(LinearLayout.HORIZONTAL);
            c.setGravity(Gravity.CENTER_VERTICAL);
            c.setPadding(dp(10), dp(10), dp(12), dp(10));
            int face = face(s);
            c.addView(ArtView.scene(this, s.pages[face].art, s.no + "-" + (face + 1), 300), new LinearLayout.LayoutParams(dp(tablet() ? 160 : 104), dp(tablet() ? 120 : 78)));
            LinearLayout t = Ui.column(this);
            t.setPadding(dp(12), 0, 0, 0);
            t.addView(Ui.heading(this, s.title, 18));
            t.addView(Ui.text(this, "Genesis " + s.ref + (s.age.isEmpty() ? "" : "  •  ages " + s.age), 13, Ui.SOFT));
            t.addView(Ui.text(this, count(s) + " of " + ACTIVITIES.length + " done", 13, count(s) == ACTIVITIES.length ? 0xFF2F7D46 : Ui.SOFT));
            c.addView(t, Ui.share(this, 0));
            c.setClickable(true);
            c.setFocusable(true);
            c.setOnClickListener(v -> go(() -> hub(s)));
        }
    }

    private int busiest(Data.Story s) {
        int best = 0;
        for (int i = 1; i < s.pages.length; i++)
            if (s.pages[i].art.split(";").length > s.pages[best].art.split(";").length) best = i;
        return best;
    }

    /** The page shown for a story: the busiest one, or any page that already has a painted picture. */
    private int face(Data.Story s) {
        int best = busiest(s);
        if (Data.picture(this, s.no + "-" + (best + 1), 300) != null) return best;
        for (int i = 0; i < s.pages.length; i++)
            if (Data.picture(this, s.no + "-" + (i + 1), 300) != null) return i;
        return best;
    }

    private void hub(final Data.Story s) {
        LinearLayout col = scroll(screen(s.title, "Genesis " + s.ref + (s.age.isEmpty() ? "" : "  •  ages " + s.age), JourneyView.colour(s.stop())));
        reflow = true;
        int cover = face(s);
        col.addView(ArtView.scene(this, s.pages[cover].art, s.no + "-" + (cover + 1), 1200), Ui.wide(this, 8));
        LinearLayout lesson = card(col, 12);
        lesson.addView(Ui.text(this, "The lesson", 13, Ui.SOFT));
        TextView t = Ui.heading(this, s.lesson, 20);
        words(t, s.lesson);
        lesson.addView(t);
        LinearLayout grid = null;
        int across = tablet() ? 3 : 2;
        for (int i = 0; i < ACTIVITIES.length; i++) {
            if (i % across == 0) {
                grid = Ui.row(this);
                col.addView(grid, Ui.wide(this, i == 0 ? 10 : 0));
            }
            final String key = ACTIVITIES[i];
            LinearLayout tile = Ui.column(this);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(Ui.raised(this, COLOURS[i]));
            tile.setPadding(dp(8), dp(10), dp(8), dp(14));
            tile.addView(ArtView.icon(this, PICTURES[i]), new LinearLayout.LayoutParams(dp(54), dp(54)));
            TextView label = Ui.heading(this, LABELS[i] + (isDone(s, key) ? "  ✓" : ""), 16);
            label.setGravity(Gravity.CENTER);
            tile.addView(label, Ui.wide(this, 4));
            tile.setClickable(true);
            tile.setFocusable(true);
            tile.setOnClickListener(v -> open(s, key));
            grid.addView(tile, Ui.share(this, 4));
        }
        for (int i = ACTIVITIES.length; i % across != 0; i++) grid.addView(new View(this), Ui.share(this, 4));
        col.addView(Ui.button(this, "Read it in the Bible (KJV)", Ui.WHITE, v -> go(() -> bible(s))), Ui.wide(this, 10));
    }

    private void open(Data.Story s, String key) {
        switch (key) {
            case "read": readPage = 0; go(() -> read(s)); break;
            case "color": go(() -> color(s)); break;
            case "trace": go(() -> trace(s)); break;
            case "maze": go(() -> maze(s)); break;
            case "match": go(() -> match(s)); break;
            case "words": go(() -> wordSearch(s)); break;
            case "verse": go(() -> verse(s)); break;
            case "quiz": go(() -> quiz(s)); break;
            default: go(() -> journal(s));
        }
    }

    private void read(final Data.Story s) {
        final boolean end = readPage >= s.pages.length;
        final int shown = end ? busiest(s) : readPage;
        LinearLayout body = screen(s.title, end ? "The lesson" : "Page " + (readPage + 1) + " of " + s.pages.length, JourneyView.colour(s.stop()));
        LinearLayout side = split(body, ArtView.scene(this, s.pages[shown].art, s.no + "-" + (shown + 1), 1600));
        final String text = end ? s.lesson + "\n\n“" + s.kjv + "”\n" + s.vref + " (KJV)" : s.pages[readPage].text;
        TextView t = Ui.text(this, "", tablet() ? 24 : 19, Ui.NAVY);
        words(t, text);
        card(side, 0).addView(t);
        LinearLayout nav = Ui.row(this);
        Button prev = Ui.button(this, "Back", Ui.WHITE, v -> {
            if (readPage == 0) back();
            else { readPage--; hush(); read(s); }
        });
        Button hear = Ui.button(this, "Read to me", Ui.SUN, v -> speak(text));
        Button next = Ui.button(this, end ? "Finish" : "Next", Ui.LEAF, v -> {
            if (end) back();
            else { readPage++; hush(); read(s); }
        });
        for (Button b : new Button[]{prev, hear, next}) b.setTextSize(16);
        nav.addView(prev, Ui.share(this, 3));
        nav.addView(hear, Ui.share(this, 3));
        nav.addView(next, Ui.share(this, 3));
        side.addView(nav, Ui.wide(this, 8));
        if (end) done(s, "read");
    }

    private void bible(final Data.Story s) {
        LinearLayout col = scroll(screen("Genesis " + s.ref, "King James Version", JourneyView.colour(s.stop())));
        LinearLayout row = Ui.row(this);
        row.addView(Ui.button(this, "Read to me", Ui.SUN, v -> {
            int mode = TextToSpeech.QUEUE_FLUSH;
            for (String[] verse : s.passage) {
                say(verse[1], mode);
                if (!speechReady) break;
                mode = TextToSpeech.QUEUE_ADD;
            }
        }), Ui.share(this, 4));
        row.addView(Ui.button(this, "Stop", Ui.WHITE, v -> hush()), Ui.share(this, 4));
        col.addView(row, Ui.wide(this, 6));
        LinearLayout c = card(col, 6);
        for (String[] verse : s.passage) {
            SpannableStringBuilder b = new SpannableStringBuilder(verse[0] + "  " + verse[1]);
            b.setSpan(new ForegroundColorSpan(Ui.GOLD), 0, verse[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, verse[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            TextView t = Ui.text(this, "", 18, Ui.NAVY);
            words(t, b);
            c.addView(t, Ui.wide(this, 8));
        }
    }

    // ---------- activities ----------
    private void color(final Data.Story s) {
        final int[] at = {busiest(s)};
        LinearLayout body = screen("Color It", s.title, Ui.CORAL);
        final ColorView view = new ColorView(this, s.pages[at[0]].art, () -> {});
        final LinearLayout side = split(body, view);
        final int[] palette = {0xFFE5484D, 0xFFFF9D42, 0xFFFFD84D, 0xFF5BBF6A, 0xFF2F7D46, 0xFF7FC4F5, 0xFF3E6FC9, 0xFF8B6FD6, 0xFFFF86A8, 0xFF8A5226, 0xFFF0C091, 0xFFFFFFFF};
        final String[] names = {"Red", "Orange", "Yellow", "Green", "Dark green", "Light blue", "Blue", "Purple", "Pink", "Brown", "Peach", "White eraser"};
        final View[] swatches = new View[palette.length];
        final Runnable mark = () -> {
            for (int i = 0; i < palette.length; i++) {
                android.graphics.drawable.GradientDrawable d = Ui.round(palette[i], dp(24));
                boolean on = view.colour == palette[i];
                d.setStroke(dp(on ? 5 : 2), on ? Ui.NAVY : 0xFFC9C2B0);
                swatches[i].setBackground(d);
            }
        };
        LinearLayout row = null;
        for (int i = 0; i < palette.length; i++) {
            if (i % 6 == 0) {
                row = Ui.row(this);
                side.addView(row, Ui.wide(this, 4));
            }
            final int colour = palette[i];
            View v = new View(this);
            v.setContentDescription(names[i]);
            v.setOnClickListener(x -> { view.colour = colour; mark.run(); });
            swatches[i] = v;
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
            p.setMargins(dp(3), 0, dp(3), 0);
            row.addView(v, p);
        }
        mark.run();
        LinearLayout tools = Ui.row(this);
        tools.addView(Ui.button(this, "Undo", Ui.WHITE, v -> view.undo()), Ui.share(this, 3));
        tools.addView(Ui.button(this, "Clear", Ui.WHITE, v -> view.clear(s.pages[at[0]].art)), Ui.share(this, 3));
        side.addView(tools, Ui.wide(this, 6));
        LinearLayout more = Ui.row(this);
        more.addView(Ui.button(this, "Next picture", Ui.SKY, v -> {
            at[0] = (at[0] + 1) % s.pages.length;
            view.load(s.pages[at[0]].art);
        }), Ui.share(this, 3));
        more.addView(Ui.button(this, "I'm done", Ui.LEAF, v -> celebrate(s, "color")), Ui.share(this, 3));
        side.addView(more, Ui.wide(this, 0));
    }

    private void trace(final Data.Story s) {
        LinearLayout body = screen("Trace It", s.title, Ui.SKY);
        final TextView score = Ui.heading(this, "Traced 0%", 22);
        score.setGravity(Gravity.CENTER);
        final boolean[] cheered = {false};
        final TraceView view = new TraceView(this, s.trace, percent -> {
            score.setText("Traced " + percent + "%");
            if (percent >= 85 && !cheered[0]) {
                cheered[0] = true;
                celebrate(s, "trace");
            }
        });
        LinearLayout side = split(body, view);
        side.addView(Ui.text(this, "Trace the dotted lines with your finger.", 16, Ui.NAVY));
        side.addView(score, Ui.wide(this, 6));
        side.addView(Ui.button(this, "Start again", Ui.WHITE, v -> { cheered[0] = false; view.clear(); }), Ui.wide(this, 8));
    }

    private void maze(final Data.Story s) {
        LinearLayout body = screen("Maze", s.title, Ui.LEAF);
        final MazeView view = new MazeView(this, s.maze[0], s.maze[1], System.nanoTime(), () -> celebrate(s, "maze"));
        LinearLayout side = split(body, view);
        side.addView(Ui.text(this, "Drag the " + s.maze[0] + " to the " + s.maze[1] + ".", 18, Ui.NAVY));
        side.addView(Ui.button(this, "New maze", Ui.SUN, v -> view.reset(System.nanoTime())), Ui.wide(this, 8));
    }

    private void match(final Data.Story s) {
        LinearLayout col = scroll(screen("Match It", s.title, Ui.BERRY));
        col.addView(Ui.text(this, "Tap a word, then tap its picture.", 17, Ui.NAVY), Ui.wide(this, 4));
        final List<Integer> order = new ArrayList<>();
        for (int i = 0; i < s.match.length; i++) order.add(i);
        Collections.shuffle(order);
        if (order.get(0) == 0 && order.size() > 1) Collections.swap(order, 0, 1);
        final Button[] left = new Button[s.match.length];
        final int[] chosen = {-1}, right = {0};
        for (int i = 0; i < s.match.length; i++) {
            final int word = i, picture = order.get(i);
            LinearLayout row = Ui.row(this);
            final Button b = Ui.button(this, s.match[i][0], Ui.WHITE, null);
            b.setTextSize(16);
            left[i] = b;
            b.setOnClickListener(v -> {
                if (chosen[0] >= 0 && left[chosen[0]].isEnabled()) Ui.paint(left[chosen[0]], this, Ui.WHITE);
                chosen[0] = word;
                Ui.paint(b, this, Ui.SUN);
                speak(s.match[word][0]);
            });
            final LinearLayout tile = Ui.column(this);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(Ui.raised(this, 0xFFDDF1FF));
            tile.setPadding(dp(6), dp(6), dp(6), dp(11));
            tile.addView(ArtView.icon(this, s.match[picture][1]), new LinearLayout.LayoutParams(dp(64), dp(64)));
            tile.setContentDescription("Picture: " + s.match[picture][1]);
            tile.setClickable(true);
            tile.setFocusable(true);
            tile.setOnClickListener(v -> {
                if (chosen[0] < 0 || !v.isEnabled()) return;
                if (chosen[0] == picture) {
                    left[picture].setEnabled(false);
                    v.setEnabled(false);
                    Ui.paint(left[picture], this, Ui.LEAF);
                    left[picture].setText(s.match[picture][0] + "  ✓");
                    v.setBackground(Ui.raised(this, Ui.LEAF));
                    v.setPadding(dp(6), dp(6), dp(6), dp(11));
                    chosen[0] = -1;
                    if (++right[0] == s.match.length) celebrate(s, "match");
                } else {
                    Toast.makeText(this, "Not that one. Try again!", Toast.LENGTH_SHORT).show();
                }
            });
            LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 3);
            a.rightMargin = dp(18);
            row.addView(b, a);
            row.addView(tile, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2));
            col.addView(row, Ui.wide(this, 8));
        }
    }

    private void wordSearch(final Data.Story s) {
        LinearLayout body = screen("Word Search", s.title, Ui.GRAPE);
        final boolean[] found = new boolean[s.words.length];
        final int[] count = {0};
        final TextView list = Ui.heading(this, "", 16);
        final Runnable show = () -> {
            SpannableStringBuilder b = new SpannableStringBuilder();
            for (int i = 0; i < s.words.length; i++) {
                int from = b.length();
                b.append(s.words[i]);
                if (found[i]) {
                    b.setSpan(new StrikethroughSpan(), from, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    b.setSpan(new ForegroundColorSpan(0xFF2F7D46), from, b.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                b.append("     ");
            }
            list.setText(b);
        };
        show.run();
        WordGridView view = new WordGridView(this, s.words, s.no.hashCode(), word -> {
            found[word] = true;
            show.run();
            speak(s.words[word].toLowerCase(Locale.US));
            if (++count[0] == s.words.length) celebrate(s, "words");
        });
        LinearLayout side = split(body, view);
        side.addView(Ui.text(this, "Drag across a word, or tap its first and last letters.", 14, Ui.SOFT));
        side.addView(list, Ui.wide(this, 6));
    }

    private void verse(final Data.Story s) {
        LinearLayout col = scroll(screen("Fill in the Verse", s.title, Ui.SUN));
        final Matcher m = Pattern.compile("\\b" + Pattern.quote(s.blank) + "\\b").matcher(s.kjv);
        m.find();
        final String gap = s.kjv.substring(0, m.start()) + "______" + s.kjv.substring(m.end());
        LinearLayout c = card(col, 8);
        final TextView t = Ui.text(this, "", 22, Ui.NAVY);
        words(t, gap);
        c.addView(t);
        c.addView(Ui.text(this, s.vref + " (KJV)", 14, Ui.SOFT), Ui.wide(this, 8));
        List<String> options = new ArrayList<>();
        Collections.addAll(options, s.choices);
        Collections.shuffle(options);
        final Button hear = Ui.button(this, "Hear the verse", Ui.WHITE, v -> speak(s.kjv));
        for (final String option : options) {
            final Button b = Ui.button(this, option, Ui.SKY, null);
            b.setOnClickListener(v -> {
                if (option.equals(s.blank)) {
                    words(t, s.kjv);
                    Ui.paint(b, this, Ui.LEAF);
                    hear.setVisibility(View.VISIBLE);
                    celebrate(s, "verse");
                } else {
                    Ui.paint(b, this, Ui.CORAL);
                    Toast.makeText(this, "Try again!", Toast.LENGTH_SHORT).show();
                }
            });
            col.addView(b, Ui.wide(this, 10));
        }
        hear.setVisibility(View.GONE);
        col.addView(hear, Ui.wide(this, 16));
    }

    private void quiz(final Data.Story s) {
        final LinearLayout col = scroll(screen("Quiz", s.title, Ui.SKY));
        question(s, col, 0, 0);
    }

    private void question(final Data.Story s, final LinearLayout col, final int at, final int score) {
        col.removeAllViews();
        hush();
        if (at >= s.quiz.length) {
            LinearLayout c = card(col, 12);
            c.addView(ArtView.icon(this, "star"), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(120)));
            TextView t = Ui.heading(this, score + " of " + s.quiz.length + " right on the first try", 22);
            t.setGravity(Gravity.CENTER);
            c.addView(t, Ui.wide(this, 8));
            done(s, "quiz");
            col.addView(Ui.button(this, "Play again", Ui.SUN, v -> question(s, col, 0, 0)), Ui.wide(this, 12));
            col.addView(Ui.button(this, "More activities", Ui.LEAF, v -> back()), Ui.wide(this, 8));
            return;
        }
        final Data.Question q = s.quiz[at];
        LinearLayout c = card(col, 8);
        c.addView(Ui.text(this, "Question " + (at + 1) + " of " + s.quiz.length, 13, Ui.SOFT));
        TextView t = Ui.heading(this, q.q, 22);
        words(t, q.q);
        c.addView(t, Ui.wide(this, 4));
        final Button aloud = Ui.button(this, "Read to me", Ui.WHITE, null);
        col.addView(aloud, Ui.wide(this, 8));
        final List<String> options = new ArrayList<>();
        Collections.addAll(options, q.answers);
        Collections.shuffle(options);
        // read the choices in the order shown, so the voice never gives the answer away
        aloud.setOnClickListener(v -> speak(q.q + ". " + options.get(0) + ". " + options.get(1) + ". Or, " + options.get(2) + "."));
        final boolean[] missed = {false}, solved = {false};
        final TextView feedback = Ui.heading(this, "", 18);
        final Button next = Ui.button(this, "Next", Ui.LEAF, null);
        for (final String option : options) {
            final Button b = Ui.button(this, option, Ui.SKY, null);
            b.setOnClickListener(v -> {
                if (solved[0]) return;
                if (option.equals(q.answers[0])) {
                    solved[0] = true;
                    Ui.paint(b, this, Ui.LEAF);
                    feedback.setText("Yes! See Genesis " + q.ref + ".");
                    next.setVisibility(View.VISIBLE);
                } else {
                    missed[0] = true;
                    Ui.paint(b, this, Ui.CORAL);
                    feedback.setText("Try again.");
                }
            });
            col.addView(b, Ui.wide(this, 10));
        }
        col.addView(feedback, Ui.wide(this, 12));
        next.setVisibility(View.GONE);
        next.setOnClickListener(v -> question(s, col, at + 1, score + (missed[0] ? 0 : 1)));
        col.addView(next, Ui.wide(this, 8));
    }

    // ---------- journal ----------
    private File drawing(Data.Story s) { return new File(getFilesDir(), "journal_" + s.no + ".png"); }

    private void journal(final Data.Story s) {
        LinearLayout col = scroll(screen("My Journal", s.title, Ui.LEAF));
        col.setFocusableInTouchMode(true);   // keeps the keyboard closed until the child taps the box
        col.requestFocus();
        final String[] sticker = {prefs.getString("j_" + s.no + "_sticker", "star")};
        final String savedText = prefs.getString("j_" + s.no + "_text", "");

        LinearLayout a = card(col, 8);
        a.addView(Ui.heading(this, "Choose a sticker", 17));
        LinearLayout row = Ui.row(this);
        final LinearLayout[] holders = new LinearLayout[STICKERS.length];
        final Runnable ring = () -> {
            for (int i = 0; i < STICKERS.length; i++) {
                boolean on = STICKERS[i].equals(sticker[0]);
                holders[i].setBackground(Ui.round(on ? 0xFFFFE9A8 : 0xFFF2F4FA, dp(14)));
            }
        };
        for (int i = 0; i < STICKERS.length; i++) {
            final String name = STICKERS[i];
            LinearLayout h = Ui.column(this);
            h.setPadding(dp(4), dp(4), dp(4), dp(4));
            h.addView(ArtView.icon(this, name), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(46)));
            h.setContentDescription(name + " sticker");
            h.setOnClickListener(v -> { sticker[0] = name; ring.run(); });
            holders[i] = h;
            row.addView(h, Ui.share(this, 2));
        }
        ring.run();
        a.addView(row, Ui.wide(this, 6));

        LinearLayout v = card(col, 10);
        v.addView(Ui.text(this, "My memory verse", 13, Ui.SOFT));
        TextView verse = Ui.text(this, "", 18, Ui.NAVY);
        words(verse, s.kjv);
        v.addView(verse);
        v.addView(Ui.text(this, s.vref + " (KJV)", 13, Ui.SOFT));

        LinearLayout d = card(col, 10);
        d.addView(Ui.heading(this, "My drawing", 17));
        Bitmap earlier = drawing(s).exists() ? BitmapFactory.decodeFile(drawing(s).getPath()) : null;
        final DrawPadView pad = new DrawPadView(this, earlier);
        pad.setBackground(Ui.round(0xFFC9D2F0, dp(8)));
        d.addView(pad, Ui.wide(this, 6));
        LinearLayout inks = Ui.row(this);
        int[] colours = {0xFF1F2A56, 0xFFE5484D, 0xFFFF9D42, 0xFFFFD84D, 0xFF5BBF6A, 0xFF4FB3E8, 0xFF8B6FD6, 0xFF8A5226};
        String[] inkNames = {"Dark blue", "Red", "Orange", "Yellow", "Green", "Blue", "Purple", "Brown"};
        for (int i = 0; i < colours.length; i++) {
            final int colour = colours[i];
            View dot = new View(this);
            dot.setBackground(Ui.round(colour, dp(22)));
            dot.setContentDescription(inkNames[i]);
            dot.setOnClickListener(x -> pad.colour = colour);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(44), 1);
            p.setMargins(dp(3), 0, dp(3), 0);
            inks.addView(dot, p);
        }
        d.addView(inks, Ui.wide(this, 8));
        d.addView(Ui.button(this, "Clear drawing", Ui.WHITE, x -> pad.clear()), Ui.wide(this, 8));

        LinearLayout w = card(col, 10);
        w.addView(Ui.heading(this, "What I learned", 17));
        final EditText own = new EditText(this);
        own.setHint("Tap a sentence above, or write your own");
        own.setTypeface(Ui.body);
        own.setTextColor(Ui.NAVY);
        own.setText(savedText);
        for (final String sentence : s.learned) {
            Button b = Ui.button(this, sentence, 0xFFDDF1FF, x -> own.setText(sentence));
            b.setTextSize(15);
            w.addView(b, Ui.wide(this, 6));
        }
        w.addView(own, Ui.wide(this, 8));

        col.addView(Ui.button(this, "Save to my journal", Ui.SUN, x -> {
            Editable text = own.getText();
            if (pad.changed()) {
                try (FileOutputStream out = new FileOutputStream(drawing(s))) {
                    pad.snapshot().compress(Bitmap.CompressFormat.PNG, 100, out);
                } catch (IOException e) {
                    Toast.makeText(this, "The drawing could not be saved.", Toast.LENGTH_LONG).show();
                    return;
                }
            }
            prefs.edit().putString("j_" + s.no + "_sticker", sticker[0]).putString("j_" + s.no + "_text", text.toString().trim()).apply();
            done(s, "journal");
            Toast.makeText(this, "Saved in your journal.", Toast.LENGTH_SHORT).show();
            back();
        }), Ui.wide(this, 12));
    }

    private void journalBook() {
        LinearLayout col = scroll(screen("My Journal", "My walk through Genesis", Ui.SUN));
        boolean any = false;
        for (final Data.Story s : data.stories) {
            if (!isDone(s, "journal")) continue;
            any = true;
            LinearLayout c = card(col, 12);
            LinearLayout top = Ui.row(this);
            top.addView(ArtView.icon(this, prefs.getString("j_" + s.no + "_sticker", "star")), new LinearLayout.LayoutParams(dp(52), dp(52)));
            LinearLayout names = Ui.column(this);
            names.setPadding(dp(10), 0, 0, 0);
            names.addView(Ui.heading(this, s.title, 18));
            names.addView(Ui.text(this, "Genesis " + s.ref, 13, Ui.SOFT));
            top.addView(names, Ui.share(this, 0));
            c.addView(top);
            if (drawing(s).exists()) {
                ImageView image = new ImageView(this);
                image.setImageBitmap(BitmapFactory.decodeFile(drawing(s).getPath()));
                image.setAdjustViewBounds(true);
                image.setContentDescription("My drawing");
                c.addView(image, Ui.wide(this, 8));
            }
            String text = prefs.getString("j_" + s.no + "_text", "");
            if (!text.isEmpty()) c.addView(Ui.heading(this, text, 17), Ui.wide(this, 8));
            c.setOnClickListener(v -> go(() -> journal(s)));
        }
        if (!any) card(col, 12).addView(Ui.text(this, "Your journal is empty. Open a story and tap My Journal to add your first page.", 17, Ui.NAVY));
    }
}
