

package com.ustadhpro.app;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "UstadhProPro.db";
    private static final int DATABASE_VERSION = 1;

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

        // المؤسسات
        db.execSQL("CREATE TABLE schools (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "address TEXT," +
                "phone TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP)");

        // الأفواج
        db.execSQL("CREATE TABLE groups_table (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "level TEXT NOT NULL," +
                "group_name TEXT NOT NULL," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        // التلاميذ
        db.execSQL("CREATE TABLE students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "school_id INTEGER NOT NULL," +
                "name TEXT NOT NULL," +
                "phone TEXT," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(school_id) REFERENCES schools(id) ON DELETE CASCADE)");

        // ربط التلاميذ بالأفواج
        db.execSQL("CREATE TABLE group_students (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "student_id INTEGER NOT NULL," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE," +
                "UNIQUE(group_id, student_id))");

        // الحصص الجماعية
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
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE," +
                "UNIQUE(group_id, session_number))");

        // مدفوعات الأفواج
        db.execSQL("CREATE TABLE group_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "group_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(group_id) REFERENCES groups_table(id) ON DELETE CASCADE)");

        // الحصص الفردية
        db.execSQL("CREATE TABLE individual_sessions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "session_date TEXT NOT NULL," +
                "start_time TEXT," +
                "end_time TEXT," +
                "amount REAL DEFAULT 0," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        // مدفوعات التلاميذ الفردية
        db.execSQL("CREATE TABLE individual_payments (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "student_id INTEGER NOT NULL," +
                "amount REAL NOT NULL," +
                "payment_date TEXT NOT NULL," +
                "notes TEXT," +
                "created_at TEXT DEFAULT CURRENT_TIMESTAMP," +
                "FOREIGN KEY(student_id) REFERENCES students(id) ON DELETE CASCADE)");

        // الفهارس لتحسين سرعة البحث
        db.execSQL("CREATE INDEX idx_groups_school ON groups_table(school_id)");
        db.execSQL("CREATE INDEX idx_students_school ON students(school_id)");
        db.execSQL("CREATE INDEX idx_group_sessions_group ON group_sessions(group_id)");
        db.execSQL("CREATE INDEX idx_group_payments_group ON group_payments(group_id)");
        db.execSQL("CREATE INDEX idx_individual_sessions_student ON individual_sessions(student_id)");
        db.execSQL("CREATE INDEX idx_individual_payments_student ON individual_payments(student_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // تتم إضافة تحديثات قاعدة البيانات هنا مستقبلاً.
    }
}
