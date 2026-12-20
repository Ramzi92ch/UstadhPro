
package com.ustadhpro.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Environment;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

public class ExportHelper {

    private final DatabaseHelper helper;
    private final Context context;

    public ExportHelper(Context context) {
        this.context = context;
        helper = new DatabaseHelper(context);
    }

    public File exportGroups(long schoolId) throws IOException {
        return exportQuery(
                "groups",
                "SELECT level,group_name,created_at " +
                "FROM groups_table WHERE school_id=? ORDER BY level",
                new String[]{String.valueOf(schoolId)}
        );
    }

    public File exportStudents(long schoolId) throws IOException {
        return exportQuery(
                "students",
                "SELECT name,phone,notes,created_at " +
                "FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );
    }

    public File exportGroupSessions(long groupId)
            throws IOException {
        return exportQuery(
                "group_sessions",
                "SELECT session_number,session_date,start_time,end_time," +
                "present_count,absent_count,price_per_student,notes " +
                "FROM group_sessions WHERE group_id=? " +
                "ORDER BY session_number",
                new String[]{String.valueOf(groupId)}
        );
    }

    public File exportIndividualSessions(long studentId)
            throws IOException {
        return exportQuery(
                "individual_sessions",
                "SELECT session_date,start_time,end_time,amount,notes " +
                "FROM individual_sessions WHERE student_id=? " +
                "ORDER BY session_date",
                new String[]{String.valueOf(studentId)}
        );
    }

    public File exportGroupPayments(long groupId)
            throws IOException {
        return exportQuery(
                "group_payments",
                "SELECT amount,payment_date,notes " +
                "FROM group_payments WHERE group_id=? " +
                "ORDER BY payment_date",
                new String[]{String.valueOf(groupId)}
        );
    }

    public File exportIndividualPayments(long studentId)
            throws IOException {
        return exportQuery(
                "individual_payments",
                "SELECT amount,payment_date,notes " +
                "FROM individual_payments WHERE student_id=? " +
                "ORDER BY payment_date",
                new String[]{String.valueOf(studentId)}
        );
    }

    private File exportQuery(String name, String sql,
                             String[] args) throws IOException {

        File directory = new File(
                context.getExternalFilesDir(
                        Environment.DIRECTORY_DOCUMENTS
                ),
                "UstadhPro"
        );

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("تعذر إنشاء مجلد التصدير");
        }

        File file = new File(
                directory,
                name + "_" + System.currentTimeMillis() + ".csv"
        );

        SQLiteDatabase db = helper.getReadableDatabase();

        try (Cursor cursor = db.rawQuery(sql, args);
             FileWriter writer = new FileWriter(file)) {

            int columns = cursor.getColumnCount();

            for (int i = 0; i < columns; i++) {
                if (i > 0) writer.append(',');
                writer.append(csv(cursor.getColumnName(i)));
            }

            writer.append("\n");

            while (cursor.moveToNext()) {
                for (int i = 0; i < columns; i++) {
                    if (i > 0) writer.append(',');
                    writer.append(csv(cursor.getString(i)));
                }
                writer.append("\n");
            }

            writer.flush();
        }

        return file;
    }

    private String csv(String value) {
        if (value == null) return "\"\"";

        String escaped = value.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
