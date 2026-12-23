
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.ClipData;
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

    private final ArrayList<Uri> exportedUris = new ArrayList<>();

    // ألوان الهوية البصرية
    private final int navy = Color.rgb(15, 31, 60);
    private final int royalBlue = Color.rgb(35, 75, 135);
    private final int gold = Color.rgb(190, 150, 65);

    private final int lightBlue = Color.rgb(240, 244, 250);
    private final int paleGold = Color.rgb(250, 245, 232);
    private final int darkText = Color.rgb(35, 42, 55);
    private final int grayText = Color.rgb(105, 115, 130);
    private final int borderColor = Color.rgb(220, 226, 235);
    private final int white = Color.WHITE;

    public ExportHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // مجلد الملفات المؤقتة
    private File getExportDirectory() {

        File parent = context.getExternalFilesDir(
                Environment.DIRECTORY_DOCUMENTS
        );

        if (parent == null) {
            parent = context.getFilesDir();
        }

        File dir = new File(parent, "UstadhProTemp");

        if (!dir.exists()) {
            dir.mkdirs();
        }

        return dir;
    }

    // التاريخ الحالي
    private String getToday() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    // بداية الشهر
    private String getMonthStart() {

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_MONTH, 1);

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    // اختيار التاريخ
    private void showDatePicker(TextView target) {

        Calendar calendar = Calendar.getInstance();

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
        ).show();
    }

    // واجهة تصدير التقارير
    public void showPdfExportDialog() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 22, 35, 18);

        RadioGroup radioGroup = new RadioGroup(context);
        radioGroup.setOrientation(RadioGroup.VERTICAL);

        RadioButton one = new RadioButton(context);
        one.setText("مؤسسة واحدة في ملف مستقل");
        one.setId(1001);

        RadioButton each = new RadioButton(context);
        each.setText("كل مؤسسة في ملف مستقل");
        each.setId(1002);

        RadioButton all = new RadioButton(context);
        all.setText("جميع المؤسسات في ملف واحد");
        all.setId(1003);

        radioGroup.addView(one);
        radioGroup.addView(each);
        radioGroup.addView(all);

        one.setChecked(true);
        layout.addView(radioGroup);

        TextView schoolLabel = new TextView(context);
        schoolLabel.setText("اختر المؤسسة:");
        schoolLabel.setTextColor(navy);
        schoolLabel.setTextSize(15);
        schoolLabel.setTypeface(null, Typeface.BOLD);
        schoolLabel.setPadding(0, 20, 0, 8);

        layout.addView(schoolLabel);

        Spinner schoolSpinner = new Spinner(context);

        ArrayList<String> schoolNames = new ArrayList<>();
        ArrayList<Long> schoolIds = new ArrayList<>();

        Cursor schools = dbHelper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM schools ORDER BY name",
                null
        );

        try {

            while (schools.moveToNext()) {
                schoolIds.add(schools.getLong(0));
                schoolNames.add(schools.getString(1));
            }

        } finally {
            schools.close();
        }

        if (schoolNames.isEmpty()) {
            schoolNames.add("لا توجد مؤسسات مسجلة");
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

        TextView fromLabel = new TextView(context);
        fromLabel.setText("من تاريخ:");
        fromLabel.setTextColor(navy);
        fromLabel.setTextSize(14);
        fromLabel.setTypeface(null, Typeface.BOLD);
        fromLabel.setPadding(0, 20, 0, 8);

        layout.addView(fromLabel);

        TextView fromDate = new TextView(context);
        fromDate.setText(getMonthStart());
        fromDate.setTextSize(16);
        fromDate.setTextColor(darkText);
        fromDate.setGravity(Gravity.CENTER_VERTICAL);
        fromDate.setPadding(16, 15, 16, 15);
        fromDate.setBackgroundColor(lightBlue);

        layout.addView(fromDate);

        fromDate.setOnClickListener(
                v -> showDatePicker(fromDate)
        );

        TextView toLabel = new TextView(context);
        toLabel.setText("إلى تاريخ:");
        toLabel.setTextColor(navy);
        toLabel.setTextSize(14);
        toLabel.setTypeface(null, Typeface.BOLD);
        toLabel.setPadding(0, 20, 0, 8);

        layout.addView(toLabel);

        TextView toDate = new TextView(context);
        toDate.setText(getToday());
        toDate.setTextSize(16);
        toDate.setTextColor(darkText);
        toDate.setGravity(Gravity.CENTER_VERTICAL);
        toDate.setPadding(16, 15, 16, 15);
        toDate.setBackgroundColor(lightBlue);

        layout.addView(toDate);

        toDate.setOnClickListener(
                v -> showDatePicker(toDate)
        );

        new AlertDialog.Builder(context)
                .setTitle("إعداد التقرير")
                .setView(layout)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("إنشاء التقرير", (dialog, which) -> {

                    String start = fromDate.getText().toString();
                    String end = toDate.getText().toString();

                    if (start.compareTo(end) > 0) {

                        Toast.makeText(
                                context,
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    int selected =
                            radioGroup.getCheckedRadioButtonId();

                    if (selected == 1001) {

                        if (schoolIds.isEmpty()) {

                            Toast.makeText(
                                    context,
                                    "لا توجد مؤسسات مسجلة",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }

                        long schoolId = schoolIds.get(
                                schoolSpinner.getSelectedItemPosition()
                        );

                        exportSchoolPDF(
                                schoolId,
                                start,
                                end
                        );

                    } else if (selected == 1002) {

                        exportEachSchoolPDF(start, end);

                    } else {

                        exportAllSchoolsPDF(start, end);
                    }
                })
                .show();
    }

    // تنظيف اسم الملف
    private String safeFileName(String value) {

        if (value == null || value.trim().isEmpty()) {
            return "مؤسسة";
        }

        return value.replaceAll("[\\\\/:*?\"<>|]", "_")
                .trim()
                .replace(" ", "_");
    }
        // تصدير مؤسسة واحدة
    public File exportSchoolPDF(
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {
        try {
            exportedUris.clear();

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

                long id = c.getLong(0);
                String name = c.getString(1);

                writeSchoolReport(
                        writer,
                        id,
                        name,
                        startDate,
                        endDate
                );

                first = false;
            }

            c.close();
            c = null;

            if (first) {
                writer.title("تقارير المؤسسات");
                writer.paragraph("لا توجد مؤسسات مسجلة.");
            }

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

    // حفظ الملف في مجلد التنزيلات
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

    // عرض خيارات الملف بعد التصدير
    private void showExportActions() {

        if (exportedUris.isEmpty()) {
            Toast.makeText(
                    context,
                    "لم يتم إنشاء أي ملف",
                    Toast.LENGTH_LONG
            ).show();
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

    // فتح أول ملف
    private void openFirstPdf() {
        try {
            if (exportedUris.isEmpty()) return;

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(
                    exportedUris.get(0),
                    "application/pdf"
            );
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(intent);

        } catch (Exception e) {
            Toast.makeText(
                    context,
                    "لا يوجد تطبيق لفتح ملفات PDF",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // مشاركة الملفات
    private void sharePdfs() {
        try {
            if (exportedUris.isEmpty()) return;

            Intent intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
            intent.setType("application/pdf");

            intent.putParcelableArrayListExtra(
                    Intent.EXTRA_STREAM,
                    new ArrayList<>(exportedUris)
            );

            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(
                    Intent.createChooser(intent, "مشاركة تقارير PDF")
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
                "\nالفترة: من " + startDate + " إلى " + endDate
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
            writer.paragraph("تعذر عرض معلومات المؤسسة.");
        } finally {
            if (c != null) c.close();
        }
    }

    // ملخص المستويات والأفواج الجماعية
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

        writer.financialLine(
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

    // استخراج قيمة رقمية من قاعدة البيانات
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

    // تنسيق المبالغ المالية
    private String money(double amount) {
        return String.format(
                Locale.US,
                "%.2f دج",
                amount
        );
    }

    // عرض رسالة خطأ
    private void showError(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
        // محرك إنشاء ملف PDF
    private class PdfWriter {

        private final PdfDocument document;
        private final Paint paint;
        private final TextPaint textPaint;

        private PdfDocument.Page page;
        private Canvas canvas;

        private final int pageWidth = 595;
        private final int pageHeight = 842;

        private final int margin = 38;
        private final int contentWidth = pageWidth - (margin * 2);

        private int y = 0;
        private int pageNumber = 0;

        PdfWriter() {

            document = new PdfDocument();

            paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            textPaint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            textPaint.setTextSize(11);
            textPaint.setColor(darkText);
            textPaint.setTypeface(Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
            ));

            startPage();
        }

        // بدء صفحة جديدة
        private void startPage() {

            pageNumber++;

            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(
                            pageWidth,
                            pageHeight,
                            pageNumber
                    ).create();

            page = document.startPage(info);
            canvas = page.getCanvas();

            canvas.drawColor(white);

            drawHeader();

            y = 115;
        }

        // إنهاء الصفحة الحالية
        private void finishPage() {

            if (page != null) {
                drawFooter();
                document.finishPage(page);
                page = null;
            }
        }

        // الانتقال إلى صفحة جديدة
        void newPage() {
            finishPage();
            startPage();
        }

        // الترويسة
        private void drawHeader() {

            paint.setColor(navy);

            canvas.drawRect(
                    0,
                    0,
                    pageWidth,
                    82,
                    paint
            );

            paint.setColor(gold);

            canvas.drawRect(
                    0,
                    80,
                    pageWidth,
                    84,
                    paint
            );

            drawText(
                    "USTADHPRO",
                    pageWidth - margin,
                    34,
                    19,
                    gold,
                    Typeface.BOLD
            );

            drawText(
                    "التقارير الإدارية والمالية",
                    pageWidth - margin,
                    59,
                    12,
                    white,
                    Typeface.NORMAL
            );
        }

        // التذييل
        private void drawFooter() {

            paint.setColor(borderColor);

            canvas.drawLine(
                    margin,
                    pageHeight - 42,
                    pageWidth - margin,
                    pageHeight - 42,
                    paint
            );

            drawText(
                    "USTADHPRO",
                    pageWidth - margin,
                    pageHeight - 23,
                    9,
                    grayText,
                    Typeface.BOLD
            );

            drawText(
                    "صفحة " + pageNumber,
                    margin,
                    pageHeight - 23,
                    9,
                    grayText,
                    Typeface.NORMAL
            );
        }

        // رسم نص عربي
        private void drawText(
                String text,
                float x,
                float baseline,
                float size,
                int color,
                Typeface typeface
        ) {

            TextPaint p = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            p.setColor(color);
            p.setTextSize(size);
            p.setTypeface(typeface);

            StaticLayout layout = StaticLayout.Builder
                    .obtain(
                            text,
                            0,
                            text.length(),
                            p,
                            contentWidth
                    )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(
                            TextDirectionHeuristics.RTL
                    )
                    .build();

            canvas.save();

            canvas.translate(
                    x - contentWidth,
                    baseline - layout.getHeight()
            );

            layout.draw(canvas);

            canvas.restore();
        }

        // رسم فقرة
        private int drawParagraph(
                String value,
                int top,
                int size,
                int color,
                boolean bold
        ) {

            if (value == null) value = "";

            textPaint.setTextSize(size);
            textPaint.setColor(color);

            textPaint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            bold
                                    ? Typeface.BOLD
                                    : Typeface.NORMAL
                    )
            );

            StaticLayout layout = StaticLayout.Builder
                    .obtain(
                            value,
                            0,
                            value.length(),
                            textPaint,
                            contentWidth
                    )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(
                            TextDirectionHeuristics.RTL
                    )
                    .setLineSpacing(4, 1.0f)
                    .build();

            canvas.save();

            canvas.translate(
                    margin,
                    top
            );

            layout.draw(canvas);

            canvas.restore();

            return layout.getHeight();
        }

        // التأكد من توفر مساحة
        private void ensureSpace(int needed) {

            if (y + needed > pageHeight - 65) {
                newPage();
            }
        }

        // عنوان التقرير
        void title(String value) {

            ensureSpace(55);

            y += 5;

            int height = drawParagraph(
                    value,
                    y,
                    19,
                    navy,
                    true
            );

            y += height + 13;

            paint.setColor(gold);

            canvas.drawRect(
                    margin,
                    y,
                    pageWidth - margin,
                    y + 2,
                    paint
            );

            y += 17;
        }

        // عنوان قسم
        void section(String value) {

            ensureSpace(48);

            y += 8;

            paint.setColor(lightBlue);

            canvas.drawRoundRect(
                    margin,
                    y,
                    pageWidth - margin,
                    y + 34,
                    8,
                    8,
                    paint
            );

            paint.setColor(royalBlue);

            canvas.drawRoundRect(
                    pageWidth - margin - 5,
                    y,
                    pageWidth - margin,
                    y + 34,
                    3,
                    3,
                    paint
            );

            drawText(
                    value,
                    pageWidth - margin - 16,
                    y + 23,
                    13,
                    navy,
                    Typeface.BOLD
            );

            y += 45;
        }

        // عنوان فرعي
        void subTitle(String value) {

            ensureSpace(35);

            y += 5;

            drawParagraph(
                    value,
                    y,
                    12,
                    royalBlue,
                    true
            );

            y += 25;
        }

        // فقرة عادية
        void paragraph(String value) {

            if (value == null) return;

            int estimatedHeight = Math.max(
                    35,
                    value.length() / 55 * 18 + 35
            );

            ensureSpace(estimatedHeight);

            int height = drawParagraph(
                    value,
                    y,
                    10,
                    darkText,
                    false
            );

            y += height + 12;
        }

        // سطر معلومات
        void dataLine(
                String label,
                String value
        ) {

            if (value == null || value.trim().isEmpty()) {
                value = "غير محدد";
            }

            infoBox(
                    label + ": " + value
            );
        }

        // بطاقة بيانات
        void infoBox(String value) {

            if (value == null) return;

            TextPaint measurePaint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            measurePaint.setTextSize(10);
            measurePaint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.NORMAL
                    )
            );

            StaticLayout layout = StaticLayout.Builder
                    .obtain(
                            value,
                            0,
                            value.length(),
                            measurePaint,
                            contentWidth - 28
                    )
                    .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                    .setTextDirection(
                            TextDirectionHeuristics.RTL
                    )
                    .setLineSpacing(3, 1.0f)
                    .build();

            int boxHeight = layout.getHeight() + 22;

            ensureSpace(boxHeight + 8);

            paint.setColor(lightBlue);

            canvas.drawRoundRect(
                    margin,
                    y,
                    pageWidth - margin,
                    y + boxHeight,
                    9,
                    9,
                    paint
            );

            paint.setColor(gold);

            canvas.drawRoundRect(
                    pageWidth - margin - 4,
                    y,
                    pageWidth - margin,
                    y + boxHeight,
                    3,
                    3,
                    paint
            );

            canvas.save();

            canvas.translate(
                    margin + 14,
                    y + 11
            );

            layout.draw(canvas);

            canvas.restore();

            y += boxHeight + 8;
        }

        // سطر مالي
        void financialLine(
                String label,
                String value
        ) {

            ensureSpace(34);

            paint.setColor(borderColor);

            canvas.drawLine(
                    margin,
                    y + 23,
                    pageWidth - margin,
                    y + 23,
                    paint
            );

            drawText(
                    label,
                    pageWidth - margin - 10,
                    y + 16,
                    10,
                    darkText,
                    Typeface.NORMAL
            );

            drawText(
                    value,
                    margin + 100,
                    y + 16,
                    10,
                    royalBlue,
                    Typeface.BOLD
            );

            y += 34;
        }

        // المجموع النهائي
        void financialTotal(
                String label,
                String value
        ) {

            ensureSpace(42);

            paint.setColor(lightBlue);

            canvas.drawRoundRect(
                    margin,
                    y,
                    pageWidth - margin,
                    y + 34,
                    7,
                    7,
                    paint
            );

            drawText(
                    label,
                    pageWidth - margin - 12,
                    y + 23,
                    11,
                    navy,
                    Typeface.BOLD
            );

            drawText(
                    value,
                    margin + 100,
                    y + 23,
                    11,
                    royalBlue,
                    Typeface.BOLD
            );

            y += 44;
        }

        // الرصيد المتبقي
        void financialBalance(
                String label,
                String value
        ) {

            ensureSpace(48);

            paint.setColor(paleGold);

            canvas.drawRoundRect(
                    margin,
                    y,
                    pageWidth - margin,
                    y + 38,
                    7,
                    7,
                    paint
            );

            drawText(
                    label,
                    pageWidth - margin - 12,
                    y + 25,
                    12,
                    navy,
                    Typeface.BOLD
            );

            drawText(
                    value,
                    margin + 100,
                    y + 25,
                    12,
                    royalBlue,
                    Typeface.BOLD
            );

            y += 48;
        }

        // حفظ وإغلاق ملف PDF
        void finish(File file) throws Exception {

            finishPage();

            try (
                    FileOutputStream output =
                            new FileOutputStream(file)
            ) {
                document.writeTo(output);
                output.flush();
            } finally {
                document.close();
            }
        }
    }
}
