package com.sidelinefamily.football;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;

/**
 * On-device native SQLite database for offline-first scoreboards, active game autosave,
 * family athletes, and imported NFL / NCAA D1-D3 players.
 */
public final class SidelineDatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "sideline_family_native.db";
    private static final int DB_VERSION = 1;

    public static final class SavedGameSummary {
        public final long id;
        public final String title;
        public final String levelId;
        public final String status;
        public final String awayName;
        public final int awayScore;
        public final String homeName;
        public final int homeScore;
        public final String stateJson;
        public final long updatedAt;

        public SavedGameSummary(
                long id,
                String title,
                String levelId,
                String status,
                String awayName,
                int awayScore,
                String homeName,
                int homeScore,
                String stateJson,
                long updatedAt) {
            this.id = id;
            this.title = title;
            this.levelId = levelId;
            this.status = status;
            this.awayName = awayName;
            this.awayScore = awayScore;
            this.homeName = homeName;
            this.homeScore = homeScore;
            this.stateJson = stateJson;
            this.updatedAt = updatedAt;
        }
    }

    public SidelineDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
                "CREATE TABLE IF NOT EXISTS saved_games ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "title TEXT NOT NULL, "
                        + "level_id TEXT NOT NULL, "
                        + "status TEXT NOT NULL, "
                        + "away_name TEXT NOT NULL, "
                        + "away_score INTEGER NOT NULL, "
                        + "home_name TEXT NOT NULL, "
                        + "home_score INTEGER NOT NULL, "
                        + "state_json TEXT NOT NULL, "
                        + "updated_at INTEGER NOT NULL)");

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS active_session ("
                        + "slot INTEGER PRIMARY KEY, "
                        + "state_json TEXT NOT NULL, "
                        + "updated_at INTEGER NOT NULL)");

        db.execSQL(
                "CREATE TABLE IF NOT EXISTS family_players ("
                        + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                        + "name TEXT NOT NULL, "
                        + "jersey TEXT NOT NULL, "
                        + "position TEXT NOT NULL, "
                        + "unit TEXT NOT NULL, "
                        + "side TEXT NOT NULL, "
                        + "level_id TEXT NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        onCreate(db);
    }

    public void saveActiveDraft(GameState state) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("slot", 1);
            cv.put("state_json", state.toJsonString());
            cv.put("updated_at", System.currentTimeMillis());
            db.insertWithOnConflict("active_session", null, cv, SQLiteDatabase.CONFLICT_REPLACE);
        } catch (Exception ignored) {
        }
    }

    public GameState loadActiveDraftOrNull() {
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(
                    "active_session",
                    new String[] {"state_json"},
                    "slot = 1",
                    null,
                    null,
                    null,
                    null);
            if (c != null && c.moveToFirst()) {
                return GameState.fromJsonString(c.getString(0));
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    public long upsertSavedGame(GameState g) {
        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();
        ContentValues cv = new ContentValues();
        cv.put("title", g.title);
        cv.put("level_id", g.levelId);
        cv.put("status", g.status);
        cv.put("away_name", g.awayName);
        cv.put("away_score", g.awayScore);
        cv.put("home_name", g.homeName);
        cv.put("home_score", g.homeScore);
        cv.put("updated_at", now);

        if (g.sqliteId > 0) {
            cv.put("state_json", g.toJsonString());
            int rows = db.update("saved_games", cv, "id = ?", new String[] {String.valueOf(g.sqliteId)});
            if (rows > 0) {
                saveActiveDraft(g);
                return g.sqliteId;
            }
        }
        cv.put("state_json", g.toJsonString());
        long id = db.insert("saved_games", null, cv);
        g.sqliteId = id;
        // Re-save JSON with assigned sqliteId
        ContentValues patch = new ContentValues();
        patch.put("state_json", g.toJsonString());
        db.update("saved_games", patch, "id = ?", new String[] {String.valueOf(id)});
        saveActiveDraft(g);
        return id;
    }

    public List<SavedGameSummary> listSavedGames() {
        List<SavedGameSummary> out = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(
                    "saved_games",
                    new String[] {
                        "id", "title", "level_id", "status",
                        "away_name", "away_score", "home_name", "home_score",
                        "state_json", "updated_at"
                    },
                    null,
                    null,
                    null,
                    null,
                    "updated_at DESC",
                    "100");
            if (c != null) {
                while (c.moveToNext()) {
                    out.add(new SavedGameSummary(
                            c.getLong(0),
                            c.getString(1),
                            c.getString(2),
                            c.getString(3),
                            c.getString(4),
                            c.getInt(5),
                            c.getString(6),
                            c.getInt(7),
                            c.getString(8),
                            c.getLong(9)));
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void deleteSavedGame(long id) {
        try {
            getWritableDatabase().delete("saved_games", "id = ?", new String[] {String.valueOf(id)});
        } catch (Exception ignored) {
        }
    }

    public long insertFamilyPlayer(GameState.RosterPlayer player) {
        try {
            SQLiteDatabase db = getWritableDatabase();
            ContentValues cv = new ContentValues();
            cv.put("name", player.name);
            cv.put("jersey", player.jersey);
            cv.put("position", player.position);
            cv.put("unit", player.unit);
            cv.put("side", player.side);
            cv.put("level_id", player.levelId);
            return db.insert("family_players", null, cv);
        } catch (Exception e) {
            return -1;
        }
    }

    public List<GameState.RosterPlayer> listFamilyPlayers() {
        List<GameState.RosterPlayer> out = new ArrayList<>();
        Cursor c = null;
        try {
            SQLiteDatabase db = getReadableDatabase();
            c = db.query(
                    "family_players",
                    new String[] {"id", "name", "jersey", "position", "unit", "side", "level_id"},
                    null,
                    null,
                    null,
                    null,
                    "name COLLATE NOCASE ASC",
                    "250");
            if (c != null) {
                while (c.moveToNext()) {
                    out.add(new GameState.RosterPlayer(
                            c.getLong(0),
                            c.getString(1),
                            c.getString(2),
                            c.getString(3),
                            c.getString(4),
                            c.getString(5),
                            c.getString(6)));
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }
        return out;
    }

    public void deleteFamilyPlayer(long id) {
        try {
            getWritableDatabase().delete("family_players", "id = ?", new String[] {String.valueOf(id)});
        } catch (Exception ignored) {
        }
    }

    public void updateFamilyPlayerLevelId(long id, String nextLevelId) {
        if (nextLevelId == null || nextLevelId.trim().isEmpty()) return;
        try {
            ContentValues cv = new ContentValues();
            cv.put("level_id", nextLevelId.trim());
            getWritableDatabase().update("family_players", cv, "id = ?", new String[] {String.valueOf(id)});
        } catch (Exception ignored) {
        }
    }

    public void clearAllSavedGames() {
        try {
            getWritableDatabase().delete("saved_games", null, null);
        } catch (Exception ignored) {
        }
    }
}
