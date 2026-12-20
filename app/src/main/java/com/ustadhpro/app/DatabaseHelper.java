
package com.ustadhpro.app;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "UstadhPro.db";
    private static final int DATABASE_VERSION = 3;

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
                "name TEXT NOT NULL)");

        db.execSQL("CREATE TABLE groups_table (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "level TEXT NOT NULL," +
                "group_name TEXT NOT NULL DEFAULT 'الفوج 1'," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        createRemainingTables(db);
        insertDefaultSchools(db);
    }

    private void createRemainingTables(SQLiteDatabase db) {

        db.execSQL("CREATE TABLE IF NOT EXISTS students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "name TEXT NOT NULL," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS group_students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "student_id INTEGER NOT NULL," +
                "UNIQUE(group_id, student_id)," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS group_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "session_date TEXT NOT NULL," +
                "start_time TEXT," +
                "end_time TEXT," +
                "present_count INTEGER DEFAULT 0," +
                "absent_count INTEGER DEFAULT 0," +
                "price_per_student REAL NOT NULL DEFAULT 0," +
                "notes TEXT," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS group_attendance (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "session_id INTEGER NOT NULL," +
                "student_id INTEGER NOT NULL," +
                "status TEXT NOT NULL," +
                "UNIQUE(session_id, student_id)," +
                "FOREIGN KEY(session_id) REFERENCES group_sessions(id) ON DELETE CASCADE," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS group_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS individual_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "session_date TEXT NOT NULL," +
                "amount REAL NOT NULL," +
                "notes TEXT," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE IF NOT EXISTS individual_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");
    }

    private void insertDefaultSchools(SQLiteDatabase db) {

        String[] schools = {
                "مدرسة الروسي",
                "مدرسة سارة",
                "مدرسة الأمير الصغير"
        };

        for (String school : schools) {
            Cursor cursor = db.rawQuery(
                    "SELECT id FROM schools WHERE name = ?",
                    new String[]{school}
            );

            boolean exists = cursor.moveToFirst();
            cursor.close();

            if (!exists) {
                ContentValues values = new ContentValues();
                values.put("name", school);
                db.insert("schools", null, values);
            }
        }
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

        if (oldVersion < 2) {

            db.execSQL("CREATE TABLE IF NOT EXISTS group_students (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "group_id INTEGER NOT NULL," +
                    "student_id INTEGER NOT NULL," +
                    "UNIQUE(group_id, student_id)," +
                    "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE," +
                    "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

            db.execSQL("CREATE TABLE IF NOT EXISTS group_attendance (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "session_id INTEGER NOT NULL," +
                    "student_id INTEGER NOT NULL," +
                    "status TEXT NOT NULL," +
                    "UNIQUE(session_id, student_id)," +
                    "FOREIGN KEY(session_id) REFERENCES group_sessions(id) ON DELETE CASCADE," +
                    "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

            db.execSQL(
                    "ALTER TABLE group_sessions " +
                    "ADD COLUMN price_per_student REAL NOT NULL DEFAULT 0"
            );
        }

        if (oldVersion < 3) {
            db.execSQL(
                    "ALTER TABLE groups_table " +
                    "ADD COLUMN group_name TEXT NOT NULL DEFAULT 'الفوج 1'"
            );
        }

        createRemainingTables(db);
        insertDefaultSchools(db);
    }
}
