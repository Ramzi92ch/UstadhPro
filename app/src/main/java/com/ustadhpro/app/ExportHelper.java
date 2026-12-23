package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ExportHelper {

    private final Context context;
    private final DatabaseHelper dbHelper;

    private final ArrayList<Uri> exportedUris =
            new ArrayList<>();

    // ألوان UstadhPro
    private final int navy =
            Color.rgb(15, 31, 60);

    private final int royalBlue =
            Color.rgb(35, 75, 135);

    private final int gold =
            Color.rgb(190, 150, 65);

    private final int lightBlue =
            Color.rgb(240, 244, 250);

    private final int paleGold =
            Color.rgb(250, 245, 232);

    private final int darkText =
            Color.rgb(35, 42, 55);

    private final int grayText =
            Color.rgb(105, 115, 130);

    private final int borderColor =
            Color.rgb(220, 226, 235);

    private final int white = Color.WHITE;

    public ExportHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // مجلد العمل المؤقت
    private File getExportDirectory() {

        File directory = new File(
                context.getExternalFilesDir(
                        Environment.DIRECTORY_DOCUMENTS
                ),
                "UstadhPro"
        );

        if (!directory.exists()) {
            directory.mkdirs();
        }

        return directory;
    }

    // تاريخ اليوم
    private String getToday() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    // بداية الشهر الحالي
    private String getMonthStart() {

        Calendar calendar = Calendar.getInstance();

        calendar.set(
                Calendar.DAY_OF_MONTH,
                1
        );

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    // اختيار التاريخ
    private void showDatePicker(
            TextView target,
            String initialDate
    ) {

        Calendar calendar = Calendar.getInstance();

        try {
            String[] parts = initialDate.split("-");

            calendar.set(
                    Integer.parseInt(parts[0]),
                    Integer.parseInt(parts[1]) - 1,
                    Integer.parseInt(parts[2])
            );

        } catch (Exception ignored) {
        }

        DatePickerDialog picker =
                new DatePickerDialog(
                        context,
                        (view, year, month, day) -> {

                            String value = String.format(
                                    Locale.US,
                                    "%04d-%02d-%02d",
                                    year,
                                    month + 1,
                                    day
                            );

                            target.setText(value);
                        },
                        calendar.get(Calendar.YEAR),
                        calendar.get(Calendar.MONTH),
                        calendar.get(Calendar.DAY_OF_MONTH)
                );

        picker.show();
    }

    // اسم آمن للملف
    private String safeFileName(String name) {

        if (name == null || name.trim().isEmpty()) {
            return "UstadhPro";
        }

        String result = name.replaceAll(
                "[\\\\/:*?\"<>|]",
                "_"
        );

        return result.trim();
    }
        // واجهة تصدير ملفات PDF
    public void showPdfExportDialog() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 25, 35, 15);

        TextView title = new TextView(context);
        title.setText("خيارات تصدير التقارير");
        title.setTextSize(16);
        title.setTextColor(navy);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        RadioGroup modes = new RadioGroup(context);
        modes.setOrientation(RadioGroup.VERTICAL);

        RadioButton oneSchool = new RadioButton(context);
        oneSchool.setText("تصدير مؤسسة واحدة في ملف مستقل");
        oneSchool.setId(1);

        RadioButton eachSchool = new RadioButton(context);
        eachSchool.setText("تصدير كل مؤسسة في ملف مستقل");
        eachSchool.setId(2);

        RadioButton allSchools = new RadioButton(context);
        allSchools.setText("تصدير جميع المؤسسات في ملف واحد");
        allSchools.setId(3);

        modes.addView(oneSchool);
        modes.addView(eachSchool);
        modes.addView(allSchools);

        oneSchool.setChecked(true);
        layout.addView(modes);

        TextView schoolLabel = new TextView(context);
        schoolLabel.setText("اختيار المؤسسة");
        schoolLabel.setTextColor(darkText);
        schoolLabel.setPadding(0, 15, 0, 5);
        layout.addView(schoolLabel);

        Spinner schoolSpinner = new Spinner(context);

        ArrayList<String> schoolNames = new ArrayList<>();
        ArrayList<Long> schoolIds = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (cursor.moveToNext()) {
                schoolIds.add(cursor.getLong(0));
                schoolNames.add(cursor.getString(1));
            }

        } finally {
            if (cursor != null) cursor.close();
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_item,
                schoolNames
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        schoolSpinner.setAdapter(adapter);
        layout.addView(schoolSpinner);

        TextView startLabel = new TextView(context);
        startLabel.setText("من تاريخ");
        startLabel.setTextColor(darkText);
        startLabel.setPadding(0, 15, 0, 5);
        layout.addView(startLabel);

        TextView startDate = new TextView(context);
        startDate.setText(getMonthStart());
        startDate.setTextColor(royalBlue);
        startDate.setTextSize(15);
        startDate.setPadding(12, 12, 12, 12);
        startDate.setBackgroundColor(lightBlue);
        layout.addView(startDate);

        startDate.setOnClickListener(
                v -> showDatePicker(startDate, startDate.getText().toString())
        );

        TextView endLabel = new TextView(context);
        endLabel.setText("إلى تاريخ");
        endLabel.setTextColor(darkText);
        endLabel.setPadding(0, 15, 0, 5);
        layout.addView(endLabel);

        TextView endDate = new TextView(context);
        endDate.setText(getToday());
        endDate.setTextColor(royalBlue);
        endDate.setTextSize(15);
        endDate.setPadding(12, 12, 12, 12);
        endDate.setBackgroundColor(lightBlue);
        layout.addView(endDate);

        endDate.setOnClickListener(
                v -> showDatePicker(endDate, endDate.getText().toString())
        );

        new AlertDialog.Builder(context)
                .setTitle("تصدير التقارير")
                .setView(layout)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("إنشاء PDF", (dialog, which) -> {

                    String start = startDate.getText().toString();
                    String end = endDate.getText().toString();

                    if (start.compareTo(end) > 0) {
                        Toast.makeText(
                                context,
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    int mode = modes.getCheckedRadioButtonId();

                    if (schoolIds.isEmpty()) {
                        Toast.makeText(
                                context,
                                "لا توجد مؤسسات مسجلة",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    if (mode == 1) {

                        int position = schoolSpinner.getSelectedItemPosition();

                        if (position < 0 || position >= schoolIds.size()) {
                            showError("يرجى اختيار المؤسسة");
                            return;
                        }

                        File file = exportSchoolPDF(
                                schoolIds.get(position),
                                schoolNames.get(position),
                                start,
                                end
                        );

                        if (file != null) {
                            Uri uri = saveToDownloads(file);
                            exportedUris.clear();

                            if (uri != null) {
                                exportedUris.add(uri);
                            }

                            showExportActions();
                        }

                    } else if (mode == 2) {

                        exportEachSchoolPDF(start, end);

                    } else {

                        exportAllSchoolsPDF(start, end);
                    }
                })
                .show();
    }

    // تصدير مؤسسة واحدة
    public File exportSchoolPDF(
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {

        try {
            File file = new File(
                    getExportDirectory(),
                    safeFileName(schoolName) + "_تقرير.pdf"
            );

            PdfWriter writer = new PdfWriter();

            writeSchoolReport(
                    writer,
                    schoolId,
                    schoolName,
                    startDate,
                    endDate
            );

            writer.finish(file);

            return file;

        } catch (Exception e) {
            showError("تعذر إنشاء تقرير المؤسسة");
            return null;
        }
    }

    // تصدير كل مؤسسة في ملف مستقل
    public void exportEachSchoolPDF(
            String startDate,
            String endDate
    ) {

        exportedUris.clear();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = null;

        try {
            c = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (c.moveToNext()) {

                long id = c.getLong(0);
                String name = c.getString(1);

                File file = exportSchoolPDF(
                        id,
                        name,
                        startDate,
                        endDate
                );

                if (file != null) {
                    Uri uri = saveToDownloads(file);

                    if (uri != null) {
                        exportedUris.add(uri);
                    }
                }
            }

            showExportActions();

        } catch (Exception e) {
            showError("تعذر تصدير تقارير المؤسسات");
        } finally {
            if (c != null) c.close();
        }
    }

    // تصدير جميع المؤسسات في ملف واحد
    public void exportAllSchoolsPDF(
            String startDate,
            String endDate
    ) {

        exportedUris.clear();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = null;

        try {
            File file = new File(
                    getExportDirectory(),
                    "تقارير_جميع_المؤسسات.pdf"
            );

            PdfWriter writer = new PdfWriter();

            c = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            boolean first = true;

            while (c.moveToNext()) {

                if (!first) {
                    writer.newPage();
                }

                writeSchoolReport(
                        writer,
                        c.getLong(0),
                        c.getString(1),
                        startDate,
                        endDate
                );

                first = false;
            }

            if (first) {
                writer.title("تقارير المؤسسات");
                writer.paragraph("لا توجد مؤسسات مسجلة.");
            }

            c.close();
            c = null;

            writer.finish(file);

            Uri uri = saveToDownloads(file);

            if (uri != null) {
                exportedUris.add(uri);
            }

            showExportActions();

        } catch (Exception e) {
            showError("تعذر إنشاء ملف التقارير");
        } finally {
            if (c != null) c.close();
        }
    }

    // حفظ PDF في التنزيلات
    private Uri saveToDownloads(File source) {

        try {
            if (Build.VERSION.SDK_INT >= 29) {

                ContentValues values = new ContentValues();

                values.put(
                        MediaStore.Downloads.DISPLAY_NAME,
                        source.getName()
                );

                values.put(
                        MediaStore.Downloads.MIME_TYPE,
                        "application/pdf"
                );

                values.put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/UstadhPro"
                );

                values.put(
                        MediaStore.Downloads.IS_PENDING,
                        1
                );

                Uri uri = context.getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );

                if (uri == null) return null;

                try (
                        java.io.InputStream input =
                                new java.io.FileInputStream(source);

                        OutputStream output =
                                context.getContentResolver()
                                        .openOutputStream(uri)
                ) {

                    if (output == null) return null;

                    byte[] buffer = new byte[8192];
                    int length;

                    while ((length = input.read(buffer)) > 0) {
                        output.write(buffer, 0, length);
                    }

                    output.flush();
                }

                ContentValues done = new ContentValues();
                done.put(MediaStore.Downloads.IS_PENDING, 0);

                context.getContentResolver().update(
                        uri,
                        done,
                        null,
                        null
                );

                return uri;

            } else {

                File directory = new File(
                        Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS
                        ),
                        "UstadhPro"
                );

                if (!directory.exists()) {
                    directory.mkdirs();
                }

                File destination = new File(
                        directory,
                        source.getName()
                );

                try (
                        java.io.InputStream input =
                                new java.io.FileInputStream(source);

                        OutputStream output =
                                new FileOutputStream(destination)
                ) {

                    byte[] buffer = new byte[8192];
                    int length;

                    while ((length = input.read(buffer)) > 0) {
                        output.write(buffer, 0, length);
                    }
                }

                return Uri.fromFile(destination);
            }

        } catch (Exception e) {
            showError("تعذر حفظ ملف PDF");
            return null;
        }
    }

    // خيارات الملف بعد التصدير
    private void showExportActions() {

        if (exportedUris.isEmpty()) {
            showError("لم يتم إنشاء أي ملف");
            return;
        }

        String[] options = {
                "فتح ملف PDF",
                "مشاركة ملفات PDF"
        };

        new AlertDialog.Builder(context)
                .setTitle("تم تصدير التقرير")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        openFirstPdf();
                    } else {
                        sharePdfs();
                    }
                })
                .setPositiveButton("إغلاق", null)
                .show();
    }

    // فتح أول ملف PDF
    private void openFirstPdf() {

        try {
            if (exportedUris.isEmpty()) return;

            Intent intent = new Intent(Intent.ACTION_VIEW);

            intent.setDataAndType(
                    exportedUris.get(0),
                    "application/pdf"
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            context.startActivity(intent);

        } catch (Exception e) {
            showError("لا يوجد تطبيق لفتح ملفات PDF");
        }
    }

    // مشاركة ملفات PDF
    private void sharePdfs() {

        try {
            if (exportedUris.isEmpty()) return;

            Intent intent = new Intent(
                    Intent.ACTION_SEND_MULTIPLE
            );

            intent.setType("application/pdf");

            intent.putParcelableArrayListExtra(
                    Intent.EXTRA_STREAM,
                    new ArrayList<>(exportedUris)
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            context.startActivity(
                    Intent.createChooser(
                            intent,
                            "مشاركة تقارير PDF"
                    )
            );

        } catch (Exception e) {
            showError("تعذرت مشاركة الملفات");
        }
    }
        // إنشاء التقرير المختصر للمؤسسة
    private void writeSchoolReport(
            PdfWriter writer,
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {

        writer.title("التقرير الإداري والمالي");

        writer.paragraph(
                "المؤسسة: " + schoolName +
                "\nالفترة: من " + startDate +
                " إلى " + endDate
        );

        writer.section("معلومات المؤسسة");
        addSchoolInformation(writer, schoolId);

        writer.section("المستويات والأفواج الجماعية");

        addGroupSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );

        writer.section("قائمة التلاميذ للحصص الفردية");

        addIndividualSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );

        writer.section("الحصيلة المالية");

        addFinancialSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );
    }

    // معلومات المؤسسة
    private void addSchoolInformation(
            PdfWriter writer,
            long schoolId
    ) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = null;

        try {
            c = db.rawQuery(
                    "SELECT name, address, phone " +
                    "FROM schools WHERE id = ?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (c.moveToFirst()) {

                writer.dataLine(
                        "اسم المؤسسة",
                        c.getString(0)
                );

                writer.dataLine(
                        "العنوان",
                        c.getString(1)
                );

                writer.dataLine(
                        "الهاتف",
                        c.getString(2)
                );
            }

        } catch (Exception e) {
            writer.paragraph(
                    "تعذر عرض معلومات المؤسسة."
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // ملخص الأفواج الجماعية
    private void addGroupSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = null;

        try {
            c = db.rawQuery(
                    "SELECT " +
                    "g.level, " +
                    "g.group_name, " +
                    "COUNT(s.id), " +
                    "COALESCE(SUM(s.present_count), 0), " +
                    "CASE WHEN COALESCE(SUM(s.present_count), 0) > 0 " +
                    "THEN COALESCE(SUM(s.present_count * s.price_per_student), 0) * 1.0 " +
                    "/ SUM(s.present_count) ELSE 0 END, " +
                    "COALESCE(SUM(s.present_count * s.price_per_student), 0) " +
                    "FROM groups_table g " +
                    "LEFT JOIN group_sessions s " +
                    "ON s.group_id = g.id " +
                    "AND s.session_date BETWEEN ? AND ? " +
                    "WHERE g.school_id = ? " +
                    "GROUP BY g.id, g.level, g.group_name " +
                    "HAVING COUNT(s.id) > 0 " +
                    "ORDER BY g.level, g.group_name",

                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            if (c.getCount() == 0) {
                writer.paragraph(
                        "لا توجد حصص جماعية مسجلة خلال هذه الفترة."
                );
                return;
            }

            String currentLevel = "";

            while (c.moveToNext()) {

                String level = c.getString(0);
                String groupName = c.getString(1);

                if (level == null) level = "";
                if (groupName == null) groupName = "";

                if (!level.equals(currentLevel)) {
                    currentLevel = level;
                    writer.subTitle("المستوى: " + level);
                }

                int sessions = c.getInt(2);
                int attendance = c.getInt(3);
                double price = c.getDouble(4);
                double income = c.getDouble(5);

                String details =
                        "الفوج: " + groupName +
                        "\nعدد الحصص: " + sessions +
                        "\nمجموع الحضور: " + attendance +
                        "\nسعر الفرد الحاضر الواحد: " + money(price) +
                        "\nمداخيل الفوج: " + money(income);

                writer.infoBox(details);
            }

        } catch (Exception e) {
            writer.paragraph(
                    "تعذر استخراج ملخص الأفواج الجماعية."
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // قائمة التلاميذ للحصص الفردية
    private void addIndividualSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = null;

        try {
            c = db.rawQuery(
                    "SELECT " +
                    "st.name, " +
                    "COUNT(i.id), " +
                    "COALESCE(AVG(i.amount), 0), " +
                    "COALESCE(SUM(i.amount), 0) " +
                    "FROM students st " +
                    "INNER JOIN individual_sessions i " +
                    "ON i.student_id = st.id " +
                    "WHERE st.school_id = ? " +
                    "AND i.session_date BETWEEN ? AND ? " +
                    "GROUP BY st.id, st.name " +
                    "ORDER BY st.name",

                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (c.getCount() == 0) {
                writer.paragraph(
                        "لا توجد حصص فردية مسجلة خلال هذه الفترة."
                );
                return;
            }

            while (c.moveToNext()) {

                String studentName = c.getString(0);

                int sessions = c.getInt(1);

                double averagePrice = c.getDouble(2);

                double income = c.getDouble(3);

                if (studentName == null) {
                    studentName = "";
                }

                String details =
                        "اسم التلميذ: " + studentName +
                        "\nعدد الحصص: " + sessions +
                        "\nمتوسط سعر الحصة الواحدة: " +
                        money(averagePrice) +
                        "\nمداخيل التلميذ: " + money(income);

                writer.infoBox(details);
            }

        } catch (Exception e) {
            writer.paragraph(
                    "تعذر استخراج قائمة التلاميذ."
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // الحصيلة المالية
    private void addFinancialSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        double groupDue = getScalar(
                db,
                "SELECT COALESCE(SUM(gs.present_count * gs.price_per_student), 0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id = gs.group_id " +
                "WHERE g.school_id = ? " +
                "AND gs.session_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        double individualDue = getScalar(
                db,
                "SELECT COALESCE(SUM(i.amount), 0) " +
                "FROM individual_sessions i " +
                "INNER JOIN students s ON s.id = i.student_id " +
                "WHERE s.school_id = ? " +
                "AND i.session_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        double groupPaid = getScalar(
                db,
                "SELECT COALESCE(SUM(p.amount), 0) " +
                "FROM group_payments p " +
                "INNER JOIN groups_table g ON g.id = p.group_id " +
                "WHERE g.school_id = ? " +
                "AND p.payment_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        double individualPaid = getScalar(
                db,
                "SELECT COALESCE(SUM(p.amount), 0) " +
                "FROM individual_payments p " +
                "INNER JOIN students s ON s.id = p.student_id " +
                "WHERE s.school_id = ? " +
                "AND p.payment_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        double totalDue = groupDue + individualDue;
        double totalPaid = groupPaid + individualPaid;
        double remaining = totalDue - totalPaid;

        writer.financialLine(
                "مداخيل الحصص الجماعية",
                money(groupDue)
        );

        writer.financialLine(
                "مداخيل الحصص الفردية",
                money(individualDue)
        );

        writer.financialTotal(
                "مجموع المستحقات",
                money(totalDue)
        );

        writer.financialLine(
                "المبالغ المحصلة",
                money(totalPaid)
        );

        writer.financialBalance(
                "المبلغ المتبقي",
                money(remaining)
        );
    }

    // استخراج قيمة رقمية
    private double getScalar(
            SQLiteDatabase db,
            String sql,
            long schoolId,
            String startDate,
            String endDate
    ) {

        Cursor c = null;

        try {
            c = db.rawQuery(
                    sql,
                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (c.moveToFirst()) {
                return c.getDouble(0);
            }

        } catch (Exception ignored) {
        } finally {
            if (c != null) c.close();
        }

        return 0;
    }

    // تنسيق المبالغ
    private String money(double amount) {

        return String.format(
                Locale.US,
                "%.2f دج",
                amount
        );
    }

    // عرض رسالة
    private void showError(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // استقبال نتيجة اختيار الملف
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // لا يحتاج التصدير الحالي إلى اختيار ملف خارجي.
        // الدالة موجودة للتوافق مع MainActivity.
    }
        private class PdfWriter {

        private static final int PAGE_WIDTH = 595;
        private static final int PAGE_HEIGHT = 842;

        private static final float MARGIN = 38;
        private static final float CONTENT_WIDTH =
                PAGE_WIDTH - (MARGIN * 2);

        private PdfDocument document;
        private PdfDocument.Page page;
        private Canvas canvas;

        private float y;
        private int pageNumber = 0;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        PdfWriter() {
            document = new PdfDocument();
            startPage();
        }

        private void startPage() {
            pageNumber++;

            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(
                            PAGE_WIDTH,
                            PAGE_HEIGHT,
                            pageNumber
                    ).create();

            page = document.startPage(info);
            canvas = page.getCanvas();

            canvas.drawColor(Color.WHITE);

            // رأس الصفحة
            Paint headerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            headerPaint.setColor(Color.rgb(15, 31, 58));

            canvas.drawRect(
                    0,
                    0,
                    PAGE_WIDTH,
                    82,
                    headerPaint
            );

            Paint goldPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            goldPaint.setColor(Color.rgb(218, 180, 95));

            canvas.drawRect(
                    0,
                    80,
                    PAGE_WIDTH,
                    84,
                    goldPaint
            );

            drawText(
                    "USTADHPRO",
                    MARGIN,
                    48,
                    19,
                    Color.WHITE,
                    Typeface.BOLD
            );

            drawText(
                    "تقرير الإدارة التعليمية",
                    PAGE_WIDTH - MARGIN,
                    48,
                    13,
                    Color.WHITE,
                    Typeface.NORMAL
            );

            y = 115;
        }

        void newPage() {
            if (page != null) {
                drawFooter();
                document.finishPage(page);
                page = null;
            }

            startPage();
        }

        void title(String value) {
            checkSpace(55);

            drawText(
                    value,
                    PAGE_WIDTH / 2f,
                    y,
                    21,
                    Color.rgb(15, 31, 58),
                    Typeface.BOLD,
                    true
            );

            y += 42;
        }

        void paragraph(String value) {
            drawParagraph(
                    value,
                    12,
                    Color.rgb(85, 95, 110),
                    false
            );

            y += 12;
        }

        void section(String value) {
            checkSpace(48);

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(Color.rgb(239, 243, 250));

            canvas.drawRoundRect(
                    MARGIN,
                    y - 21,
                    PAGE_WIDTH - MARGIN,
                    y + 13,
                    8,
                    8,
                    bg
            );

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(Color.rgb(218, 180, 95));

            canvas.drawRect(
                    PAGE_WIDTH - MARGIN - 4,
                    y - 21,
                    PAGE_WIDTH - MARGIN,
                    y + 13,
                    line
            );

            drawText(
                    value,
                    PAGE_WIDTH - MARGIN - 14,
                    y + 2,
                    13,
                    Color.rgb(15, 31, 58),
                    Typeface.BOLD
            );

            y += 48;
        }

        void subTitle(String value) {
            checkSpace(35);

            drawText(
                    value,
                    PAGE_WIDTH - MARGIN,
                    y,
                    12,
                    Color.rgb(43, 91, 166),
                    Typeface.BOLD
            );

            y += 25;
        }

        void dataLine(String label, String value) {
            checkSpace(28);

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(Color.rgb(248, 249, 252));

            canvas.drawRoundRect(
                    MARGIN,
                    y - 18,
                    PAGE_WIDTH - MARGIN,
                    y + 8,
                    5,
                    5,
                    bg
            );

            drawText(
                    label,
                    PAGE_WIDTH - MARGIN - 12,
                    y,
                    10,
                    Color.rgb(85, 95, 110),
                    Typeface.NORMAL
            );

            drawText(
                    value,
                    MARGIN + 12,
                    y,
                    10,
                    Color.rgb(15, 31, 58),
                    Typeface.BOLD
            );

            y += 34;
        }

        void infoBox(String value) {
            checkSpace(45);

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(Color.rgb(255, 248, 230));

            canvas.drawRoundRect(
                    MARGIN,
                    y - 22,
                    PAGE_WIDTH - MARGIN,
                    y + 15,
                    7,
                    7,
                    bg
            );

            drawText(
                    value,
                    PAGE_WIDTH - MARGIN - 12,
                    y + 1,
                    10,
                    Color.rgb(110, 85, 35),
                    Typeface.BOLD
            );

            y += 48;
        }

        void financialLine(String label, String value) {
            dataLine(label, value);
        }

        void financialTotal(String label, String value) {
            checkSpace(38);

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(Color.rgb(230, 238, 250));

            canvas.drawRoundRect(
                    MARGIN,
                    y - 22,
                    PAGE_WIDTH - MARGIN,
                    y + 12,
                    7,
                    7,
                    bg
            );

            drawText(
                    label,
                    PAGE_WIDTH - MARGIN - 12,
                    y,
                    11,
                    Color.rgb(15, 31, 58),
                    Typeface.BOLD
            );

            drawText(
                    value,
                    MARGIN + 12,
                    y,
                    11,
                    Color.rgb(43, 91, 166),
                    Typeface.BOLD
            );

            y += 42;
        }

        void financialBalance(String label, String value) {
            checkSpace(42);

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(Color.rgb(235, 247, 241));

            canvas.drawRoundRect(
                    MARGIN,
                    y - 23,
                    PAGE_WIDTH - MARGIN,
                    y + 14,
                    7,
                    7,
                    bg
            );

            drawText(
                    label,
                    PAGE_WIDTH - MARGIN - 12,
                    y,
                    12,
                    Color.rgb(25, 110, 75),
                    Typeface.BOLD
            );

            drawText(
                    value,
                    MARGIN + 12,
                    y,
                    12,
                    Color.rgb(25, 110, 75),
                    Typeface.BOLD
            );

            y += 45;
        }

        private void drawParagraph(
                String value,
                float size,
                int color,
                boolean bold
        ) {
            if (value == null || value.trim().isEmpty()) {
                return;
            }

            TextPaint textPaint =
                    new TextPaint(Paint.ANTI_ALIAS_FLAG);

            textPaint.setColor(color);
            textPaint.setTextSize(size);
            textPaint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            bold ? Typeface.BOLD : Typeface.NORMAL
                    )
            );

            StaticLayout layout =
                    StaticLayout.Builder
                            .obtain(
                                    value,
                                    0,
                                    value.length(),
                                    textPaint,
                                    (int) CONTENT_WIDTH
                            )
                            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                            .setTextDirection(
                                    TextDirectionHeuristics.RTL
                            )
                            .setIncludePad(false)
                            .build();

            checkSpace(layout.getHeight() + 12);

            canvas.save();
            canvas.translate(MARGIN, y);
            layout.draw(canvas);
            canvas.restore();

            y += layout.getHeight() + 12;
        }

        private void drawText(
                String value,
                float x,
                float baseline,
                float size,
                int color,
                int typefaceStyle
        ) {
            drawText(
                    value,
                    x,
                    baseline,
                    size,
                    color,
                    typefaceStyle,
                    false
            );
        }

        private void drawText(
                String value,
                float x,
                float baseline,
                float size,
                int color,
                int typefaceStyle,
                boolean centered
        ) {
            if (value == null) {
                return;
            }

            TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);

            p.setColor(color);
            p.setTextSize(size);
            p.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            typefaceStyle
                    )
            );

            p.setTextAlign(
                    centered
                            ? Paint.Align.CENTER
                            : Paint.Align.RIGHT
            );

            canvas.drawText(value, x, baseline, p);
        }

        private void checkSpace(float needed) {
            if (y + needed > PAGE_HEIGHT - 55) {
                newPage();
            }
        }

        private void drawFooter() {
            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(Color.rgb(225, 230, 238));
            line.setStrokeWidth(1);

            canvas.drawLine(
                    MARGIN,
                    PAGE_HEIGHT - 42,
                    PAGE_WIDTH - MARGIN,
                    PAGE_HEIGHT - 42,
                    line
            );

            drawText(
                    "USTADHPRO",
                    MARGIN,
                    PAGE_HEIGHT - 23,
                    9,
                    Color.rgb(120, 130, 145),
                    Typeface.BOLD
            );

            drawText(
                    "صفحة " + pageNumber,
                    PAGE_WIDTH - MARGIN,
                    PAGE_HEIGHT - 23,
                    9,
                    Color.rgb(120, 130, 145),
                    Typeface.NORMAL
            );
        }

        void finish(File file) throws Exception {
            if (page != null) {
                drawFooter();
                document.finishPage(page);
                page = null;
            }

            FileOutputStream output =
                    new FileOutputStream(file);

            document.writeTo(output);
            output.flush();
            output.close();

            document.close();
        }
    }
}
