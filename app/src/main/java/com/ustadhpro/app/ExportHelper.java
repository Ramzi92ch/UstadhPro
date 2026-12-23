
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
import java.io.InputStream;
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

    public ExportHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // مجلد الملفات المؤقتة
    private File getExportDirectory() {
        File dir = new File(
                context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS),
                "UstadhProTemp"
        );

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

    // واجهة خيارات تصدير PDF
    public void showPdfExportDialog() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 20, 35, 10);

        RadioGroup radioGroup = new RadioGroup(context);
        radioGroup.setOrientation(RadioGroup.VERTICAL);

        RadioButton one = new RadioButton(context);
        one.setText("تصدير مؤسسة واحدة في ملف PDF");
        one.setId(1001);

        RadioButton each = new RadioButton(context);
        each.setText("تصدير كل مؤسسة في ملف مستقل");
        each.setId(1002);

        RadioButton all = new RadioButton(context);
        all.setText("تصدير جميع المؤسسات في ملف PDF واحد");
        all.setId(1003);

        radioGroup.addView(one);
        radioGroup.addView(each);
        radioGroup.addView(all);

        one.setChecked(true);
        layout.addView(radioGroup);

        TextView schoolLabel = new TextView(context);
        schoolLabel.setText("اختر المؤسسة:");
        schoolLabel.setPadding(0, 15, 0, 5);
        layout.addView(schoolLabel);

        Spinner schoolSpinner = new Spinner(context);

        ArrayList<String> schoolNames = new ArrayList<>();
        ArrayList<Long> schoolIds = new ArrayList<>();

        Cursor schools = dbHelper.getReadableDatabase().rawQuery(
                "SELECT id, name FROM schools ORDER BY name",
                null
        );

        while (schools.moveToNext()) {
            schoolIds.add(schools.getLong(0));
            schoolNames.add(schools.getString(1));
        }

        schools.close();

        if (schoolNames.isEmpty()) {
            schoolNames.add("لا توجد مؤسسات");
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
        fromLabel.setPadding(0, 15, 0, 5);
        layout.addView(fromLabel);

        TextView fromDate = new TextView(context);
        fromDate.setText(getMonthStart());
        fromDate.setTextSize(16);
        fromDate.setPadding(10, 12, 10, 12);
        fromDate.setBackgroundColor(Color.rgb(240, 243, 248));
        layout.addView(fromDate);

        fromDate.setOnClickListener(v -> showDatePicker(fromDate));

        TextView toLabel = new TextView(context);
        toLabel.setText("إلى تاريخ:");
        toLabel.setPadding(0, 15, 0, 5);
        layout.addView(toLabel);

        TextView toDate = new TextView(context);
        toDate.setText(getToday());
        toDate.setTextSize(16);
        toDate.setPadding(10, 12, 10, 12);
        toDate.setBackgroundColor(Color.rgb(240, 243, 248));
        layout.addView(toDate);

        toDate.setOnClickListener(v -> showDatePicker(toDate));

        new AlertDialog.Builder(context)
                .setTitle("تصدير ملفات PDF")
                .setView(layout)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("تصدير", (dialog, which) -> {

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

                    int selected = radioGroup.getCheckedRadioButtonId();

                    if (selected == 1001) {

                        if (schoolIds.isEmpty()) {
                            Toast.makeText(
                                    context,
                                    "لا توجد مؤسسات",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        long schoolId = schoolIds.get(
                                schoolSpinner.getSelectedItemPosition()
                        );

                        exportSchoolPDF(schoolId, start, end);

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
            return "School";
        }

        return value.replaceAll("[\\\\/:*?\"<>|]", "_")
                .trim()
                .replace(" ", "_");
    }

    // تصدير مؤسسة واحدة
    public File exportSchoolPDF(
            long schoolId,
            String startDate,
            String endDate
    ) {

        Cursor c = null;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT name FROM schools WHERE id=?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (!c.moveToFirst()) {
                Toast.makeText(
                        context,
                        "المؤسسة غير موجودة",
                        Toast.LENGTH_LONG
                ).show();
                return null;
            }

            String schoolName = c.getString(0);
            c.close();
            c = null;

            String fileName = safeFileName(schoolName)
                    + "_" + startDate + "_" + endDate + ".pdf";

            File file = new File(getExportDirectory(), fileName);

            PdfWriter writer = new PdfWriter(file);

            writeSchoolReport(
                    writer,
                    schoolId,
                    schoolName,
                    startDate,
                    endDate
            );

            writer.finish();

            Uri uri = saveToDownloads(file, fileName);

            if (uri == null) {
                throw new Exception("تعذر حفظ الملف في Download");
            }

            exportedUris.clear();
            exportedUris.add(uri);

            showExportActions();

            return file;

        } catch (Exception e) {
            showError(e);
            return null;

        } finally {
            if (c != null) c.close();
        }
    }

    // تصدير كل مؤسسة في ملف مستقل
    public ArrayList<File> exportEachSchoolPDF(
            String startDate,
            String endDate
    ) {

        ArrayList<File> files = new ArrayList<>();
        ArrayList<Uri> savedUris = new ArrayList<>();

        Cursor c = null;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (c.moveToNext()) {

                long id = c.getLong(0);
                String name = c.getString(1);

                String fileName = safeFileName(name)
                        + "_" + startDate + "_" + endDate + ".pdf";

                File file = new File(getExportDirectory(), fileName);

                PdfWriter writer = new PdfWriter(file);

                writeSchoolReport(
                        writer,
                        id,
                        name,
                        startDate,
                        endDate
                );

                writer.finish();

                Uri uri = saveToDownloads(file, fileName);

                if (uri != null) {
                    files.add(file);
                    savedUris.add(uri);
                }
            }

            c.close();
            c = null;

            if (savedUris.isEmpty()) {
                Toast.makeText(
                        context,
                        "لا توجد مؤسسات لتصديرها",
                        Toast.LENGTH_LONG
                ).show();

                return files;
            }

            exportedUris.clear();
            exportedUris.addAll(savedUris);

            showExportActions();

        } catch (Exception e) {
            showError(e);

        } finally {
            if (c != null) c.close();
        }

        return files;
    }

    // تصدير جميع المؤسسات في ملف PDF واحد
    public File exportAllSchoolsPDF(
            String startDate,
            String endDate
    ) {

        String fileName = "UstadhPro_All_Schools_"
                + startDate + "_" + endDate + ".pdf";

        File file = new File(getExportDirectory(), fileName);

        Cursor c = null;

        try {
            PdfWriter writer = new PdfWriter(file);

            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            boolean first = true;

            while (c.moveToNext()) {

                long id = c.getLong(0);
                String name = c.getString(1);

                if (!first) {
                    writer.newPage();
                }

                first = false;

                writeSchoolReport(
                        writer,
                        id,
                        name,
                        startDate,
                        endDate
                );
            }

            c.close();
            c = null;

            writer.finish();

            Uri uri = saveToDownloads(file, fileName);

            if (uri == null) {
                throw new Exception("تعذر حفظ الملف في Download");
            }

            exportedUris.clear();
            exportedUris.add(uri);

            showExportActions();

            return file;

        } catch (Exception e) {
            showError(e);
            return null;

        } finally {
            if (c != null) c.close();
        }
    }

    // حفظ الملف في Download الرئيسي
    private Uri saveToDownloads(
            File source,
            String fileName
    ) throws Exception {

        if (Build.VERSION.SDK_INT >= 29) {

            ContentValues values = new ContentValues();

            values.put(
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    fileName
            );

            values.put(
                    MediaStore.MediaColumns.MIME_TYPE,
                    "application/pdf"
            );

            values.put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS
            );

            values.put(
                    MediaStore.MediaColumns.IS_PENDING,
                    1
            );

            Uri uri = context.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values
            );

            if (uri == null) {
                throw new Exception("تعذر إنشاء ملف PDF");
            }

            try {
                OutputStream output =
                        context.getContentResolver().openOutputStream(uri);

                if (output == null) {
                    throw new Exception("تعذر فتح الملف للحفظ");
                }

                java.io.FileInputStream input =
                        new java.io.FileInputStream(source);

                byte[] buffer = new byte[8192];
                int length;

                while ((length = input.read(buffer)) != -1) {
                    output.write(buffer, 0, length);
                }

                input.close();
                output.flush();
                output.close();

                ContentValues completed = new ContentValues();
                completed.put(
                        MediaStore.MediaColumns.IS_PENDING,
                        0
                );

                context.getContentResolver().update(
                        uri,
                        completed,
                        null,
                        null
                );

                return uri;

            } catch (Exception e) {
                context.getContentResolver().delete(uri, null, null);
                throw e;
            }

        } else {

            File downloads =
                    Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                    );

            if (!downloads.exists() && !downloads.mkdirs()) {
                throw new Exception("تعذر الوصول إلى مجلد Download");
            }

            File destination = new File(downloads, fileName);

            java.io.FileInputStream input =
                    new java.io.FileInputStream(source);

            FileOutputStream output =
                    new FileOutputStream(destination);

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }

            input.close();
            output.close();

            return Uri.fromFile(destination);
        }
    }
    
    // عرض خيارات ما بعد التصدير
    private void showExportActions() {

        if (exportedUris.isEmpty()) return;

        String[] options = {
                "فتح أول ملف PDF",
                "مشاركة ملفات PDF",
                "إغلاق"
        };

        new AlertDialog.Builder(context)
                .setTitle("تم حفظ ملفات PDF في Download")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        openFirstPdf();
                    } else if (which == 1) {
                        sharePdfs();
                    }
                })
                .show();
    }

    // فتح أول ملف PDF
    private void openFirstPdf() {

        if (exportedUris.isEmpty()) return;

        try {
            Uri uri = exportedUris.get(0);

            Intent intent = new Intent(Intent.ACTION_VIEW);
            intent.setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(
                    Intent.createChooser(intent, "فتح ملف PDF")
            );

        } catch (Exception e) {
            Toast.makeText(
                    context,
                    "تعذر فتح ملف PDF",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // مشاركة ملفات PDF
    private void sharePdfs() {

        if (exportedUris.isEmpty()) return;

        try {
            Intent intent;

            if (exportedUris.size() == 1) {

                intent = new Intent(Intent.ACTION_SEND);
                intent.setType("application/pdf");
                intent.putExtra(
                        Intent.EXTRA_STREAM,
                        exportedUris.get(0)
                );

            } else {

                intent = new Intent(Intent.ACTION_SEND_MULTIPLE);
                intent.setType("application/pdf");
                intent.putParcelableArrayListExtra(
                        Intent.EXTRA_STREAM,
                        exportedUris
                );
            }

            ClipData clip = ClipData.newUri(
                    context.getContentResolver(),
                    "PDF",
                    exportedUris.get(0)
            );

            for (int i = 1; i < exportedUris.size(); i++) {
                clip.addItem(
                        new ClipData.Item(exportedUris.get(i))
                );
            }

            intent.setClipData(clip);
            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            context.startActivity(
                    Intent.createChooser(intent, "مشاركة ملفات PDF")
            );

        } catch (Exception e) {
            Toast.makeText(
                    context,
                    "تعذرت مشاركة الملفات",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
    
    // إنشاء تقرير المؤسسة
    private void writeSchoolReport(
            PdfWriter writer,
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {

        writer.title("تقرير المؤسسة");

        writer.paragraph("اسم المؤسسة: " + schoolName);
        writer.paragraph(
                "الفترة: من " + startDate + " إلى " + endDate
        );
        writer.paragraph("تاريخ إعداد التقرير: " + getToday());

        writer.section("معلومات المؤسسة");

        addQuerySection(
                writer,
                "بيانات المؤسسة",
                "SELECT name, address, phone, created_at " +
                        "FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("المستويات");

        addQuerySection(
                writer,
                "قائمة المستويات",
                "SELECT name, created_at FROM school_levels " +
                        "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("الأفواج");

        addQuerySection(
                writer,
                "قائمة الأفواج",
                "SELECT level, group_name, created_at " +
                        "FROM groups_table WHERE school_id=? " +
                        "ORDER BY level, group_name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("التلاميذ");

        addQuerySection(
                writer,
                "قائمة التلاميذ",
                "SELECT name, phone, guardian_phone, level, " +
                        "session_price, notes " +
                        "FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("الحصص الجماعية");

        addQuerySection(
                writer,
                "الحصص الجماعية خلال الفترة",
                "SELECT g.group_name, gs.session_number, " +
                        "gs.session_date, gs.start_time, gs.end_time, " +
                        "gs.present_count, gs.absent_count, " +
                        "gs.price_per_student, gs.notes " +
                        "FROM group_sessions gs " +
                        "INNER JOIN groups_table g ON g.id=gs.group_id " +
                        "WHERE g.school_id=? " +
                        "AND gs.session_date BETWEEN ? AND ? " +
                        "ORDER BY gs.session_date",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                }
        );

        writer.section("مدفوعات الأفواج");

        addQuerySection(
                writer,
                "مدفوعات الأفواج خلال الفترة",
                "SELECT g.group_name, gp.amount, " +
                        "gp.payment_date, gp.notes " +
                        "FROM group_payments gp " +
                        "INNER JOIN groups_table g ON g.id=gp.group_id " +
                        "WHERE g.school_id=? " +
                        "AND gp.payment_date BETWEEN ? AND ? " +
                        "ORDER BY gp.payment_date",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                }
        );

        writer.section("الحصص الفردية");

        addQuerySection(
                writer,
                "الحصص الفردية خلال الفترة",
                "SELECT s.name, i.session_number, i.session_date, " +
                        "i.start_time, i.end_time, i.amount, i.notes " +
                        "FROM individual_sessions i " +
                        "INNER JOIN students s ON s.id=i.student_id " +
                        "WHERE s.school_id=? " +
                        "AND i.session_date BETWEEN ? AND ? " +
                        "ORDER BY i.session_date",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                }
        );

        writer.section("المدفوعات الفردية");

        addQuerySection(
                writer,
                "المدفوعات الفردية خلال الفترة",
                "SELECT s.name, ip.amount, ip.payment_date, ip.notes " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students s ON s.id=ip.student_id " +
                        "WHERE s.school_id=? " +
                        "AND ip.payment_date BETWEEN ? AND ? " +
                        "ORDER BY ip.payment_date",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                }
        );

        writer.section("الحصيلة المالية");

        addFinancialSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );
    }

    // عرض بيانات الاستعلام في التقرير
    private void addQuerySection(
            PdfWriter writer,
            String title,
            String sql,
            String[] args
    ) {

        writer.paragraph(title);

        Cursor cursor = null;

        try {
            cursor = dbHelper.getReadableDatabase().rawQuery(
                    sql,
                    args
            );

            if (cursor.getCount() == 0) {
                writer.paragraph("لا توجد بيانات خلال هذه الفترة.");
                return;
            }

            while (cursor.moveToNext()) {

                StringBuilder row = new StringBuilder();

                for (int i = 0; i < cursor.getColumnCount(); i++) {

                    if (i > 0) {
                        row.append(" | ");
                    }

                    String column = cursor.getColumnName(i);

                    String value = cursor.isNull(i)
                            ? "-"
                            : cursor.getString(i);

                    row.append(column)
                            .append(": ")
                            .append(value);
                }

                writer.paragraph(row.toString());
            }

        } catch (Exception e) {

            writer.paragraph(
                    "تعذر عرض هذا القسم: " + e.getMessage()
            );

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }
    }

    // الحصيلة المالية للمؤسسة
    private void addFinancialSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // مستحقات الحصص الجماعية
        double groupDue = getScalar(
                db,
                "SELECT COALESCE(SUM(gs.present_count * " +
                        "gs.price_per_student),0) " +
                        "FROM group_sessions gs " +
                        "INNER JOIN groups_table g ON g.id=gs.group_id " +
                        "WHERE g.school_id=? " +
                        "AND gs.session_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        // مستحقات الحصص الفردية
        double individualDue = getScalar(
                db,
                "SELECT COALESCE(SUM(i.amount),0) " +
                        "FROM individual_sessions i " +
                        "INNER JOIN students s ON s.id=i.student_id " +
                        "WHERE s.school_id=? " +
                        "AND i.session_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        // المدفوعات الجماعية
        double groupPaid = getScalar(
                db,
                "SELECT COALESCE(SUM(gp.amount),0) " +
                        "FROM group_payments gp " +
                        "INNER JOIN groups_table g ON g.id=gp.group_id " +
                        "WHERE g.school_id=? " +
                        "AND gp.payment_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        // المدفوعات الفردية
        double individualPaid = getScalar(
                db,
                "SELECT COALESCE(SUM(ip.amount),0) " +
                        "FROM individual_payments ip " +
                        "INNER JOIN students s ON s.id=ip.student_id " +
                        "WHERE s.school_id=? " +
                        "AND ip.payment_date BETWEEN ? AND ?",
                schoolId,
                startDate,
                endDate
        );

        double totalDue = groupDue + individualDue;
        double totalPaid = groupPaid + individualPaid;
        double remaining = totalDue - totalPaid;

        writer.paragraph(
                "مستحقات الحصص الجماعية: " + money(groupDue)
        );

        writer.paragraph(
                "مستحقات الحصص الفردية: " + money(individualDue)
        );

        writer.paragraph(
                "إجمالي المستحقات: " + money(totalDue)
        );

        writer.paragraph(
                "مدفوعات الأفواج: " + money(groupPaid)
        );

        writer.paragraph(
                "المدفوعات الفردية: " + money(individualPaid)
        );

        writer.paragraph(
                "إجمالي المدفوعات: " + money(totalPaid)
        );

        writer.paragraph(
                "المبلغ المتبقي: " + money(remaining)
        );
    }

    // قراءة قيمة رقمية من قاعدة البيانات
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

        } finally {
            if (c != null) {
                c.close();
            }
        }

        return 0;
    }

    // تنسيق المبالغ
    private String money(double value) {
        return String.format(
                Locale.US,
                "%.2f",
                value
        );
    }

    // عرض رسالة الخطأ
    private void showError(Exception e) {

        new AlertDialog.Builder(context)
                .setTitle("تعذر تصدير PDF")
                .setMessage(
                        e.getMessage() == null
                                ? "حدث خطأ أثناء إنشاء التقرير"
                                : e.getMessage()
                )
                .setPositiveButton("حسناً", null)
                .show();
    }

    // للتوافق مع MainActivity
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // الحفظ يتم مباشرة داخل مجلد Download.
    }
    
    // محرك إنشاء صفحات PDF
    private class PdfWriter {

        private static final int PAGE_WIDTH = 595;
        private static final int PAGE_HEIGHT = 842;

        private static final int LEFT = 40;
        private static final int RIGHT = 40;
        private static final int TOP = 50;
        private static final int BOTTOM = 55;

        private final PdfDocument document;
        private final Paint paint;
        private final TextPaint textPaint;
        private final File outputFile;

        private PdfDocument.Page page;
        private Canvas canvas;

        private int pageNumber = 0;
        private float currentY;

        PdfWriter(File file) {

            outputFile = file;

            document = new PdfDocument();

            paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(Color.rgb(15, 31, 60));

            textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.rgb(35, 43, 55));
            textPaint.setTextSize(11f);
            textPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.NORMAL)
            );

            startPage();
        }

        // إنشاء صفحة جديدة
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

            Paint header = new Paint(Paint.ANTI_ALIAS_FLAG);
            header.setColor(Color.rgb(15, 31, 60));
            header.setTextSize(13);
            header.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            canvas.drawText(
                    "UstadhPro",
                    LEFT,
                    28,
                    header
            );

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(Color.rgb(190, 150, 65));
            line.setStrokeWidth(1.5f);

            canvas.drawLine(
                    LEFT,
                    36,
                    PAGE_WIDTH - RIGHT,
                    36,
                    line
            );

            currentY = TOP;
        }

        // الانتقال إلى صفحة جديدة
        void newPage() {

            if (page != null) {
                drawFooter();
                document.finishPage(page);
                page = null;
            }

            startPage();
        }

        // عنوان التقرير
        void title(String value) {

            TextPaint titlePaint =
                    new TextPaint(Paint.ANTI_ALIAS_FLAG);

            titlePaint.setColor(Color.rgb(15, 31, 60));
            titlePaint.setTextSize(19);
            titlePaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            paragraph(value, titlePaint, 12);
        }

        // عنوان القسم
        void section(String value) {

            Paint background =
                    new Paint(Paint.ANTI_ALIAS_FLAG);

            background.setColor(Color.rgb(235, 240, 248));

            float height = 27;

            if (currentY + height > PAGE_HEIGHT - BOTTOM) {
                newPage();
            }

            canvas.drawRoundRect(
                    LEFT,
                    currentY,
                    PAGE_WIDTH - RIGHT,
                    currentY + height,
                    5,
                    5,
                    background
            );

            TextPaint sectionPaint =
                    new TextPaint(Paint.ANTI_ALIAS_FLAG);

            sectionPaint.setColor(Color.rgb(15, 31, 60));
            sectionPaint.setTextSize(13);
            sectionPaint.setTypeface(
                    Typeface.create("sans-serif", Typeface.BOLD)
            );

            paragraph(value, sectionPaint, 10);

            currentY += 3;
        }

        // فقرة عادية
        void paragraph(String value) {
            paragraph(value, textPaint, 7);
        }

        // رسم النص مع تقسيمه على الصفحات
        private void paragraph(
                String value,
                TextPaint selectedPaint,
                float after
        ) {

            if (value == null) {
                value = "";
            }

            int contentWidth = PAGE_WIDTH - LEFT - RIGHT;

            StaticLayout layout;

            if (Build.VERSION.SDK_INT >= 23) {

                layout = StaticLayout.Builder
                        .obtain(
                                value,
                                0,
                                value.length(),
                                selectedPaint,
                                contentWidth
                        )
                        .setAlignment(
                                Layout.Alignment.ALIGN_NORMAL
                        )
                        .setTextDirection(
                                TextDirectionHeuristics.RTL
                        )
                        .setLineSpacing(4f, 1.25f)
                        .setIncludePad(false)
                        .build();

            } else {

                layout = new StaticLayout(
                        value,
                        selectedPaint,
                        contentWidth,
                        Layout.Alignment.ALIGN_NORMAL,
                        1.25f,
                        4f,
                        false
                );
            }

            int line = 0;

            while (line < layout.getLineCount()) {

                if (currentY + 25 > PAGE_HEIGHT - BOTTOM) {
                    newPage();
                }

                int firstLine = line;

                float firstTop =
                        layout.getLineTop(firstLine);

                float available =
                        PAGE_HEIGHT - BOTTOM - currentY;

                while (line < layout.getLineCount()) {

                    float lineHeight =
                            layout.getLineBottom(line)
                                    - layout.getLineTop(line);

                    float usedHeight =
                            layout.getLineBottom(line) - firstTop;

                    if (line > firstLine &&
                            usedHeight > available) {
                        break;
                    }

                    if (line == firstLine &&
                            lineHeight > available) {
                        break;
                    }

                    line++;
                }

                if (line == firstLine) {
                    newPage();
                    continue;
                }

                float lastBottom =
                        layout.getLineBottom(line - 1);

                canvas.save();

                canvas.translate(
                        LEFT,
                        currentY - firstTop
                );

                canvas.clipRect(
                        0,
                        firstTop,
                        contentWidth,
                        lastBottom
                );

                layout.draw(canvas);

                canvas.restore();

                currentY += lastBottom - firstTop + 3;
            }

            currentY += after;
        }

        // تذييل الصفحة
        private void drawFooter() {

            Paint footer =
                    new Paint(Paint.ANTI_ALIAS_FLAG);

            footer.setColor(Color.GRAY);
            footer.setTextSize(9);

            canvas.drawText(
                    "UstadhPro - " + pageNumber,
                    LEFT,
                    PAGE_HEIGHT - 22,
                    footer
            );
        }

        // إنهاء PDF وكتابته فعلياً في الملف المحدد
        void finish() throws Exception {

            if (page != null) {
                drawFooter();
                document.finishPage(page);
                page = null;
            }

            FileOutputStream output = null;

            try {

                output = new FileOutputStream(outputFile);

                document.writeTo(output);

                output.flush();

            } finally {

                if (output != null) {
                    output.close();
                }

                document.close();
            }
        }
    }
}
