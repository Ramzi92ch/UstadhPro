package com.ustadhpro.app;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.content.Intent;
import android.widget.Toast;

import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ExportHelper {

    private final Activity activity;
    private final DatabaseHelper helper;

    private static final int CREATE_FILE_REQUEST = 701;

    private String exportContent = "";
    private String exportName = "UstadhPro_Export.csv";

    public ExportHelper(Activity activity) {
        this.activity = activity;
        this.helper = new DatabaseHelper(activity);
    }

    public void exportSchools() {
        exportTable(
                "schools",
                new String[]{"id", "name", "address", "phone", "created_at"},
                "المؤسسات",
                "UstadhPro_Schools.csv"
        );
    }

    public void exportGroups() {
        exportTable(
                "groups_table",
                new String[]{"id", "school_id", "level", "group_name", "created_at"},
                "الأفواج",
                "UstadhPro_Groups.csv"
        );
    }

    public void exportStudents() {
        exportTable(
                "students",
                new String[]{"id", "school_id", "name", "phone", "notes", "created_at"},
                "التلاميذ",
                "UstadhPro_Students.csv"
        );
    }

    public void exportGroupSessions() {
        exportTable(
                "group_sessions",
                new String[]{
                        "id", "group_id", "session_number",
                        "session_date", "start_time", "end_time",
                        "present_count", "absent_count",
                        "price_per_student", "notes"
                },
                "الحصص الجماعية",
                "UstadhPro_Group_Sessions.csv"
        );
    }

    public void exportGroupPayments() {
        exportTable(
                "group_payments",
                new String[]{
                        "id", "group_id", "amount",
                        "payment_date", "notes"
                },
                "مدفوعات الأفواج",
                "UstadhPro_Group_Payments.csv"
        );
    }

    public void exportIndividualSessions() {
        exportTable(
                "individual_sessions",
                new String[]{
                        "id", "student_id", "session_date",
                        "start_time", "end_time", "amount", "notes"
                },
                "الحصص الفردية",
                "UstadhPro_Individual_Sessions.csv"
        );
    }

    public void exportIndividualPayments() {
        exportTable(
                "individual_payments",
                new String[]{
                        "id", "student_id", "amount",
                        "payment_date", "notes"
                },
                "مدفوعات التلاميذ",
                "UstadhPro_Individual_Payments.csv"
        );
    }

    public void exportAll() {

        StringBuilder csv = new StringBuilder();

        appendTable(csv, "المؤسسات", "schools",
                new String[]{"id", "name", "address", "phone", "created_at"});

        appendTable(csv, "الأفواج", "groups_table",
                new String[]{"id", "school_id", "level", "group_name", "created_at"});

        appendTable(csv, "التلاميذ", "students",
                new String[]{"id", "school_id", "name", "phone", "notes", "created_at"});

        appendTable(csv, "الحصص الجماعية", "group_sessions",
                new String[]{
                        "id", "group_id", "session_number",
                        "session_date", "start_time", "end_time",
                        "present_count", "absent_count",
                        "price_per_student", "notes"
                });

        appendTable(csv, "مدفوعات الأفواج", "group_payments",
                new String[]{"id", "group_id", "amount", "payment_date", "notes"});

        appendTable(csv, "الحصص الفردية", "individual_sessions",
                new String[]{
                        "id", "student_id", "session_date",
                        "start_time", "end_time", "amount", "notes"
                });

        appendTable(csv, "مدفوعات التلاميذ", "individual_payments",
                new String[]{"id", "student_id", "amount", "payment_date", "notes"});

        exportContent = csv.toString();
        exportName = "UstadhPro_Full_Export.csv";

        createFile();
    }

    private void exportTable(
            String table,
            String[] columns,
            String title,
            String fileName) {

        StringBuilder csv = new StringBuilder();

        appendTable(csv, title, table, columns);

        exportContent = csv.toString();
        exportName = fileName;

        createFile();
    }

    private void appendTable(
            StringBuilder csv,
            String title,
            String table,
            String[] columns) {

        csv.append(escape(title)).append("\n");

        for (int i = 0; i < columns.length; i++) {
            csv.append(escape(columns[i]));

            if (i < columns.length - 1) {
                csv.append(",");
            }
        }

        csv.append("\n");

        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor cursor = null;

        try {
            StringBuilder query = new StringBuilder("SELECT ");

            for (int i = 0; i < columns.length; i++) {
                query.append("\"").append(columns[i]).append("\"");

                if (i < columns.length - 1) {
                    query.append(",");
                }
            }

            query.append(" FROM \"").append(table).append("\"");

            cursor = db.rawQuery(query.toString(), null);

            while (cursor.moveToNext()) {

                for (int i = 0; i < columns.length; i++) {

                    String value = cursor.isNull(i)
                            ? ""
                            : cursor.getString(i);

                    csv.append(escape(value));

                    if (i < columns.length - 1) {
                        csv.append(",");
                    }
                }

                csv.append("\n");
            }

        } catch (Exception e) {

            csv.append("Export error: ")
                    .append(escape(e.getMessage()))
                    .append("\n");

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        csv.append("\n\n");
    }

    private String escape(String value) {

        if (value == null) {
            return "\"\"";
        }

        String safe = value
                .replace("\"", "\"\"")
                .replace("\r", " ")
                .replace("\n", " ");

        return "\"" + safe + "\"";
    }

    private void createFile() {

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_TITLE, exportName);

        activity.startActivityForResult(intent, CREATE_FILE_REQUEST);
    }

    public void onActivityResult(int requestCode, int resultCode, Intent data) {

        if (requestCode != CREATE_FILE_REQUEST) {
            return;
        }

        if (resultCode != Activity.RESULT_OK || data == null) {
            return;
        }

        Uri uri = data.getData();

        if (uri == null) {
            return;
        }

        writeFile(uri);
    }

    private void writeFile(Uri uri) {

        try {

            OutputStream output = activity
                    .getContentResolver()
                    .openOutputStream(uri);

            if (output == null) {
                throw new Exception("تعذر فتح الملف");
            }

            BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(
                            output,
                            StandardCharsets.UTF_8
                    )
            );

            writer.write('\uFEFF');
            writer.write(exportContent);
            writer.flush();
            writer.close();

            Toast.makeText(
                    activity,
                    "تم تصدير البيانات بنجاح",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                    activity,
                    "فشل التصدير: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
