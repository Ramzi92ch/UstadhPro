
package com.ustadhpro.app;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "UstadhProPro.db";
    private static final int DATABASE_VERSION = 5;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE schools (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "address TEXT," +
                "phone TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP)");

        db.execSQL("CREATE TABLE school_levels (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "name TEXT NOT NULL," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "UNIQUE(school_id, name)," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE groups_table (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "level TEXT NOT NULL," +
                "group_name TEXT NOT NULL," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "name TEXT NOT NULL," +
                "phone TEXT," +
                "notes TEXT," +
                "level TEXT," +
                "session_price REAL DEFAULT 0," +
                "guardian_phone TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE group_students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "student_id INTEGER NOT NULL," +
                "UNIQUE(group_id, student_id)," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE group_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "session_number INTEGER NOT NULL," +
                "session_date TEXT NOT NULL," +
                "start_time TEXT," +
                "end_time TEXT," +
                "present_count INTEGER DEFAULT 0," +
                "absent_count INTEGER DEFAULT 0," +
                "price_per_student REAL DEFAULT 0," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "UNIQUE(group_id, session_number)," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE group_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE individual_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "session_number INTEGER NOT NULL," +
                "session_date TEXT NOT NULL," +
                "start_time TEXT," +
                "end_time TEXT," +
                "amount REAL DEFAULT 0," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "UNIQUE(student_id, session_number)," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE individual_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        createAgendaTable(db);
        createIndexes(db);
    }

    private void createAgendaTable(SQLiteDatabase db) {

        createAgendaSeriesTable(db);

        db.execSQL("CREATE TABLE IF NOT EXISTS agenda_tasks (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "title TEXT NOT NULL," +
                "task_date TEXT NOT NULL," +
                "start_time TEXT," +
                "end_time TEXT," +
                "school_id INTEGER," +
                "notes TEXT," +
                "is_completed INTEGER NOT NULL DEFAULT 0," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "series_id INTEGER," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE SET NULL," +
                "FOREIGN KEY(series_id) REFERENCES agenda_series(id) ON DELETE SET NULL)");
    }

    private void createAgendaSeriesTable(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE IF NOT EXISTS agenda_series (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +

                "title TEXT NOT NULL," +

                "start_date TEXT NOT NULL," +

                "repeat_type TEXT NOT NULL," +

                "week_days TEXT," +

                "end_date TEXT," +

                "start_time TEXT," +

                "end_time TEXT," +

                "school_id INTEGER," +

                "notes TEXT," +

                "is_active INTEGER NOT NULL DEFAULT 1," +

                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +

                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE SET NULL)");
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE students ADD COLUMN level TEXT");
            db.execSQL("ALTER TABLE students ADD COLUMN session_price REAL DEFAULT 0");
            db.execSQL("ALTER TABLE students ADD COLUMN guardian_phone TEXT");
        }

        if (oldVersion < 3) {

            db.execSQL("CREATE TABLE IF NOT EXISTS school_levels (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "school_id INTEGER NOT NULL," +
                    "name TEXT NOT NULL," +
                    "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                    "UNIQUE(school_id, name)," +
                    "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

            db.execSQL("INSERT OR IGNORE INTO school_levels (school_id, name) " +
                    "SELECT DISTINCT school_id, level FROM groups_table " +
                    "WHERE level IS NOT NULL AND TRIM(level) != ''");

            db.execSQL("ALTER TABLE individual_sessions " +
                    "ADD COLUMN session_number INTEGER");

            db.execSQL("UPDATE individual_sessions SET session_number = (" +
                    "SELECT COUNT(*) FROM individual_sessions AS previous " +
                    "WHERE previous.student_id = individual_sessions.student_id " +
                    "AND previous.id <= individual_sessions.id)");

            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS " +
                    "idx_individual_session_number " +
                    "ON individual_sessions(student_id, session_number)");
        }

        if (oldVersion < 4) {
            createAgendaTable(db);
        }

        if (oldVersion < 5) {

            createAgendaSeriesTable(db);

            db.execSQL("ALTER TABLE agenda_tasks " +
                    "ADD COLUMN series_id INTEGER " +
                    "REFERENCES agenda_series(id) ON DELETE SET NULL");
        }

        createIndexes(db);
    }

    private void createIndexes(SQLiteDatabase db) {

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_groups_school " +
                "ON groups_table(school_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_students_school " +
                "ON students(school_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sessions_group " +
                "ON group_sessions(group_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_individual_student " +
                "ON individual_sessions(student_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_individual_payments_student " +
                "ON individual_payments(student_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_agenda_date " +
                "ON agenda_tasks(task_date, start_time)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_agenda_school " +
                "ON agenda_tasks(school_id)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_agenda_series " +
                "ON agenda_tasks(series_id, task_date)");

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_agenda_series_active " +
                "ON agenda_series(is_active, start_date, end_date)");
    }
}
