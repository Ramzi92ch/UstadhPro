
package com.ustadhpro.app;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ExportHelper {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    public ExportHelper(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    private File getExportDirectory() throws Exception {
        File base = context.getExternalFilesDir(
                Environment.DIRECTORY_DOCUMENTS
        );

        if (base == null) {
            throw new Exception("مساحة التخزين غير متاحة");
        }

        File directory = new File(base, "UstadhPro");

        if (!directory.exists() && !directory.mkdirs()) {
            throw new Exception("تعذر إنشاء مجلد التصدير");
        }

        return directory;
    }

    private String getDateSuffix() {
        return new SimpleDateFormat(
                "yyyy-MM-dd_HH-mm",
                Locale.US
        ).format(new Date());
    }

    private String escapeCSV(String value) {
        if (value == null) {
            return "";
        }

        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public File exportCSV(
            String title,
            String[] headers,
            String[][] rows
    ) throws Exception {

        File file = new File(
                getExportDirectory(),
                title + "_" + getDateSuffix() + ".csv"
        );

        try (OutputStreamWriter writer =
                     new OutputStreamWriter(
                             new FileOutputStream(file),
                             StandardCharsets.UTF_8
                     )) {

            writer.write('\uFEFF');

            if (headers != null) {
                for (int i = 0; i < headers.length; i++) {
                    if (i > 0) writer.write(",");
                    writer.write(escapeCSV(headers[i]));
                }
                writer.write("\n");
            }

            if (rows != null) {
                for (String[] row : rows) {
                    for (int i = 0; i < row.length; i++) {
                        if (i > 0) writer.write(",");
                        writer.write(escapeCSV(row[i]));
                    }
                    writer.write("\n");
                }
            }
        }

        return file;
    }

    public File exportPDF(
            String title,
            String[] headers,
            String[][] rows
    ) throws Exception {

        PdfDocument document = new PdfDocument();

        try {
            Paint paint = new Paint();
            paint.setTextSize(11);
            paint.setAntiAlias(true);

            int pageNumber = 1;
            int y = 55;

            PdfDocument.PageInfo pageInfo =
                    new PdfDocument.PageInfo.Builder(
                            595, 842, pageNumber
                    ).create();

            PdfDocument.Page page =
                    document.startPage(pageInfo);

            android.graphics.Canvas canvas = page.getCanvas();

            paint.setTextSize(18);
            paint.setFakeBoldText(true);
            canvas.drawText(title, 40, 35, paint);

            paint.setTextSize(10);
            paint.setFakeBoldText(false);

            if (headers != null) {
                canvas.drawText(
                        String.join(" | ", headers),
                        40, y, paint
                );
                y += 25;
            }

            if (rows != null) {
                for (String[] row : rows) {

                    if (y > 800) {
                        document.finishPage(page);

                        pageNumber++;

                        pageInfo =
                                new PdfDocument.PageInfo.Builder(
                                        595, 842, pageNumber
                                ).create();

                        page = document.startPage(pageInfo);
                        canvas = page.getCanvas();
                        y = 45;
                    }

                    String line = String.join(" | ", row);

                    if (line.length() > 90) {
                        line = line.substring(0, 90);
                    }

                    canvas.drawText(line, 40, y, paint);
                    y += 20;
                }
            }

            document.finishPage(page);

            File file = new File(
                    getExportDirectory(),
                    title + "_" + getDateSuffix() + ".pdf"
            );

            try (FileOutputStream output =
                         new FileOutputStream(file)) {
                document.writeTo(output);
            }

            return file;

        } finally {
            document.close();
        }
    }

    private File exportTable(
            String title,
            String table
    ) throws Exception {

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT * FROM " + table,
                null
        );

        try {
            int columnCount = cursor.getColumnCount();

            String[] headers = new String[columnCount];

            for (int i = 0; i < columnCount; i++) {
                headers[i] = cursor.getColumnName(i);
            }

            java.util.ArrayList<String[]> data =
                    new java.util.ArrayList<>();

            while (cursor.moveToNext()) {
                String[] row = new String[columnCount];

                for (int i = 0; i < columnCount; i++) {
                    row[i] = cursor.isNull(i)
                            ? ""
                            : cursor.getString(i);
                }

                data.add(row);
            }

            return exportCSV(
                    title,
                    headers,
                    data.toArray(new String[0][])
            );

        } finally {
            cursor.close();
        }
    }

    private void exportSafely(
            String title,
            String table
    ) {
        try {
            File file = exportTable(title, table);

            Toast.makeText(
                    context,
                    "تم التصدير بنجاح:\n" + file.getName(),
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            showError(e);
        }
    }

    public void exportAll() {
        try {
            String[] tables = {
                    "schools",
                    "groups_table",
                    "students",
                    "group_students",
                    "group_sessions",
                    "group_payments",
                    "individual_sessions",
                    "individual_payments"
            };

            for (String table : tables) {
                exportTable(table, table);
            }

            Toast.makeText(
                    context,
                    "تم تصدير جميع البيانات بنجاح",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {
            showError(e);
        }
    }

    public void exportSchools() {
        exportSafely("المؤسسات", "schools");
    }

    public void exportGroups() {
        exportSafely("الأفواج", "groups_table");
    }

    public void exportStudents() {
        exportSafely("التلاميذ", "students");
    }

    public void exportGroupSessions() {
        exportSafely("حصص الأفواج", "group_sessions");
    }

    public void exportGroupPayments() {
        exportSafely("مدفوعات الأفواج", "group_payments");
    }

    public void exportIndividualSessions() {
        exportSafely("الحصص الفردية", "individual_sessions");
    }

    public void exportIndividualPayments() {
        exportSafely("مدفوعات التلاميذ", "individual_payments");
    }

    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // محجوز للتوافق مع MainActivity.
    }

    private void showError(Exception e) {
        Toast.makeText(
                context,
                "فشل التصدير: " + e.getMessage(),
                Toast.LENGTH_LONG
        ).show();
    }
}
