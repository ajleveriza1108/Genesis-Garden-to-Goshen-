package com.ajleveriza.gardentogoshen;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** All screens. A screen is a method that rebuilds the view; Back returns to the one before. */
public class MainActivity extends Activity {
    private static final String[] ACTIVITIES = {"read", "color", "felt", "trace", "maze", "match", "jigsaw", "words", "order", "verse", "scramble", "quiz", "journal"};
    private static final String[] LABELS = {"Read the Story", "Color It", "Felt Board", "Trace It", "Maze", "Match It", "Jigsaw", "Word Search", "Story Order", "Fill in the Verse", "Verse Scramble", "Quiz", "My Journal"};
    private static final int[] COLOURS = {Ui.SUN, Ui.CORAL, Ui.LEAF, Ui.SKY, Ui.LEAF, Ui.BERRY, Ui.CORAL, Ui.GRAPE, Ui.SKY, Ui.SUN, Ui.BERRY, Ui.SKY, Ui.LEAF};
    private static final String[] PICTURES = {"scroll", "fruit", "man", "star", "tree", "heart", "ark", "leaf", "ladder", "dove", "bird", "sun", "rainbow"};
    private static final String[] STICKERS = {"star", "heart", "dove", "rainbow", "lion", "tree", "sun", "moon", "cloud", "ark", "sheep", "camel", "fish", "bird", "altar", "tent", "coat", "grapes", "coin", "pearl", "lamp", "goat", "boat", "crown"};
    private static final String COVER = "day; rainbow 50 54 46; cloud 8 54 12; cloud 92 54 12; ground; tree 10 42 14; ark 50 50 30; giraffe 86 48 15; lion 72 64 9; sheep 24 66 8; dove 74 18 7";
    private static final String COVER_EXODUS = "desert; sun 86 13 8; mountain 70 46 56; bush 42 62 13; fire 42 56 8; man 17 58 15 brown; sheep 74 72 8; sheep 88 76 7";
    private static final String COVER_PARABLES = "day; sun 87 11 7; cloud 20 11 12; hill 76 62 46; ground; path; wheat 9 55 11; wheat 21 57 10; house 52 44 14; rock 52 61 16; sheep 72 63 8; lamp 34 62 6; chest 89 61 8";
    /** The words of Jesus are printed in red. */
    private static final int JESUS = 0xFFC3121D;

