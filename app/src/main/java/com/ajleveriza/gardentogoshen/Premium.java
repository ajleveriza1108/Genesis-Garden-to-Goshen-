package com.ajleveriza.gardentogoshen;

import android.content.SharedPreferences;

/**
 * What is free and what is premium.
 * Free for every child: every story, the Bible passage, the memory verse, the quiz, My Journal and one game per story.
 * The free game changes from story to story, so a child meets every kind of game.
 * Premium: all the other games, the lesson planners and the printable PDF lessons.
 */
final class Premium {
    private Premium() { }

    /** Turn on when Google Play billing is added. Until then everything is open, and Grown-ups can preview the free app. */
    static final boolean SELLING = false;

    private static final String[] ALWAYS_FREE = {"read", "quiz", "journal"};
    /** The games that take turns being the free one. */
    static final String[] GAMES = {"verse", "match", "maze", "words", "color", "trace", "order", "scramble", "jigsaw", "felt"};

    static boolean owned(SharedPreferences p) {
        return SELLING ? p.getBoolean("premium", false) : !p.getBoolean("preview_free", false);
    }

    /** The free game of the story at this place in the whole list. */
    static String freeGame(int storyIndex) {
        return GAMES[Math.abs(storyIndex) % GAMES.length];
    }

    static boolean open(SharedPreferences p, int storyIndex, String key) {
        if (owned(p)) return true;
        for (String k : ALWAYS_FREE) if (k.equals(key)) return true;
        return key.equals(freeGame(storyIndex));
    }
}
