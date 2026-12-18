package io.github.solutions418.okaunflips;

import android.content.Context;
import android.util.AtomicFile;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Holds the current game and history and saves them to the app's private files. */
final class Store {
    private static final String TAG = "OkaunFlips";
    /** The coin every screen flips. Tests swap in a scripted one. */
    static Coin coin = Coin.FAIR;
    private static Store instance;

    private final File dir;
    private Game game;
    private History history;

    static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c.getApplicationContext().getFilesDir());
        return instance;
    }

    /** For tests: forget the loaded state so the next get() reads the files again. */
    static synchronized void reset() {
        instance = null;
    }

    private Store(File dir) {
        this.dir = dir;
        game = loadGame();
        history = loadHistory();
    }

    Game game() {
        return game;
    }

    History history() {
        return history;
    }

    /** Saves the current game. Call after every change. */
    void save() {
        AtomicFile f = new AtomicFile(new File(dir, "game.properties"));
        FileOutputStream out = null;
        try {
            out = f.startWrite();
            game.encode().store(out, null);
            f.finishWrite(out);
        } catch (IOException e) {
            Log.e(TAG, "Saving game failed", e);
            if (out != null) f.failWrite(out);
        }
    }

    void saveHistory() {
        AtomicFile f = new AtomicFile(new File(dir, "history.txt"));
        FileOutputStream out = null;
        try {
            out = f.startWrite();
            Writer w = new OutputStreamWriter(out, StandardCharsets.UTF_8);
            history.write(w);
            f.finishWrite(out);
        } catch (IOException e) {
            Log.e(TAG, "Saving history failed", e);
            if (out != null) f.failWrite(out);
        }
    }

    /**
     * Ends the current game: saves it to history if anything was flipped, and starts a new one
     * that keeps Okaun's base and the Krark's Thumb setting. Returns true if it was saved.
     */
    boolean newGame(long now) {
        boolean keep = game.gameStats().flips > 0;
        if (keep) {
            history.add(game.finish(now));
            saveHistory();
        }
        Game next = new Game(now);
        next.thumb = game.thumb;
        next.basePower = game.basePower;
        next.baseToughness = game.baseToughness;
        game = next;
        save();
        return keep;
    }

    void deleteGame(long startedAt) {
        if (history.delete(startedAt)) saveHistory();
    }

    private Game loadGame() {
        AtomicFile f = new AtomicFile(new File(dir, "game.properties"));
        try (FileInputStream in = f.openRead()) {
            Properties p = new Properties();
            p.load(in);
            return Game.decode(p);
        } catch (FileNotFoundException e) {
            return new Game(System.currentTimeMillis());
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Game file unreadable; starting a new game", e);
            return new Game(System.currentTimeMillis());
        }
    }

    private History loadHistory() {
        File file = new File(dir, "history.txt");
        AtomicFile f = new AtomicFile(file);
        try (FileInputStream in = f.openRead()) {
            return History.read(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (FileNotFoundException e) {
            return new History();
        } catch (IOException | RuntimeException e) {
            // Keep the unreadable file rather than overwrite it.
            Log.e(TAG, "History file unreadable; set aside", e);
            file.renameTo(new File(dir, "history-unreadable-" + System.currentTimeMillis() + ".txt"));
            return new History();
        }
    }
}