    private Data data;
    private SharedPreferences prefs;
    private FrameLayout root;
    private final ArrayList<Runnable> stack = new ArrayList<>();
    private boolean reflow;
    private final int[] tabScroll = new int[4];
    private int tabShown;
    private ScrollView tabView;
    private final Random random = new Random();
    private int readPage;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        Ui.init(this);
        data = Data.load(this);
        prefs = getSharedPreferences("progress", MODE_PRIVATE);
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

    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (reflow && !stack.isEmpty()) stack.get(stack.size() - 1).run();
    }

    @Override public void onBackPressed() {
        if (stack.size() > 1) back();
        else super.onBackPressed();
    }

    private void go(Runnable screen) {
        saveScroll();
        stack.add(screen);
        screen.run();
    }

    private void back() {
        saveScroll();
        if (stack.size() > 1) stack.remove(stack.size() - 1);
        stack.get(stack.size() - 1).run();
    }

    // ---------- hard words ----------
    /** Underlines the hard words. Tapping one shows how to say it and what it means, so the child can read it. */
    private void words(TextView view, CharSequence text, int shelf) {
        SpannableString s = new SpannableString(text);
        Matcher m = Pattern.compile("[A-Za-z]+(?:['’][a-z]+)?").matcher(text);
        while (m.find()) {
            final String word = m.group();
            final String[] meaning = data.words(shelf).get(word.toLowerCase(Locale.US));
            if (meaning == null) continue;
            final boolean red = s.getSpans(m.start(), m.end(), ForegroundColorSpan.class).length > 0
                    && s.getSpans(m.start(), m.end(), ForegroundColorSpan.class)[0].getForegroundColor() == JESUS;
            s.setSpan(new ClickableSpan() {
                @Override public void onClick(View v) { explain(word, meaning); }

                @Override public void updateDrawState(TextPaint p) {
                    p.setColor(red ? JESUS : 0xFF1565A8);
                    p.setUnderlineText(true);
                }
            }, m.start(), m.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        view.setText(s);
        view.setMovementMethod(LinkMovementMethod.getInstance());
        view.setHighlightColor(0x55FFC94A);
    }

    private void explain(final String word, final String[] meaning) {
        new AlertDialog.Builder(this)
                .setTitle(word)
                .setMessage("Say it: " + meaning[0] + "\n\nIt means: " + meaning[1] + ".")
                .setPositiveButton("OK", null)
                .show();
    }

    /** The text with the characters from..to in red. */
    private static SpannableStringBuilder red(CharSequence text, int from, int to) {
        SpannableStringBuilder b = new SpannableStringBuilder(text);
        if (to > from) b.setSpan(new ForegroundColorSpan(JESUS), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return b;
    }

    /** A whole verse, red when Jesus is the one speaking. */
    private static CharSequence said(String verse, boolean jesus) {
        return jesus ? red(verse, 0, verse.length()) : verse;
    }

    /** “verse” then its reference; only the quoted words turn red. */
    private static SpannableStringBuilder quoted(String before, String verse, boolean jesus, String after) {
        String all = before + "“" + verse + "”" + after;
        int from = before.length() + 1;
        return red(all, from, jesus ? from + verse.length() : from);
    }

    // ---------- the three books ----------
    /** A book's number never changes, so saved progress stays with it; ORDER is how the buttons are shown. */
    private static final String[] BOOKS = {"Genesis", "Parables of Jesus", "Exodus"};
    private static final int[] ORDER = {0, 2, 1};
    private static final String[][] PARTS = {{"Beginnings", "Abraham", "Jacob", "Joseph"},
            {"Seeds and Treasure", "Lost and Found", "Love and Mercy", "Prayer", "Wise Living", "God Invites", "Be Ready", "Older Children"},
            {"Moses Is Called", "The Plagues", "Out of Egypt", "In the Wilderness", "At Mount Sinai", "God's House"}};
    private static final String[][] PART_LINES = {{"Creation to Babel", "God's promise", "God is with you", "God meant it for good"},
            {"God's kingdom grows", "God looks for us", "Be kind and forgive", "Come to God humbly", "Choose what is right", "Come to the feast", "Watch for Jesus", "Ages 10 to 15"},
            {"Exodus 1 to 6", "Exodus 6 to 11", "Exodus 12 to 15", "Exodus 15 to 18", "Exodus 19 to 24", "Exodus 25 to 40"}};
    private static final String[][] PART_ICONS = {{"rainbow", "tent", "sheep", "manycoat"},
            {"chest", "sheep", "heart", "temple", "house", "table", "lamp", "scroll"},
            {"baby", "snake", "door", "well", "mountain", "lamp"}};
    private static final int[][] PART_STOPS = {{0, 6, 14, 18, 24}, {24, 25, 26, 27, 28, 29, 30, 31, 32}, {32, 36, 38, 40, 42, 44, 47}};

    private int book() { return prefs.getInt("book", 0); }

    private static String lastKey(int shelf) { return shelf == 0 ? "last" : shelf == 1 ? "last_parables" : "last_exodus"; }

    private List<Data.Story> shelf(int shelf) {
        List<Data.Story> list = new ArrayList<>();
        for (Data.Story s : data.stories) if (s.book() == shelf) list.add(s);
        return list;
    }

    /** Two buttons that choose which book is showing. key is the setting that remembers the choice. */
    private void bookSwitch(LinearLayout col, final String key) {
        LinearLayout row = null;
        final int on = prefs.getInt(key, 0);
        int across = windowWidth() < 360 ? 2 : 3;
        int index = 0;
        for (final int pick : ORDER) {
            if (index++ % across == 0) {
                row = Ui.row(this);
                col.addView(row, Ui.wide(this, 6));
            }
            Button b = Ui.button(this, BOOKS[pick], on == pick ? Ui.SUN : Ui.WHITE, v -> {
                if (prefs.getInt(key, 0) == pick) return;
                prefs.edit().putInt(key, pick).apply();
                quarter = -1;
                tabView = null;
                java.util.Arrays.fill(tabScroll, 0);
                again();
            });
            b.setTextSize(15);
            b.setSelected(on == pick);
            b.setPadding(dp(6), dp(8), dp(6), dp(10));
            row.addView(b, Ui.share(this, 3));
        }
        while (index++ % across != 0) row.addView(new View(this), Ui.share(this, 3));
    }

    // ---------- layout helpers ----------
    private int dp(float v) { return Ui.dp(this, v); }

    private int windowWidth() { return getResources().getConfiguration().screenWidthDp; }
    private int windowHeight() { return getResources().getConfiguration().screenHeightDp; }
    private boolean tablet() { return windowWidth() >= 600; }
    private boolean navRail() { return Adaptive.rail(windowWidth(), windowHeight()); }
    private int tabWidth() { return Adaptive.contentWidth(Math.max(0, windowWidth() - (navRail() ? 88 : 0))) - 24; }
    private int gridColumns(int max) { return Adaptive.columns(tabWidth(), max); }

    /** Keep readable text from stretching across an entire tablet or desktop. */
    private LinearLayout cappedColumn(int maxDp) {
        return new LinearLayout(this) {
            @Override protected void onMeasure(int wSpec, int hSpec) {
                if (MeasureSpec.getSize(wSpec) > dp(maxDp)) wSpec = MeasureSpec.makeMeasureSpec(dp(maxDp), MeasureSpec.EXACTLY);
                super.onMeasure(wSpec, hSpec);
            }
        };
    }

    /** Header with a back button; returns the area below it. */
    private LinearLayout screen(String title, String subtitle, int accent) {
        reflow = false;
        saveScroll();
        root.removeAllViews();
        LinearLayout page = Ui.column(this);
        LinearLayout bar = new LinearLayout(this) {
            @Override protected void onMeasure(int wSpec, int hSpec) {
                boolean compact = windowHeight() < 480;
                int bottom = dp(compact ? 4 : 12);
                int top = dp(compact ? 4 : 8);
                if (getPaddingTop() != top || getPaddingBottom() != bottom)
                    setPadding(dp(10), top, dp(14), bottom);
                if (getChildCount() > 0) {
                    View child = getChildAt(0);
                    child.getLayoutParams().height = dp(compact ? 48 : 60);
                }
                super.onMeasure(wSpec, hSpec);
            }
        };
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        float r = dp(26);
        android.graphics.drawable.GradientDrawable back = Ui.gradient(Ui.mix(accent, Ui.WHITE, .2f), accent, 0);
        back.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        bar.setBackground(back);
        bar.setElevation(dp(4));
        bar.setPadding(dp(10), dp(8), dp(14), dp(12));
        Button b = Ui.button(this, "‹", Ui.WHITE, v -> back());
        b.setTextSize(28);
        b.setPadding(0, 0, 0, dp(4));
        b.setMinimumHeight(dp(48));
        b.setMinHeight(dp(48));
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
    private LinearLayout scroll(LinearLayout body) { return scroll(body, 720); }

    private LinearLayout scroll(LinearLayout body, int maxDp) {
        ScrollView sv = new ScrollView(this);
        sv.setClipToPadding(false);
        FrameLayout holder = new FrameLayout(this);
        LinearLayout col = cappedColumn(maxDp);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(14), dp(6), dp(14), dp(24));
        holder.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        sv.addView(holder);
        body.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return col;
    }

    /** Picture or game above (or beside) its controls; returns the controls column. */
    private LinearLayout split(LinearLayout body, View main) {
        Split s = new Split(this, main instanceof ArtView || main instanceof MapView);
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
                .setPositiveButton("Keep going", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) { back(); }
                })
                .setNegativeButton("Stay here", null).show();
    }

    // ---------- the four main screens: Home, Map, Games, My Journal ----------
    private static final String[] TABS = {"Home", "Map", "Games", "Journal"};
    private static final String[] TAB_ICONS = {"home", "map", "games", "journal"};
    private static final String[] GAMES = {"felt", "scramble", "jigsaw", "order", "maze", "match", "words", "quiz", "verse", "trace", "color"};

    private void saveScroll() {
        if (tabView != null) tabScroll[tabShown] = tabView.getScrollY();
        tabView = null;
    }

    private void openTab(int tab) {
        saveScroll();
        stack.clear();
        stack.add(this::home);
        if (tab == 1) stack.add(this::map);
        if (tab == 2) stack.add(this::games);
        if (tab == 3) stack.add(this::journalBook);
        stack.get(stack.size() - 1).run();
    }

    /** A main screen: sky header, scrolling middle, and the four big buttons at the bottom. */
    private LinearLayout tabScreen(final int tab, String small, String title) {
        saveScroll();
        reflow = true;
        root.removeAllViews();
        final boolean rail = navRail();
        final boolean shortWindow = windowHeight() < 480;
        LinearLayout page = Ui.column(this);
        LinearLayout bar = Ui.row(this);
        float r = dp(28);
        android.graphics.drawable.GradientDrawable sky = Ui.gradient(0xFF9FD8F5, Ui.SKY, 0);
        sky.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        bar.setBackground(sky);
        bar.setElevation(dp(4));
        bar.setPadding(dp(rail ? 12 : 16), dp(shortWindow ? 4 : 10), dp(10), dp(shortWindow ? 4 : 14));
        LinearLayout names = Ui.column(this);
        if (!shortWindow) names.addView(Ui.text(this, small, 14, Ui.NAVY));
        names.addView(Ui.heading(this, title, tabWidth() >= 600 ? 28 : 20));
        bar.addView(names, Ui.share(this, 0));
        if (tab == 0) {
            Button adults = Ui.button(this, "Grown-ups", Ui.WHITE, v -> gate());
            adults.setTextSize(13);
            adults.setMinHeight(dp(48));
            adults.setMinimumHeight(dp(48));
            bar.addView(adults);
        }
        page.addView(bar, Ui.wide(this, 0));

        final ScrollView sv = new ScrollView(this);
        FrameLayout holder = new FrameLayout(this);
        LinearLayout col = cappedColumn(1200);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(12), dp(6), dp(12), dp(20));
        holder.addView(col, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL));
        sv.addView(holder);
        page.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));

        LinearLayout nav = rail ? Ui.column(this) : Ui.row(this);
        nav.setGravity(Gravity.CENTER);
        nav.setBackgroundColor(Ui.WHITE);
        nav.setElevation(dp(8));
        nav.setPadding(dp(6), dp(6), dp(6), dp(6));
        for (int i = 0; i < TABS.length; i++) {
            final int to = i;
            LinearLayout item = Ui.column(this);
            item.setGravity(Gravity.CENTER);
            item.setPadding(0, dp(5), 0, dp(5));
            if (i == tab) item.setBackground(Ui.round(0xFFDDF1FF, dp(18)));
            item.addView(ArtView.uiIcon(this, TAB_ICONS[i]), new LinearLayout.LayoutParams(dp(30), dp(30)));
            TextView label = Ui.heading(this, TABS[i], 13);
            label.setGravity(Gravity.CENTER);
            item.addView(label, Ui.wide(this, 0));
            item.setClickable(true);
            item.setFocusable(true);
            item.setContentDescription(TABS[i]);
            item.setSelected(i == tab);
            item.setOnClickListener(v -> openTab(to));
            item.setMinimumHeight(dp(48));
            if (rail) {
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1);
                p.setMargins(0, dp(2), 0, dp(2));
                nav.addView(item, p);
            } else nav.addView(item, Ui.share(this, 2));
        }
        if (rail) {
            LinearLayout shell = Ui.row(this);
            shell.setGravity(Gravity.TOP);
            shell.addView(nav, new LinearLayout.LayoutParams(dp(88), ViewGroup.LayoutParams.MATCH_PARENT));
            shell.addView(page, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1));
            root.addView(shell, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        } else {
            page.addView(nav, Ui.wide(this, 0));
            root.addView(page);
        }

        tabView = sv;
        tabShown = tab;
        sv.post(new Runnable() {
            @Override public void run() { sv.scrollTo(0, tabScroll[tab]); }
        });
        return col;
    }

    private int at(Data.Story s) {
        for (int i = 0; i < data.stories.length; i++) if (data.stories[i] == s) return i;
        return -1;
    }

    private Data.Story story(String no) {
        for (Data.Story s : data.stories) if (s.no.equals(no)) return s;
        return null;
    }

    /** The story to offer on the home screen: the one last opened, or the next one not yet read. */
    private Data.Story upNext(int shelf) {
        List<Data.Story> list = shelf(shelf);
        Data.Story last = story(prefs.getString(lastKey(shelf), ""));
        if (last != null && !isDone(last, "read")) return last;
        int from = last == null ? 0 : list.indexOf(last) + 1;
        for (int i = 0; i < list.size(); i++) {
            Data.Story s = list.get((from + i) % list.size());
            if (!isDone(s, "read")) return s;
        }
        return list.get(0);
    }

    private void home() {
        LinearLayout col = tabScreen(0, "Hello, friend!", "Treasure Road Bible");
        bookSwitch(col, "book");
        final int shelf = book();
        final List<Data.Story> list = shelf(shelf);
        int read = 0;
        for (Data.Story s : list) if (isDone(s, "read")) read++;
        int left = list.size() - read;

        LinearLayout stars = Ui.card(this);
        stars.setOrientation(LinearLayout.HORIZONTAL);
        stars.setGravity(Gravity.CENTER_VERTICAL);
        stars.setPadding(dp(14), dp(8), dp(14), dp(8));
        stars.addView(ArtView.icon(this, "star"), new LinearLayout.LayoutParams(dp(34), dp(34)));
        TextView count = Ui.heading(this, read + (read == 1 ? " story read" : " stories read"), 17);
        count.setPadding(dp(8), 0, dp(8), 0);
        stars.addView(count, Ui.share(this, 0));
        stars.addView(Ui.text(this, left == 0 ? "You read them all!" : left + " to go", 13, Ui.SOFT));

        final boolean wide = tabWidth() >= 840;
        final boolean narrow = tabWidth() < 340;
        final int shot = wide ? 196 : Math.min(232, Math.max(96, tabWidth() * 36 / 100));
        final Data.Story next = upNext(shelf);
        LinearLayout cont = Ui.card(this);
        cont.setOrientation(narrow ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        cont.setGravity(Gravity.CENTER_VERTICAL);
        cont.setPadding(dp(10), dp(10), dp(12), dp(12));
        int face = face(next);
        cont.addView(ArtView.scene(this, next.pages[face].art, next.pages[face].pic, 800),
                narrow ? Ui.wide(this, 0) : new LinearLayout.LayoutParams(dp(shot), dp(shot * 3 / 4)));
        LinearLayout words = Ui.column(this);
        words.setPadding(narrow ? 0 : dp(12), narrow ? dp(8) : 0, 0, 0);
        String last = prefs.getString(lastKey(shelf), "");
        words.addView(Ui.text(this, last.isEmpty() ? "Start here" : last.equals(next.no) ? "Keep reading" : "Next story", 13, Ui.SOFT));
        words.addView(Ui.heading(this, next.title, tablet() ? 22 : 18));
        words.addView(Ui.text(this, next.where, 13, Ui.SOFT));
        words.addView(Ui.button(this, "▶ Read", Ui.LEAF, v -> {
            go(() -> hub(next));
            open(next, "read");
        }), Ui.wide(this, 6));
        cont.addView(words, narrow ? Ui.wide(this, 0) : Ui.share(this, 0));
        cont.setOnClickListener(v -> go(() -> hub(next)));

        Data.Story today = list.get(Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % list.size());
        LinearLayout verse = Ui.card(this);
        verse.setBackground(Ui.round(0xFFFFF0C2, dp(22)));
        verse.addView(Ui.text(this, "Verse for today", 13, Ui.SOFT));
        TextView todays = Ui.heading(this, today.kjv, 16);
        todays.setText(said(today.kjv, today.red));
        verse.addView(todays, Ui.wide(this, 2));
        verse.addView(Ui.text(this, today.vref + " (KJV)", 13, Ui.SOFT), Ui.wide(this, 2));

        if (wide) {
            LinearLayout two = Ui.row(this);
            two.setGravity(Gravity.TOP);
            two.addView(cont, Ui.share(this, 4));
            LinearLayout side = Ui.column(this);
            side.addView(stars, Ui.wide(this, 0));
            side.addView(verse, Ui.wide(this, 8));
            two.addView(side, Ui.share(this, 4));
            col.addView(two, Ui.wide(this, 4));
        } else {
            col.addView(stars, Ui.wide(this, 6));
            col.addView(cont, Ui.wide(this, 8));
        }

        col.addView(Ui.heading(this, shelf == 1 ? "Stories Jesus told" : "Choose your adventure", 18), Ui.wide(this, 12));
        int across = gridColumns(5);
        LinearLayout grid = null;
        for (int i = 0; i < PARTS[shelf].length; i++) {
            if (i % across == 0) {
                grid = Ui.row(this);
                col.addView(grid, Ui.wide(this, 0));
            }
            grid.addView(partTile(shelf, i), Ui.share(this, 4));
        }
        for (int i = PARTS[shelf].length; i % across != 0; i++) grid.addView(new View(this), Ui.share(this, 4));

        col.addView(Ui.heading(this, "Play a game", 18), Ui.wide(this, 10));
        int quickAcross = tabWidth() < 400 ? 2 : 4;
        LinearLayout row = null;
        for (int i = 0; i < 4; i++) {
            if (i % quickAcross == 0) { row = Ui.row(this); col.addView(row, Ui.wide(this, 2)); }
            row.addView(gameTile(GAMES[i], true), Ui.share(this, 3));
        }

        if (!wide) col.addView(verse, Ui.wide(this, 12));
    }

    private View partTile(final int shelf, final int part) {
        int total = 0, read = 0;
        for (Data.Story s : data.stories) {
            if (s.stop() < PART_STOPS[shelf][part] || s.stop() >= PART_STOPS[shelf][part + 1]) continue;
            total++;
            if (isDone(s, "read")) read++;
        }
        final int colour = JourneyView.colour(PART_STOPS[shelf][part]);
        LinearLayout tile = Ui.column(this);
        tile.setGravity(Gravity.CENTER_HORIZONTAL);
        tile.setBackground(Ui.raised(this, Ui.mix(colour, Ui.WHITE, .62f)));
        tile.setPadding(dp(8), dp(10), dp(8), dp(14));
        tile.addView(ArtView.uiIcon(this, PART_ICONS[shelf][part]), new LinearLayout.LayoutParams(dp(58), dp(58)));
        for (TextView t : new TextView[]{Ui.heading(this, PARTS[shelf][part], 18), Ui.text(this, PART_LINES[shelf][part], 12, Ui.NAVY)}) {
            t.setGravity(Gravity.CENTER);
            tile.addView(t, Ui.wide(this, 0));
        }
        LinearLayout bar = Ui.row(this);
        bar.setBackground(Ui.round(Ui.WHITE, dp(4)));
        View full = new View(this);
        full.setBackground(Ui.round(Ui.mix(colour, 0xFF000000, .15f), dp(4)));
        bar.addView(full, new LinearLayout.LayoutParams(0, dp(8), read));
        bar.addView(new View(this), new LinearLayout.LayoutParams(0, dp(8), Math.max(total - read, 0)));
        tile.addView(bar, Ui.wide(this, 6));
        TextView done = Ui.text(this, read + " of " + total + " read", 12, Ui.NAVY);
        done.setGravity(Gravity.CENTER);
        tile.addView(done, Ui.wide(this, 2));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setOnClickListener(v -> go(() -> part(shelf, part)));
        return tile;
    }

    private View gameTile(final String key, boolean small) {
        int at = 0;
        for (int i = 0; i < ACTIVITIES.length; i++) if (ACTIVITIES[i].equals(key)) at = i;
        String label = !small ? LABELS[at] : key.equals("match") ? "Match" : key.equals("words") ? "Words"
                : key.equals("felt") ? "Felt" : key.equals("scramble") ? "Verses" : key.equals("order") ? "Order" : LABELS[at];
        LinearLayout tile = Ui.column(this);
        tile.setGravity(Gravity.CENTER);
        tile.setBackground(Ui.raised(this, COLOURS[at]));
        tile.setPadding(dp(4), dp(10), dp(4), dp(14));
        int size = dp(small ? 40 : 66);
        tile.addView(ArtView.uiIcon(this, ACTIVITIES[at]), new LinearLayout.LayoutParams(size, size));
        TextView t = Ui.heading(this, label, small ? 14 : 17);
        t.setGravity(Gravity.CENTER);
        tile.addView(t, Ui.wide(this, 4));
        tile.setClickable(true);
        tile.setFocusable(true);
        tile.setOnClickListener(v -> {
            List<Data.Story> list = new ArrayList<>();
            for (Data.Story st : shelf(book())) if (Premium.open(prefs, at(st), key)) list.add(st);
            if (list.isEmpty()) list = shelf(book());
            open(list.get(random.nextInt(list.size())), key);
        });
        return tile;
    }

    private void map() {
        final int shelf = book();
        LinearLayout col = tabScreen(1, shelf == 0 ? "From the Garden to Goshen" : shelf == 1 ? "Stories Jesus told" : "Out of Egypt", "Story Map");
        bookSwitch(col, "book");
        // A decorative cover must be real artwork, not the emergency line-art scene.
        String[] covers = shelf == 0 ? new String[]{"cover-genesis", "cover", "1.1-6", "4.1-1"}
                : shelf == 1 ? new String[]{"cover-parables", "25.1-3", "25.6-1", "26.1-1"}
                : new String[]{"cover-exodus", "35.1-2", "33.1-1"};
        for (String candidate : covers) {
            if (Data.picture(this, candidate, 1200) == null) continue;
            col.addView(ArtView.scene(this, "", candidate, 1200), Ui.wide(this, 8));
            break;
        }
        final int first = PART_STOPS[shelf][0], stops = PART_STOPS[shelf][PARTS[shelf].length] - first;
        float[] progress = new float[stops];
        int[] total = new int[stops], read = new int[stops];
        for (Data.Story s : shelf(shelf)) {
            total[s.stop() - first]++;
            if (isDone(s, "read")) read[s.stop() - first]++;
        }
        for (int i = 0; i < stops; i++) progress[i] = total[i] == 0 ? 0 : read[i] / (float) total[i];
        col.addView(new JourneyView(this, progress, first, n -> go(() -> stop(n))), Ui.wide(this, 8));
    }

    private void games() {
        LinearLayout col = tabScreen(2, "Each tap picks a story for you", "Games");
        bookSwitch(col, "book");
        col.addView(Ui.button(this, "Sword Drill: a class game", Ui.SKY, v -> go(this::swordDrill)), Ui.wide(this, 6));
        int across = gridColumns(5);
        LinearLayout grid = null;
        for (int i = 0; i < GAMES.length; i++) {
            if (i % across == 0) {
                grid = Ui.row(this);
                col.addView(grid, Ui.wide(this, i == 0 ? 6 : 0));
            }
            grid.addView(gameTile(GAMES[i], false), Ui.share(this, 4));
        }
        for (int i = GAMES.length; i % across != 0; i++) grid.addView(new View(this), Ui.share(this, 4));
    }

    // ---------- grown-ups ----------
    /** A small sum keeps young children on their own side of the app. */
    private void gate() {
        final int a = 12 + random.nextInt(8), b = 6 + random.nextInt(4);
        final EditText answer = new EditText(this);
        answer.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        answer.setHint("Answer");
        new AlertDialog.Builder(this)
                .setTitle("For grown-ups")
                .setMessage("What is " + a + " × " + b + "?")
                .setView(answer)
                .setPositiveButton("Enter", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (answer.getText().toString().trim().equals(String.valueOf(a * b))) go(MainActivity.this::grownUps);
                        else Toast.makeText(MainActivity.this, "That is not it. Please ask a grown-up.", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private LinearLayout note(LinearLayout col, String title, String body) {
        LinearLayout c = card(col, 12);
        c.addView(Ui.heading(this, title, 18));
        c.addView(Ui.text(this, body, 16, Ui.NAVY), Ui.wide(this, 6));
        return c;
    }

    private void grownUps() {
        LinearLayout col = scroll(screen("Grown-ups", "For parents and teachers", Ui.SKY));
        reflow = true;
        LinearLayout plans = card(col, 8);
        plans.addView(Ui.heading(this, "Lesson planner  ★ Premium", 19));
        plans.addView(Ui.text(this, "Dated lesson plans for your own church calendar.", 15, Ui.NAVY), Ui.wide(this, 4));
        plans.addView(Ui.button(this, "DVBS calendar", Ui.CORAL, v -> premium(this::dvbs)), Ui.wide(this, 10));
        plans.addView(Ui.button(this, "Sunday School calendar", Ui.LEAF, v -> premium(this::school)), Ui.wide(this, 8));
        if (!Premium.SELLING) {
            final boolean preview = prefs.getBoolean("preview_free", false);
            LinearLayout p = card(col, 8);
            p.addView(Ui.heading(this, "★ Premium (testing)", 19));
            p.addView(Ui.text(this, preview ? "You are seeing the free app, as a child without premium sees it."
                    : "Everything is open while premium is not yet sold.", 15, Ui.NAVY), Ui.wide(this, 4));
            p.addView(Ui.button(this, preview ? "Show everything again" : "Preview the free app", Ui.SUN, v -> {
                prefs.edit().putBoolean("preview_free", !preview).apply();
                again();
            }), Ui.wide(this, 10));
            p.addView(Ui.button(this, "What premium includes", Ui.WHITE, v -> go(() -> premiumInfo(null, null))), Ui.wide(this, 8));
        }
        note(col, "Teaching with this app", "1. Pray first.\n2. Read the Bible passage aloud from the King James Version.\n"
                + "3. Let a child read the story pages.\n4. Ask them to tell it back in their own words.\n"
                + "5. Play one or two games, then write in My Journal.\n\nFor Sunday School or DVBS, one story fills a lesson of about 30 to 45 minutes.");
        readButton(note(col, "Teacher only: Genesis 19:30–38", "Lot and his daughters.\nLesson: Sinful choices bring lasting harm.\n\n"
                + "A grave family sin after Sodom. The Bible reports it honestly and does not approve it. It tells where Moab and Ammon came from. "
                + "Study it yourself; it is not a children's lesson."), "19:30–38");
        readButton(note(col, "Teacher only: Genesis 34", "Dinah and Shechem.\nLesson: Revenge adds wrong to wrong.\n\n"
                + "A violent wrong against Dinah, followed by her brothers' deadly revenge, which Jacob condemned (Genesis 34:30; 49:5–7). "
                + "With teens, stress that anyone who is hurt should tell a trusted adult."), "34:1–31");
        readButton(note(col, "Teacher only: Genesis 38", "Judah and Tamar.\nLesson: God's plan goes on despite human sin.\n\n"
                + "Judah sins and later admits that Tamar was more righteous than he (38:26). Her son Pharez is in the family line of the Lord Jesus (Matthew 1:3)."), "38:1–30");
        readButton(note(col, "Teacher only: Genesis 35:22", "This verse is left out of the children's Bible reading."), "35:22");
        readButton(note(col, "Teacher only: Exodus 4:24–26", "On the way to Egypt.\nLesson: God’s commands are not to be neglected.\n\n"
                + "Zipporah circumcises her son and the danger to Moses passes. Many teachers understand that the sign of God’s covenant had been neglected "
                + "(Genesis 17:10–14). Study it yourself; it is not a children’s lesson."), "Exodus 4:24–26");
        readButton(note(col, "Teacher only: Exodus 21:1–22:20", "Laws for ancient Israel about servants, injuries, stealing and serious sins.\nLesson: God cares about justice.\n\n"
                + "Some of these laws are not suited to young children. Study them yourself before teaching Exodus 20 to 23."), "Exodus 21:1–22:20");
        readButton(note(col, "Teacher only: Exodus 32:25–29", "After the golden calf, the sons of Levi stand with Moses and judgment falls.\nLesson: Sin is serious, and we must choose the LORD’s side.\n\n"
                + "Teach the golden calf and Moses’ prayer to children; keep the details of the judgment for older learners."), "Exodus 32:25–29");
        note(col, "Parables to teach with care", "The Unjust Steward: Jesus praised wise planning, never cheating.\n\n"
                + "The Wicked Husbandmen and The Marriage Feast speak of judgment. Teach them with God's patience and invitation.\n\n"
                + "The Rich Man and Lazarus: best for ages 10 to 15. Some teachers hold it is a true account, since Jesus names Lazarus.");
        note(col, "About", "Treasure Road Bible\nVersion " + version() + "\n\nGenesis: Garden to Goshen\nGenesis 1–50 in " + shelf(0).size() + " children's stories. "
                + "The verses left out for children are in this Grown-ups corner, so the whole book is here.\n\n"
                + "Exodus: Out of Egypt\nExodus 1–40 in " + shelf(2).size() + " stories. "
                + "The laws and building details that are long for children are told briefly.\n\n"
                + "The Parables of Jesus\n" + shelf(1).size() + " parables. The words of Jesus are printed in red.\n\n"
                + "Maps: Natural Earth (public domain). Rivers and coasts are drawn as they are today. A story has no map when its place is not certain.\n\n"
                + "Scripture: King James Version.\nStory words are written simply for children. Always read the Bible passage too.\n\n"
                + "Privacy: this app collects no data, has no ads and has no internet permission. Progress, drawings and writing stay on this device.\n\n"
                + "Fonts: Baloo 2 and Nunito (SIL Open Font License).\nIcons: Noto Emoji (Google and contributors; github.com/googlefonts/noto-emoji) and original Treasure Road Bible vector symbols. License notices are bundled in assets/licenses/.");
    }

    // ---------- lesson planner (premium) ----------
    private int quarter = -1;

    private String version() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "";
        }
    }

    private void premium(Runnable screen) {
        if (Premium.owned(prefs)) go(screen);
        else go(() -> premiumInfo(null, null));
    }

    /** What premium adds. Children are sent to a grown-up; buying is never offered to a child. */
    private void premiumInfo(final Data.Story s, String key) {
        LinearLayout col = scroll(screen("★ Premium", "Ask a grown-up", Ui.SUN));
        if (s != null) {
            String free = Premium.freeGame(at(s));
            String name = free;
            for (int i = 0; i < ACTIVITIES.length; i++) if (ACTIVITIES[i].equals(free)) name = LABELS[i];
            note(col, "This game is part of premium", "The whole story, the Bible passage, the quiz, My Journal and "
                    + name + " are free in this story. Every story has a different free game, so you can try them all.");
            col.addView(Ui.button(this, "Play " + name, Ui.LEAF, v -> {
                stack.remove(stack.size() - 1);
                open(s, free);
            }), Ui.wide(this, 8));
        }
        note(col, "Free for every child", "Every Bible story, complete, with its pictures\nThe Bible passage (KJV) and the memory verse\n"
                + "The quiz and My Journal\nOne game in every story\nNo ads, no account, no internet needed");
        note(col, "Premium adds", "All 10 games in every story: Fill in the Verse, Match It, Maze, Word Search, Color It, Trace It, "
                + "Story Order, Verse Scramble, Jigsaw and Felt Board\n\nFor teachers: the DVBS and Sunday School calendars, "
                + "and printable PDF lessons with story pages, activities, coloring, the board game, answer key and take-home page\n\n"
                + "New books of the Bible as they are added");
        note(col, "For grown-ups", Premium.SELLING ? "Buying is in the Grown-ups corner." : "Premium will be sold in the Google Play version. "
                + "For now everything is open; Grown-ups can turn on \"Preview the free app\" to see what children get for free.");
    }

    /** Draws the current screen again after the teacher changes something. */
    private void again() { stack.get(stack.size() - 1).run(); }

    private String dateText(int date) {
        String pattern = android.text.format.DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMMyyyy");
        return new java.text.SimpleDateFormat(pattern, Locale.getDefault()).format(Plan.calendar(date).getTime());
    }

    private static int today() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        return Plan.of(c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH));
    }

    private void pickStart(final String key) {
        java.util.Calendar c = Plan.calendar(prefs.getInt(key, today()));
        new android.app.DatePickerDialog(this, (view, y, m, d) -> {
            prefs.edit().putInt(key, Plan.of(y, m, d)).apply();
            if (key.endsWith("ss_start")) prefs.edit().remove(key.replace("start", "skip")).apply();   // old skipped weeks no longer fit
            quarter = -1;
            again();
        }, c.get(java.util.Calendar.YEAR), c.get(java.util.Calendar.MONTH), c.get(java.util.Calendar.DAY_OF_MONTH)).show();
    }

    private Button setting(LinearLayout card, String label, View.OnClickListener l) {
        Button b = Ui.button(this, label, Ui.WHITE, l);
        card.addView(b, Ui.wide(this, 8));
        return b;
    }

    private void lessonRow(LinearLayout col, String when, String title, String verse, boolean done, Runnable open) {
        LinearLayout c = card(col, 8);
        c.addView(Ui.text(this, when, 13, Ui.SOFT));
        c.addView(Ui.heading(this, title + (done ? "  ✓" : ""), 18));
        c.addView(Ui.text(this, verse, 14, Ui.GOLD));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> go(open));
    }

    private String classDayNames(int mask) {
        String[] names = java.text.DateFormatSymbols.getInstance().getShortWeekdays();
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 7; i++)
            if ((mask & 1 << i) != 0) b.append(b.length() == 0 ? "" : ", ").append(names[i + 1]);
        return b.toString();
    }

    private void pickClassDays() {
        String[] all = java.text.DateFormatSymbols.getInstance().getWeekdays();
        final String[] names = new String[7];
        final boolean[] on = new boolean[7];
        for (int i = 0; i < 7; i++) {
            names[i] = all[i + 1];
            on[i] = (prefs.getInt("dvbs_mask", Plan.WEEKDAYS) & 1 << i) != 0;
        }
        new AlertDialog.Builder(this)
                .setTitle("Class days")
                .setMultiChoiceItems(names, on, (d, which, checked) -> on[which] = checked)
                .setPositiveButton("Save", (d, which) -> {
                    int mask = 0;
                    for (int i = 0; i < 7; i++) if (on[i]) mask |= 1 << i;
                    if (mask == 0) Toast.makeText(this, "Choose at least one day.", Toast.LENGTH_SHORT).show();
                    else prefs.edit().putInt("dvbs_mask", mask).apply();
                    again();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pickDayCount(int most) {
        final String[] choices = new String[most];
        for (int i = 0; i < choices.length; i++) choices[i] = i == 0 ? "1 day" : (i + 1) + " days";
        new AlertDialog.Builder(this)
                .setTitle("How many days?")
                .setSingleChoiceItems(choices, Math.min(prefs.getInt("dvbs_count", 5), most) - 1, (d, which) -> {
                    prefs.edit().putInt("dvbs_count", which + 1).apply();
                    d.dismiss();
                    again();
                })
                .show();
    }

    private int storyIndex(String no) { return at(story(no)); }

    /** Saved settings of the other books start with "p" (parables) or "x" (Exodus); Genesis keeps its first names. */
    private static String track(int shelf) { return shelf == 0 ? "" : shelf == 1 ? "p" : "x"; }

    private void dvbs() {
        LinearLayout col = scroll(screen("DVBS calendar", "Vacation Bible School  •  Premium", Ui.CORAL));
        reflow = true;
        bookSwitch(col, "plan_book");
        final int shelf = prefs.getInt("plan_book", 0);
        final String p = track(shelf);
        final Data.Lesson[] lessons = data.lessons[shelf];
        final Data.Day[] days = data.dvbs[shelf];
        final int start = prefs.getInt(p + "dvbs_start", 0), mask = prefs.getInt("dvbs_mask", Plan.WEEKDAYS);
        final int count = Math.min(prefs.getInt("dvbs_count", 5), days.length);
        LinearLayout set = card(col, 10);
        set.addView(Ui.text(this, "Choose your own dates. They can be in any month, in any country.", 15, Ui.NAVY));
        setting(set, start == 0 ? "Pick a start date" : "Starts: " + dateText(start), v -> pickStart(p + "dvbs_start"));
        setting(set, "Length: " + (count == 1 ? "1 day" : count + " days"), v -> pickDayCount(days.length));
        setting(set, "Class days: " + classDayNames(mask), v -> pickClassDays());

        final int[] lesson = new int[count], first = new int[count];
        for (int i = 0; i < count; i++) {
            lesson[i] = prefs.getInt(p + "dvbs_swap_" + i, days[i].lesson);
            first[i] = storyIndex(lessons[lesson[i]].stories[0]);
        }
        final int[] dates = start == 0 ? null : Plan.classDays(start, mask, count);
        Integer[] order = Plan.bibleOrder(first);
        for (int n = 0; n < count; n++) {
            final int slot = order[n], id = lesson[slot];
            final Data.Lesson l = lessons[id];
            final String when = "Day " + (n + 1) + (dates == null ? "" : "  •  " + dateText(dates[n]));
            final String[] stories = id == days[slot].lesson ? days[slot].stories : l.stories;
            final String taught = "taught_" + p + "dvbs_" + slot;
            lessonRow(col, when, l.title, l.verseRef, prefs.getBoolean(taught, false),
                    () -> lessonPage(shelf, l, stories, when, taught, slot, 0));
        }
    }

    private void school() {
        final int shelf = prefs.getInt("plan_book", 0);
        final Data.Lesson[] lessons = data.lessons[shelf];
        LinearLayout col = scroll(screen("Sunday School calendar", lessons.length + " weekly lessons  •  Premium", Ui.LEAF));
        reflow = true;
        bookSwitch(col, "plan_book");
        final String p = track(shelf);
        final int start = prefs.getInt(p + "ss_start", 0);
        Set<String> skipped = prefs.getStringSet(p + "ss_skip", Collections.<String>emptySet());
        final int[] dates = start == 0 ? null : Plan.weekly(start, skipped, lessons.length);
        LinearLayout set = card(col, 10);
        set.addView(Ui.text(this, "Pick your first class date. Lessons follow every week on that same day.", 15, Ui.NAVY));
        setting(set, start == 0 ? "Pick a start date" : "Starts: " + dateText(start), v -> pickStart(p + "ss_start"));
        if (!skipped.isEmpty())
            setting(set, "Restore " + skipped.size() + (skipped.size() == 1 ? " skipped week" : " skipped weeks"), v -> {
                prefs.edit().remove(p + "ss_skip").apply();
                again();
            });

        // Thirteen weeks to a quarter: four quarters of Genesis, three terms of parables, three of Exodus.
        final int terms = (lessons.length + 12) / 13;
        if (quarter < 0 || quarter >= terms) {   // open at the coming lesson
            quarter = 0;
            if (dates != null) {
                int now = today(), next = 0;
                while (next < dates.length - 1 && dates[next] < now) next++;
                quarter = next / 13;
            }
        }
        LinearLayout tabs = null;
        for (int q = 0; q < terms; q++) {
            if (q % 2 == 0) {
                tabs = Ui.row(this);
                col.addView(tabs, Ui.wide(this, q == 0 ? 8 : 0));
            }
            final int pick = q;
            Button b = Ui.button(this, shelf == 0 ? PARTS[0][q] : "Term " + (q + 1), q == quarter ? Ui.SUN : Ui.WHITE, v -> {
                quarter = pick;
                again();
            });
            tabs.addView(b, Ui.share(this, 4));
        }
        for (int i = quarter * 13; i < Math.min(quarter * 13 + 13, lessons.length); i++) {
            final Data.Lesson l = lessons[i];
            final String when = "Week " + (i + 1) + (dates == null ? "" : "  •  " + dateText(dates[i]));
            final int date = dates == null ? 0 : dates[i];
            final String taught = "taught_" + p + "ss_" + i;
            lessonRow(col, when, l.title, l.verseRef, prefs.getBoolean(taught, false),
                    () -> lessonPage(shelf, l, l.stories, when, taught, -1, date));
        }
    }

    private void step(LinearLayout col, String title, CharSequence body, int shelf) {
        LinearLayout c = card(col, 10);
        c.addView(Ui.heading(this, title, 17));
        TextView t = Ui.text(this, "", 17, Ui.NAVY);
        words(t, body, shelf);
        c.addView(t, Ui.wide(this, 4));
    }

    /** One lesson plan. slot is the DVBS day it fills, or -1 in Sunday School; date is that week's class date. */
    private void lessonPage(final int shelf, final Data.Lesson l, String[] stories, String when, final String taughtKey, final int slot, final int date) {
        LinearLayout col = scroll(screen(l.title, when, slot < 0 ? Ui.LEAF : Ui.CORAL));
        reflow = true;
        if (stories.length == 0) step(col, "What we will learn", l.aim, shelf);
        else {
            List<Data.Card> cards = new ArrayList<>();
            for (String no : stories) cards.add(story(no).card);
            Data.Card all = Data.Card.join(cards);
            LinearLayout first = card(col, 10);
            cardLines(first, all, l.aim, shelf);
            if (all.box != null) first.addView(mapOf(all), Ui.wide(this, 10));
        }
        if (l.note != null) step(col, "Teacher’s note", l.note, shelf);
        step(col, "1. Opening game", l.game, shelf);
        LinearLayout tell = card(col, 10);
        tell.addView(Ui.heading(this, "2. Tell the story", 17));
        if (stories.length == 0) tell.addView(Ui.text(this, "Review week: let the children retell this part's stories.", 17, Ui.NAVY), Ui.wide(this, 4));
        for (final String no : stories) {
            final Data.Story s = story(no);
            setting(tell, s.title + "  (" + s.where + ")", v -> go(() -> hub(s)));
        }
        step(col, "3. Memory verse (KJV)", quoted("", l.verse, l.verseRed, "\n" + l.verseRef), shelf);
        step(col, "4. Talk about it", "Ages 6–9: " + l.little + "\n\nAges 10–15: " + l.older, shelf);
        if (l.jesusRef != null) step(col, "Points to Jesus (KJV)", quoted("", l.jesusText, l.jesusRed, "\n" + l.jesusRef), shelf);
        step(col, "5. Craft or activity", l.craft, shelf);
        step(col, "6. Pray", l.prayer, shelf);
        final boolean taught = prefs.getBoolean(taughtKey, false);
        col.addView(Ui.button(this, taught ? "Taught ✓  (tap to undo)" : "Mark as taught", taught ? Ui.WHITE : Ui.LEAF, v -> {
            prefs.edit().putBoolean(taughtKey, !taught).apply();
            back();
        }), Ui.wide(this, 12));
        // Next week's lesson, so the take-home page can name it (not in a DVBS day, where days are swapped freely).
        String following = null;
        if (slot < 0) {
            Data.Lesson[] all = data.lessons[shelf];
            for (int i = 0; i + 1 < all.length; i++)
                if (all[i] == l) { following = all[i + 1].title; break; }
        }
        final String nextTitle = following;
        col.addView(Ui.button(this, "Save lesson as PDF to print", Ui.SUN, v -> pdfChoose(l, shelf, when, stories, nextTitle)), Ui.wide(this, 8));
        if (slot >= 0)
            col.addView(Ui.button(this, "Change this day's lesson", Ui.WHITE, v -> changeLesson(shelf, slot)), Ui.wide(this, 8));
        else if (date != 0)
            col.addView(Ui.button(this, "No class this week: move lessons down", Ui.WHITE, v -> {
                Set<String> skipped = new HashSet<>(prefs.getStringSet(track(shelf) + "ss_skip", Collections.<String>emptySet()));
                skipped.add(String.valueOf(date));
                prefs.edit().putStringSet(track(shelf) + "ss_skip", skipped).apply();
                back();
            }), Ui.wide(this, 8));
    }

    // ---------- printable lesson kit (PDF) ----------
    private static final int PDF_REQUEST = 7301;
    private static final String PDF_CACHE = "lesson-pack.pdf";
    private static final String[] PDF_PARTS = {"Cover and lesson guide", "Story pages with pictures", "Bible passage (KJV, words of Jesus in red)",
            "Activity pages (word search, maze, match, quiz...)", "Coloring and tracing pages", "Treasure Road board game", "Answer key", "Take-home page"};
    private static final int[] PDF_FLAGS = {PdfExport.GUIDE, PdfExport.STORY, PdfExport.PASSAGE, PdfExport.ACTIVITIES, PdfExport.COLORING,
            PdfExport.GAME, PdfExport.KEY, PdfExport.HOME};
    private String pdfName = "Lesson.pdf";

    /** Lets the teacher tick what to print; everything is ticked, so the kit is complete for children without phones. */
    private void pdfChoose(final Data.Lesson l, final int shelf, final String when, final String[] numbers, final String next) {
        final boolean[] on = new boolean[PDF_FLAGS.length];
        Arrays.fill(on, true);
        new AlertDialog.Builder(this)
                .setTitle("Print this lesson")
                .setMultiChoiceItems(PDF_PARTS, on, (d, which, checked) -> on[which] = checked)
                .setPositiveButton("Make PDF", (d, which) -> {
                    int parts = 0;
                    for (int i = 0; i < on.length; i++) if (on[i]) parts |= PDF_FLAGS[i];
                    if (parts == 0) Toast.makeText(this, "Tick at least one part.", Toast.LENGTH_SHORT).show();
                    else pdfBuild(l, shelf, when, numbers, next, parts);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void pdfBuild(final Data.Lesson l, final int shelf, final String when, String[] numbers, final String next, final int parts) {
        List<Data.Story> list = new ArrayList<>();
        for (String no : numbers) {
            Data.Story s = story(no);
            if (s != null) list.add(s);
        }
        final Data.Story[] stories = list.toArray(new Data.Story[0]);
        final File out = new File(getCacheDir(), PDF_CACHE);
        final AlertDialog wait = new AlertDialog.Builder(this).setTitle("Making your PDF")
                .setMessage("This takes a few seconds. Please wait.").setCancelable(false).show();
        new Thread(() -> {
            try {
                final int left = PdfExport.make(this, data, l, shelf, when, next, stories, parts, out);
                runOnUiThread(() -> {
                    wait.dismiss();
                    if (left > 0) Toast.makeText(this, left + " part(s) could not be made and were left out.", Toast.LENGTH_LONG).show();
                    pdfSave(l.title);
                });
            } catch (Throwable t) {
                runOnUiThread(() -> {
                    wait.dismiss();
                    Toast.makeText(this, "The PDF could not be made on this device.", Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    /** The phone's own "Save as" screen, so the app needs no storage permission. */
    private void pdfSave(String title) {
        pdfName = "TreasureRoad " + title.replaceAll("[^A-Za-z0-9 ._-]", "").trim() + ".pdf";
        Intent pick = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        pick.addCategory(Intent.CATEGORY_OPENABLE);
        pick.setType("application/pdf");
        pick.putExtra(Intent.EXTRA_TITLE, pdfName);
        try {
            startActivityForResult(pick, PDF_REQUEST);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "This phone has no screen for saving files.", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int request, int result, Intent intent) {
        super.onActivityResult(request, result, intent);
        if (request != PDF_REQUEST || result != RESULT_OK || intent == null || intent.getData() == null) return;
        final Uri uri = intent.getData();
        try (InputStream in = new FileInputStream(new File(getCacheDir(), PDF_CACHE));
             OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("no output");
            byte[] buf = new byte[32768];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        } catch (IOException e) {
            Toast.makeText(this, "The PDF could not be saved there.", Toast.LENGTH_LONG).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("PDF saved")
                .setMessage("Open it now? You can print it or send it to another phone.")
                .setPositiveButton("Open", (d, which) -> {
                    Intent view = new Intent(Intent.ACTION_VIEW);
                    view.setDataAndType(uri, "application/pdf");
                    view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        startActivity(view);
                    } catch (ActivityNotFoundException e) {
                        Toast.makeText(this, "This phone has no app that opens PDF files.", Toast.LENGTH_LONG).show();
                    }
                })
                .setNegativeButton("Not now", null)
                .show();
    }

    private void changeLesson(final int shelf, final int slot) {
        final List<Integer> ids = new ArrayList<>();
        final List<String> names = new ArrayList<>();
        final Data.Lesson[] lessons = data.lessons[shelf];
        for (int i = 0; i < lessons.length; i++)
            if (lessons[i].stories.length > 0) {
                ids.add(i);
                names.add(lessons[i].title);
            }
        new AlertDialog.Builder(this)
                .setTitle("Choose a lesson")
                .setItems(names.toArray(new String[0]), (d, which) -> {
                    prefs.edit().putInt(track(shelf) + "dvbs_swap_" + slot, ids.get(which)).remove("taught_" + track(shelf) + "dvbs_" + slot).apply();
                    back();
                })
                .show();
    }

    // ---------- adventure, stop and story ----------
    private void part(final int shelf, final int part) {
        final int from = PART_STOPS[shelf][part], to = PART_STOPS[shelf][part + 1];
        LinearLayout col = scroll(screen(PARTS[shelf][part], PART_LINES[shelf][part], JourneyView.colour(from)));
        reflow = true;
        int stop = -1;
        for (final Data.Story s : data.stories) {
            if (s.stop() < from || s.stop() >= to) continue;
            if (s.stop() != stop) {
                stop = s.stop();
                if (shelf != 1) col.addView(Ui.heading(this, JourneyView.NAMES[stop], 19), Ui.wide(this, 16));
            }
            storyCard(col, s);
        }
    }

    private void stop(final int stop) {
        final int shelf = stop < Data.GENESIS_STOPS ? 0 : stop < Data.EXODUS_FIRST ? 1 : 2;
        final int first = PART_STOPS[shelf][0];
        String where = "Stop " + (stop - first + 1) + " of " + (PART_STOPS[shelf][PARTS[shelf].length] - first);
        LinearLayout col = scroll(screen(JourneyView.NAMES[stop], where, JourneyView.colour(stop)));
        reflow = true;
        for (final Data.Story s : data.stories) if (s.stop() == stop) storyCard(col, s);
    }

    private void storyCard(LinearLayout col, final Data.Story s) {
        LinearLayout c = card(col, 12);
        c.setOrientation(LinearLayout.HORIZONTAL);
        c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(10), dp(10), dp(12), dp(10));
        int face = face(s);
        c.addView(ArtView.scene(this, s.pages[face].art, s.pages[face].pic, 300), new LinearLayout.LayoutParams(dp(tablet() ? 160 : 104), dp(tablet() ? 120 : 78)));
        LinearLayout t = Ui.column(this);
        t.setPadding(dp(12), 0, 0, 0);
        t.addView(Ui.heading(this, s.title, 18));
        t.addView(Ui.text(this, s.where + (s.age.isEmpty() ? "" : "  •  ages " + s.age), 13, Ui.SOFT));
        t.addView(Ui.text(this, count(s) + " of " + ACTIVITIES.length + " done", 13, count(s) == ACTIVITIES.length ? 0xFF2F7D46 : Ui.SOFT));
        c.addView(t, Ui.share(this, 0));
        c.setClickable(true);
        c.setFocusable(true);
        c.setOnClickListener(v -> go(() -> hub(s)));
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
        if (Data.picture(this, s.pages[best].pic, 300) != null) return best;
        for (int i = 0; i < s.pages.length; i++)
            if (Data.picture(this, s.pages[i].pic, 300) != null) return i;
        return best;
    }

    private void hub(final Data.Story s) {
        prefs.edit().putString(lastKey(s.book()), s.no).putInt("book", s.book()).apply();
        boolean wideHub = windowWidth() >= 840;
        LinearLayout col = scroll(screen(s.title, s.where + (s.age.isEmpty() ? "" : "  •  ages " + s.age), JourneyView.colour(s.stop())), wideHub ? 1200 : 720);
        reflow = true;
        LinearLayout intro = col;
        LinearLayout activities = col;
        if (wideHub) {
            LinearLayout two = Ui.row(this);
            two.setGravity(Gravity.TOP);
            intro = Ui.column(this);
            activities = Ui.column(this);
            two.addView(intro, Ui.share(this, 6));
            two.addView(activities, Ui.share(this, 6));
            col.addView(two, Ui.wide(this, 0));
        }
        int cover = face(s);
        intro.addView(ArtView.scene(this, s.pages[cover].art, s.pages[cover].pic, 1200), Ui.wide(this, 8));
        LinearLayout lesson = card(intro, 12);
        lesson.addView(Ui.text(this, "The lesson", 13, Ui.SOFT));
        TextView t = Ui.heading(this, s.lesson, 20);
        words(t, s.lesson, s.book());
        lesson.addView(t);
        LinearLayout grid = null;
        int across = wideHub ? Adaptive.columns(Math.min(windowWidth(), 1200) / 2 - 40, 3) : Adaptive.columns(Math.min(windowWidth(), 720) - 28, 3);
        for (int i = 0; i < ACTIVITIES.length; i++) {
            if (i % across == 0) {
                grid = Ui.row(this);
                activities.addView(grid, Ui.wide(this, i == 0 ? 10 : 0));
            }
            final String key = ACTIVITIES[i];
            LinearLayout tile = Ui.column(this);
            tile.setGravity(Gravity.CENTER);
            tile.setBackground(Ui.raised(this, COLOURS[i]));
            tile.setPadding(dp(8), dp(10), dp(8), dp(14));
            tile.addView(ArtView.uiIcon(this, ACTIVITIES[i]), new LinearLayout.LayoutParams(dp(54), dp(54)));
            boolean locked = !Premium.open(prefs, at(s), key);
            if (locked) tile.setAlpha(.55f);
            TextView label = Ui.heading(this, (locked ? "★ " : "") + LABELS[i] + (isDone(s, key) ? "  ✓" : ""), 16);
            label.setGravity(Gravity.CENTER);
            tile.addView(label, Ui.wide(this, 4));
            tile.setClickable(true);
            tile.setFocusable(true);
            tile.setOnClickListener(v -> open(s, key));
            grid.addView(tile, Ui.share(this, 4));
        }
        for (int i = ACTIVITIES.length; i % across != 0; i++) grid.addView(new View(this), Ui.share(this, 4));
        activities.addView(Ui.button(this, "Read it in the Bible (KJV)", Ui.WHITE, v -> go(() -> bible(s))), Ui.wide(this, 10));
        final int after = at(s) + 1;
        if (after < data.stories.length && data.stories[after].book() == s.book())
            activities.addView(Ui.button(this, "Next story ›", Ui.LEAF, v -> {
                stack.remove(stack.size() - 1);
                go(() -> hub(data.stories[after]));
            }), Ui.wide(this, 8));
    }

    private void open(Data.Story s, String key) {
        if (!Premium.open(prefs, at(s), key)) {
            go(() -> premiumInfo(s, key));
            return;
        }
        switch (key) {
            case "read": readPage = -1; go(() -> read(s)); break;
            case "color": go(() -> color(s)); break;
            case "felt": go(() -> felt(s)); break;
            case "jigsaw": go(() -> jigsaw(s)); break;
            case "order": go(() -> order(s)); break;
            case "scramble": go(() -> scramble(s)); break;
            case "trace": go(() -> trace(s)); break;
            case "maze": go(() -> maze(s)); break;
            case "match": go(() -> match(s)); break;
            case "words": go(() -> wordSearch(s)); break;
            case "verse": go(() -> verse(s)); break;
            case "quiz": go(() -> quiz(s)); break;
            default: go(() -> journal(s));
        }
    }

    /** Who is in it, where it happens and what to learn. */
    private void cardLines(LinearLayout into, Data.Card card, String aim, int shelf) {
        String[][] lines = {{"People", Data.Card.text(Arrays.asList(card.people), "; ")}, {"In the story", card.told},
                {"Place", card.place}, {"What we will learn", aim}};
        boolean first = true;
        for (String[] line : lines) {
            if (line[1].isEmpty()) continue;
            into.addView(Ui.text(this, line[0], 13, Ui.SOFT), Ui.wide(this, first ? 0 : 8));
            TextView t = Ui.text(this, "", tablet() ? 20 : 17, Ui.NAVY);
            words(t, line[1], shelf);
            into.addView(t);
            first = false;
        }
    }

    private MapView mapOf(Data.Card card) {
        return new MapView(this, card, "Map showing " + Data.Card.text(Arrays.asList(card.names), ", "));
    }

    /** The page before the story begins. */
    private void before(final Data.Story s) {
        LinearLayout body = screen(s.title, "Before we start", JourneyView.colour(s.stop()));
        LinearLayout side = s.card.box != null ? split(body, mapOf(s.card)) : scroll(body);
        cardLines(card(side, 0), s.card, s.lesson, s.book());
        LinearLayout nav = Ui.row(this);
        Button prev = Ui.button(this, "Back", Ui.WHITE, v -> back());
        Button next = Ui.button(this, "Start the story", Ui.LEAF, v -> {
            readPage = 0;
            read(s);
        });
        for (Button b : new Button[]{prev, next}) b.setTextSize(16);
        nav.addView(prev, Ui.share(this, 3));
        nav.addView(next, Ui.share(this, 3));
        side.addView(nav, Ui.wide(this, 8));
    }

    private void read(final Data.Story s) {
        if (readPage < 0) {
            before(s);
            return;
        }
        final boolean end = readPage >= s.pages.length;
        final int shown = end ? busiest(s) : readPage;
        LinearLayout body = screen(s.title, end ? "The lesson" : "Page " + (readPage + 1) + " of " + s.pages.length, JourneyView.colour(s.stop()));
        LinearLayout side = split(body, ArtView.scene(this, s.pages[shown].art, s.pages[shown].pic, 1600));
        final CharSequence text = end ? quoted(s.lesson + "\n\n", s.kjv, s.red, "\n" + s.vref + " (KJV)") : s.pages[readPage].text;
        TextView t = Ui.text(this, "", tablet() && windowHeight() >= 480 ? 22 : 19, Ui.NAVY);
        words(t, text, s.book());
        card(side, 0).addView(t);
        LinearLayout nav = Ui.row(this);
        Button prev = Ui.button(this, "Back", Ui.WHITE, v -> {
            readPage--;
            read(s);
        });
        Button next = Ui.button(this, end ? "Finish" : "Next", Ui.LEAF, v -> {
            if (end) back();
            else { readPage++; read(s); }
        });
        for (Button b : new Button[]{prev, next}) b.setTextSize(16);
        nav.addView(prev, Ui.share(this, 3));
        nav.addView(next, Ui.share(this, 3));
        side.addView(nav, Ui.wide(this, 8));
        if (end) done(s, "read");
    }

    private void bible(final Data.Story s) {
        LinearLayout col = scroll(screen(s.where, "King James Version", JourneyView.colour(s.stop())));
        verses(col, s.passage, s.book());
    }

    /** Each verse is {number, text} and, in the parables, the parts Jesus spoke as "from-to,from-to". */
    private void verses(LinearLayout col, String[][] passage, int shelf) {
        for (String[] verse : passage)
            if (verse.length > 2 && !verse[2].isEmpty()) {
                TextView key = Ui.text(this, "The words of Jesus are in red.", 14, JESUS);
                col.addView(key, Ui.wide(this, 6));
                break;
            }
        LinearLayout c = card(col, 6);
        for (String[] verse : passage) {
            SpannableStringBuilder b = new SpannableStringBuilder(verse[0] + "  " + verse[1]);
            b.setSpan(new ForegroundColorSpan(Ui.GOLD), 0, verse[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            b.setSpan(new StyleSpan(android.graphics.Typeface.BOLD), 0, verse[0].length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            if (verse.length > 2 && !verse[2].isEmpty())
                for (String range : verse[2].split(",")) {
                    int dash = range.indexOf('-'), shift = verse[0].length() + 2;
                    b.setSpan(new ForegroundColorSpan(JESUS), shift + Integer.parseInt(range.substring(0, dash)),
                            shift + Integer.parseInt(range.substring(dash + 1)), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            TextView t = Ui.text(this, "", 18, Ui.NAVY);
            words(t, b, shelf);
            c.addView(t, Ui.wide(this, 8));
        }
    }

    /** Teacher passages are named by chapter and verse; outside Genesis the book is part of the name. */
    private static String passageName(String ref) { return Character.isDigit(ref.charAt(0)) ? "Genesis " + ref : ref; }

    private void teacherBible(String ref) {
        LinearLayout col = scroll(screen(passageName(ref), "King James Version  •  grown-ups only", Ui.SKY));
        verses(col, data.teacher.get(ref), 0);
    }

    /** A button under a teacher note. It warns first, so the verses never open by accident. */
    private void readButton(LinearLayout card, final String ref) {
        card.addView(Ui.button(this, "Read " + passageName(ref) + " (KJV)", Ui.SKY, v -> new AlertDialog.Builder(this)
                .setTitle("Grown-ups only")
                .setMessage(passageName(ref) + " is not for children. Please make sure no child is looking.")
                .setPositiveButton("Open", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) { go(() -> teacherBible(ref)); }
                })
                .setNegativeButton("Cancel", null)
                .show()), Ui.wide(this, 10));
    }

    // ---------- felt board, jigsaw, story order, verse scramble ----------
    private void felt(final Data.Story s) {
        LinearLayout body = screen("Felt Board", s.title, Ui.LEAF);
        final String[] arts = new String[s.pages.length];
        for (int i = 0; i < arts.length; i++) arts[i] = s.pages[i].art;
        final FeltView board = new FeltView(this, Felt.figures(arts));
        LinearLayout col = split(body, board);
        col.addView(Ui.text(this, "Drag the figures onto the picture and tell the story. Drag one back down to put it away.", 15, Ui.SOFT));
        final TextView tell = Ui.text(this, "", 17, Ui.NAVY);
        col.addView(tell, Ui.wide(this, 6));
        final int[] page = {0};
        final Runnable show = () -> {
            board.backdrop(Felt.backdrop(arts[page[0]]));
            words(tell, "Scene " + (page[0] + 1) + " of " + arts.length + ": " + s.pages[page[0]].text, s.book());
        };
        col.addView(Ui.button(this, "Next scene ›", Ui.SKY, v -> {
            page[0] = (page[0] + 1) % arts.length;
            show.run();
        }), Ui.wide(this, 8));
        LinearLayout row = Ui.row(this);
        row.addView(Ui.button(this, "Clear", Ui.WHITE, v -> board.clear()), Ui.share(this, 4));
        row.addView(Ui.button(this, "I told it!", Ui.LEAF, v -> celebrate(s, "felt")), Ui.share(this, 4));
        col.addView(row, Ui.wide(this, 4));
        show.run();
    }

    /** The story's main picture as a bitmap: the painted one if it is there, else the drawn one. */
    private Bitmap storyPicture(Data.Story s) {
        int cover = face(s);
        Bitmap b = Data.picture(this, s.pages[cover].pic, 1200);
        if (b != null) return b;
        b = Bitmap.createBitmap(1200, 900, Bitmap.Config.ARGB_8888);
        Art.scene(new CanvasPen(new Canvas(b), 0, 0, 1200 / Art.W), s.pages[cover].art, false);
        return b;
    }

    private void jigsaw(final Data.Story s) {
        LinearLayout body = screen("Jigsaw", s.title, Ui.BERRY);
        final JigsawView puzzle = new JigsawView(this, storyPicture(s), 3, 2, Games.mixed(6, random), () -> celebrate(s, "jigsaw"));
        LinearLayout col = split(body, puzzle);
        col.addView(Ui.text(this, "Drag a piece onto another to swap them, or tap two pieces.", 16, Ui.NAVY));
        LinearLayout row = Ui.row(this);
        row.addView(Ui.button(this, "6 pieces", Ui.SUN, v -> puzzle.cut(3, 2, Games.mixed(6, random))), Ui.share(this, 4));
        row.addView(Ui.button(this, "12 pieces", Ui.CORAL, v -> puzzle.cut(4, 3, Games.mixed(12, random))), Ui.share(this, 4));
        col.addView(row, Ui.wide(this, 8));
    }

    private void scramble(final Data.Story s) {
        LinearLayout col = scroll(screen("Verse Scramble", s.vref + " (KJV)", Ui.BERRY));
        col.addView(Ui.text(this, "Tap the words in the right order.", 17, Ui.NAVY), Ui.wide(this, 4));
        final String[] parts = Games.chunks(s.kjv, 14);
        final TextView built = Ui.heading(this, "…", 20);
        if (s.red) built.setTextColor(JESUS);
        card(col, 8).addView(built);
        FlowLayout bank = new FlowLayout(this);
        col.addView(bank, Ui.wide(this, 12));
        final int[] next = {0};
        for (int i : Games.mixed(parts.length, random)) {
            final String word = parts[i];
            final Button b = Ui.button(this, word, Ui.WHITE, null);
            if (s.red) b.setTextColor(JESUS);
            b.setOnClickListener(v -> {
                if (next[0] >= parts.length) return;
                if (!word.equals(parts[next[0]])) {
                    Toast.makeText(this, "Not yet. Try another.", Toast.LENGTH_SHORT).show();
                    return;
                }
                b.setVisibility(View.INVISIBLE);
                next[0]++;
                built.setText(android.text.TextUtils.join(" ", java.util.Arrays.copyOf(parts, next[0])));
                if (next[0] == parts.length) celebrate(s, "scramble");
            });
            bank.addView(b);
        }
    }

    private void order(final Data.Story s) {
        LinearLayout col = scroll(screen("Story Order", s.title, Ui.CORAL));
        col.addView(Ui.text(this, "What happened first? Tap the cards in order.", 17, Ui.NAVY), Ui.wide(this, 4));
        final List<String> text = new ArrayList<>();
        final List<Integer> page = new ArrayList<>();
        for (int p = 0; p < s.pages.length; p++)
            for (String line : Games.sentences(s.pages[p].text)) {
                text.add(line);
                page.add(p);
            }
        final int[] pick = Games.spread(text.size(), 5);
        final int[] next = {0};
        for (int i : Games.mixed(pick.length, random)) {
            final int at = pick[i];
            final LinearLayout c = card(col, 8);
            c.setOrientation(LinearLayout.HORIZONTAL);
            c.addView(ArtView.scene(this, s.pages[page.get(at)].art, s.pages[page.get(at)].pic, 300), new LinearLayout.LayoutParams(dp(96), dp(72)));
            final TextView t = Ui.text(this, text.get(at), 17, Ui.NAVY);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
            lp.leftMargin = dp(12);
            c.addView(t, lp);
            c.setClickable(true);
            c.setFocusable(true);
            c.setOnClickListener(v -> {
                if (!v.isEnabled()) return;
                if (!text.get(at).equals(text.get(pick[next[0]]))) {
                    Toast.makeText(this, "Something happened before that.", Toast.LENGTH_SHORT).show();
                    return;
                }
                v.setEnabled(false);
                v.setAlpha(.75f);
                t.setText(++next[0] + ".  " + text.get(at) + "  ✓");
                if (next[0] == pick.length) celebrate(s, "order");
            });
        }
    }

    // ---------- sword drill: a class game ----------
    private int drillAt, drillRed, drillBlue;
    private int[] drillOrder;

    private void swordDrill() {
        LinearLayout col = scroll(screen("Sword Drill", "A class game  •  King James Version", Ui.SKY));
        // Keep the current countdown and revealed verse when the window rotates.
        final Data.Lesson[] lessons = data.lessons[book()];
        if (drillOrder == null || drillOrder.length != lessons.length) drillOrder = Games.mixed(lessons.length, random);
        final Data.Lesson l = lessons[drillOrder[drillAt % drillOrder.length]];
        note(col, "How to play", "Children hold up their closed Bibles. Call the verse, then say “Charge!” The first to find it stands and reads it aloud.");
        LinearLayout c = card(col, 10);
        TextView ref = Ui.heading(this, l.verseRef, 30);
        ref.setGravity(Gravity.CENTER);
        c.addView(ref, Ui.wide(this, 0));
        final TextView clock = Ui.heading(this, "30", 40);
        clock.setGravity(Gravity.CENTER);
        c.addView(clock, Ui.wide(this, 4));
        final TextView verse = Ui.text(this, "", 19, Ui.NAVY);
        c.addView(verse, Ui.wide(this, 4));
        final int[] left = {0};
        final Runnable[] tick = new Runnable[1];
        tick[0] = () -> {
            if (!clock.isAttachedToWindow()) return;   // the screen was closed
            clock.setText(left[0] == 0 ? "Time!" : String.valueOf(left[0]));
            if (left[0]-- > 0) clock.postDelayed(tick[0], 1000);
        };
        col.addView(Ui.button(this, "Charge!", Ui.CORAL, v -> {
            clock.removeCallbacks(tick[0]);
            left[0] = 30;
            tick[0].run();
        }), Ui.wide(this, 10));
        col.addView(Ui.button(this, "Show the verse", Ui.WHITE, v -> {
            clock.removeCallbacks(tick[0]);
            verse.setText(quoted("", l.verse, l.verseRed, ""));
        }), Ui.wide(this, 8));
        LinearLayout row = Ui.row(this);
        final Button red = Ui.button(this, "Red +1  (" + drillRed + ")", Ui.BERRY, null);
        red.setOnClickListener(v -> red.setText("Red +1  (" + ++drillRed + ")"));
        final Button blue = Ui.button(this, "Blue +1  (" + drillBlue + ")", Ui.SKY, null);
        blue.setOnClickListener(v -> blue.setText("Blue +1  (" + ++drillBlue + ")"));
        row.addView(red, Ui.share(this, 4));
        row.addView(blue, Ui.share(this, 4));
        col.addView(row, Ui.wide(this, 8));
        col.addView(Ui.button(this, "Next verse ›", Ui.LEAF, v -> {
            drillAt++;
            again();
        }), Ui.wide(this, 8));
        col.addView(Ui.button(this, "Reset the scores", Ui.WHITE, v -> {
            drillRed = drillBlue = 0;
            again();
        }), Ui.wide(this, 8));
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
            if (i % 4 == 0) {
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
            if (++count[0] == s.words.length) celebrate(s, "words");
        });
        LinearLayout side = split(body, view);
        side.addView(Ui.text(this, "Drag across a word, or tap its first and last letters.", 14, Ui.SOFT));
        side.addView(list, Ui.wide(this, 6));
    }

    private void verse(final Data.Story s) {
        LinearLayout col = scroll(screen("Fill in the Verse", s.title, Ui.SUN));
        // Every place the word appears is blanked, so the verse never shows the answer.
        final String gap = Pattern.compile("\\b" + Pattern.quote(s.blank) + "\\b").matcher(s.kjv).replaceAll("______");
        LinearLayout c = card(col, 8);
        final TextView t = Ui.text(this, "", 22, Ui.NAVY);
        words(t, said(gap, s.red), s.book());
        c.addView(t);
        c.addView(Ui.text(this, s.vref + " (KJV)", 14, Ui.SOFT), Ui.wide(this, 8));
        List<String> options = new ArrayList<>();
        Collections.addAll(options, s.choices);
        Collections.shuffle(options);
        for (final String option : options) {
            final Button b = Ui.button(this, option, Ui.SKY, null);
            b.setOnClickListener(v -> {
                if (option.equals(s.blank)) {
                    words(t, said(s.kjv, s.red), s.book());
                    Ui.paint(b, this, Ui.LEAF);
                    celebrate(s, "verse");
                } else {
                    Ui.paint(b, this, Ui.CORAL);
                    Toast.makeText(this, "Try again!", Toast.LENGTH_SHORT).show();
                }
            });
            col.addView(b, Ui.wide(this, 10));
        }
    }

    private void quiz(final Data.Story s) {
        final LinearLayout col = scroll(screen("Quiz", s.title, Ui.SKY));
        question(s, col, 0, 0);
    }

    private void question(final Data.Story s, final LinearLayout col, final int at, final int score) {
        col.removeAllViews();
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
        words(t, q.q, s.book());
        c.addView(t, Ui.wide(this, 4));
        final List<String> options = new ArrayList<>();
        Collections.addAll(options, q.answers);
        Collections.shuffle(options);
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
                    feedback.setText("Yes! See " + q.where + ".");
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

    private File ink(Data.Story s) { return new File(getFilesDir(), "journal_" + s.no + "_ink.png"); }

    private static void save(Bitmap b, File file) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file)) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private void journal(final Data.Story s) {
        LinearLayout col = scroll(screen("My Journal", s.title, Ui.LEAF));
        col.setFocusableInTouchMode(true);   // keeps the keyboard closed until the child taps the box
        col.requestFocus();
        final String[] sticker = {prefs.getString("j_" + s.no + "_sticker", "star")};
        final String savedText = prefs.getString("j_" + s.no + "_text", "");

        LinearLayout v = card(col, 10);
        v.addView(Ui.text(this, "My memory verse", 13, Ui.SOFT));
        TextView verse = Ui.text(this, "", 18, Ui.NAVY);
        words(verse, said(s.kjv, s.red), s.book());
        v.addView(verse);
        v.addView(Ui.text(this, s.vref + " (KJV)", 13, Ui.SOFT));

        LinearLayout d = card(col, 10);
        d.addView(Ui.heading(this, "My drawing and stickers", 17));
        File from = ink(s).exists() ? ink(s) : drawing(s);
        Bitmap earlier = from.exists() ? BitmapFactory.decodeFile(from.getPath()) : null;
        final DrawPadView pad = new DrawPadView(this, earlier, prefs.getString("j_" + s.no + "_placed", ""));
        pad.setBackground(Ui.round(0xFFC9D2F0, dp(8)));
        d.addView(pad, Ui.wide(this, 6));
        d.addView(Ui.text(this, "Tap a sticker to put it on your page, then drag it where you like. Drag it off the page to take it away.", 14, Ui.SOFT), Ui.wide(this, 6));
        LinearLayout row = null;
        for (int i = 0; i < STICKERS.length; i++) {
            if (i % 4 == 0) {
                row = Ui.row(this);
                d.addView(row, Ui.wide(this, 4));
            }
            final String name = STICKERS[i];
            LinearLayout h = Ui.column(this);
            h.setPadding(dp(4), dp(4), dp(4), dp(4));
            h.setBackground(Ui.round(0xFFF2F4FA, dp(14)));
            h.addView(ArtView.icon(this, name), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(44)));
            h.setContentDescription("Add " + name + " sticker");
            h.setClickable(true);
            h.setFocusable(true);
            h.setOnClickListener(x -> { sticker[0] = name; pad.add(name); });
            row.addView(h, Ui.share(this, 2));
        }
        LinearLayout inks = null;
        int[] colours = {0xFF1F2A56, 0xFFE5484D, 0xFFFF9D42, 0xFFFFD84D, 0xFF5BBF6A, 0xFF4FB3E8, 0xFF8B6FD6, 0xFF8A5226};
        String[] inkNames = {"Dark blue", "Red", "Orange", "Yellow", "Green", "Blue", "Purple", "Brown"};
        for (int i = 0; i < colours.length; i++) {
            if (i % 4 == 0) { inks = Ui.row(this); d.addView(inks, Ui.wide(this, 8)); }
            final int colour = colours[i];
            View dot = new View(this);
            dot.setBackground(Ui.round(colour, dp(22)));
            dot.setContentDescription(inkNames[i]);
            dot.setOnClickListener(x -> pad.colour = colour);
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
            p.setMargins(dp(3), 0, dp(3), 0);
            inks.addView(dot, p);
        }
        LinearLayout tools = Ui.row(this);
        tools.addView(Ui.button(this, "Remove sticker", Ui.WHITE, x -> pad.removeSticker()), Ui.share(this, 3));
        tools.addView(Ui.button(this, "Clear page", Ui.WHITE, x -> pad.clear()), Ui.share(this, 3));
        d.addView(tools, Ui.wide(this, 8));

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
                try {
                    save(pad.ink(), ink(s));
                    save(pad.snapshot(), drawing(s));
                } catch (IOException e) {
                    Toast.makeText(this, "The drawing could not be saved.", Toast.LENGTH_LONG).show();
                    return;
                }
            }
            prefs.edit().putString("j_" + s.no + "_sticker", sticker[0]).putString("j_" + s.no + "_placed", pad.placed()).putString("j_" + s.no + "_text", text.toString().trim()).apply();
            done(s, "journal");
            Toast.makeText(this, "Saved in your journal.", Toast.LENGTH_SHORT).show();
            back();
        }), Ui.wide(this, 12));
    }

    private void journalBook() {
        LinearLayout col = tabScreen(3, "My walk through the Bible", "My Journal");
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
            names.addView(Ui.text(this, s.where, 13, Ui.SOFT));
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
