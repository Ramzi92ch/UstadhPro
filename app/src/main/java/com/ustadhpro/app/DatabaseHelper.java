
package com.ustadhpro.app;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "UstadhPro.db";
    private static final int DATABASE_VERSION = 1;

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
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
                "group_name TEXT NOT NULL," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "name TEXT NOT NULL," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE group_students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "student_id INTEGER NOT NULL," +
                "UNIQUE(group_id, student_id))");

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
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE group_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        db.execSQL("CREATE TABLE individual_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "session_date TEXT NOT NULL," +
                "amount REAL NOT NULL," +
                "notes TEXT)");

        db.execSQL("CREATE TABLE individual_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT)");

        db.execSQL("CREATE INDEX idx_groups_school ON groups_table(school_id)");
        db.execSQL("CREATE INDEX idx_sessions_group ON group_sessions(group_id)");
        db.execSQL("CREATE INDEX idx_payments_group ON group_payments(group_id)");
        db.execSQL("CREATE INDEX idx_students_school ON students(school_id)");

        db.execSQL("INSERT INTO schools(name) VALUES('مدرسة الروسي')");
        db.execSQL("INSERT INTO schools(name) VALUES('مدرسة سارة')");
        db.execSQL("INSERT INTO schools(name) VALUES('مدرسة الأمير الصغير')");
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {
        // تتم إضافة التحديثات المستقبلية دون حذف البيانات.
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }
}
