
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

    // ألوان التقرير الاحترافي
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
                throw new Exception("المؤسسة غير موجودة");
            }

            String schoolName = c.getString(0);

            c.close();
            c = null;

            String fileName = safeFileName(schoolName)
                    + "_" + startDate + "_" + endDate + ".pdf";

            File file = new File(
                    getExportDirectory(),
                    fileName
            );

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
                throw new Exception("تعذر حفظ التقرير في مجلد التنزيلات");
            }

            exportedUris.clear();
            exportedUris.add(uri);

            showExportActions();

            return file;

        } catch (Exception e) {

            showError(e);
            return null;

        } finally {

            if (c != null) {
                c.close();
            }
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

                File file = new File(
                        getExportDirectory(),
                        fileName
                );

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

            if (c != null) {
                c.close();
            }
        }

        return files;
    }

    // تصدير جميع المؤسسات في ملف واحد
    public File exportAllSchoolsPDF(
            String startDate,
            String endDate
    ) {

        String fileName = "تقارير_جميع_المؤسسات_"
                + startDate + "_" + endDate + ".pdf";

        File file = new File(
                getExportDirectory(),
                fileName
        );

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
                throw new Exception(
                        "تعذر حفظ التقرير في مجلد التنزيلات"
                );
            }

            exportedUris.clear();
            exportedUris.add(uri);

            showExportActions();

            return file;

        } catch (Exception e) {

            showError(e);
            return null;

        } finally {

            if (c != null) {
                c.close();
            }
        }
    }

    // حفظ التقرير في مجلد التنزيلات الرئيسي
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
                throw new Exception("تعذر إنشاء ملف التقرير");
            }

            try {

                OutputStream output =
                        context.getContentResolver()
                                .openOutputStream(uri);

                if (output == null) {
                    throw new Exception("تعذر فتح الملف للحفظ");
                }

                java.io.FileInputStream input =
                        new java.io.FileInputStream(source);

                try {

                    byte[] buffer = new byte[8192];
                    int length;

                    while ((length = input.read(buffer)) != -1) {
                        output.write(buffer, 0, length);
                    }

                    output.flush();

                } finally {

                    input.close();
                    output.close();
                }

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

                context.getContentResolver().delete(
                        uri,
                        null,
                        null
                );

                throw e;
            }

        } else {

            File downloads =
                    Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS
                    );

            if (!downloads.exists() && !downloads.mkdirs()) {
                throw new Exception(
                        "تعذر الوصول إلى مجلد التنزيلات"
                );
            }

            File destination = new File(downloads, fileName);

            java.io.FileInputStream input =
                    new java.io.FileInputStream(source);

            FileOutputStream output =
                    new FileOutputStream(destination);

            try {

                byte[] buffer = new byte[8192];
                int length;

                while ((length = input.read(buffer)) != -1) {
                    output.write(buffer, 0, length);
                }

                output.flush();

            } finally {

                input.close();
                output.close();
            }

            return Uri.fromFile(destination);
        }
    }

    // خيارات ما بعد التصدير
    private void showExportActions() {

        if (exportedUris.isEmpty()) return;

        String[] options = {
                "فتح أول تقرير",
                "مشاركة ملفات PDF",
                "إغلاق"
        };

        new AlertDialog.Builder(context)
                .setTitle("تم حفظ التقارير في مجلد التنزيلات")
                .setItems(options, (dialog, which) -> {

                    if (which == 0) {
                        openFirstPdf();

                    } else if (which == 1) {
                        sharePdfs();
                    }
                })
                .show();
    }

    // فتح أول تقرير
    private void openFirstPdf() {

        if (exportedUris.isEmpty()) return;

        try {

            Uri uri = exportedUris.get(0);

            Intent intent = new Intent(Intent.ACTION_VIEW);

            intent.setDataAndType(
                    uri,
                    "application/pdf"
            );

            intent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            context.startActivity(
                    Intent.createChooser(
                            intent,
                            "فتح التقرير"
                    )
            );

        } catch (Exception e) {

            Toast.makeText(
                    context,
                    "تعذر فتح ملف PDF",
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // مشاركة التقارير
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
                    "تقارير PDF",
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
                    Intent.createChooser(
                            intent,
                            "مشاركة التقارير"
                    )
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

        writer.title("التقرير الإداري والمالي");

        writer.paragraph("اسم المؤسسة: " + schoolName);
        writer.paragraph(
                "الفترة: من " + startDate + " إلى " + endDate
        );
        writer.paragraph(
                "تاريخ إعداد التقرير: " + getToday()
        );

        writer.section("أولاً: معلومات المؤسسة");

        addQuerySection(
                writer,
                "البيانات الأساسية",
                "SELECT name, address, phone, created_at " +
                        "FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("ثانياً: المستويات والأفواج");

        writer.subTitle("المستويات الدراسية");

        addQuerySection(
                writer,
                "قائمة المستويات",
                "SELECT name, created_at FROM school_levels " +
                        "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.subTitle("الأفواج الدراسية");

        addQuerySection(
                writer,
                "قائمة الأفواج",
                "SELECT level, group_name, created_at " +
                        "FROM groups_table WHERE school_id=? " +
                        "ORDER BY level, group_name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("ثالثاً: قائمة التلاميذ");

        addQuerySection(
                writer,
                "بيانات التلاميذ المسجلين",
                "SELECT name, phone, guardian_phone, level, " +
                        "session_price, notes " +
                        "FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("رابعاً: الحصص الجماعية");

        addQuerySection(
                writer,
                "سجل الحصص الجماعية",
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

        writer.section("خامساً: مدفوعات الأفواج");

        addQuerySection(
                writer,
                "سجل المدفوعات الجماعية",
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

        writer.section("سادساً: الحصص الفردية");

        addQuerySection(
                writer,
                "سجل الحصص الفردية",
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

        writer.section("سابعاً: المدفوعات الفردية");

        addQuerySection(
                writer,
                "سجل المدفوعات الفردية",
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

        writer.section("ثامناً: الحصيلة المالية");

        addFinancialSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );
    }

    // تحويل أسماء الأعمدة إلى العربية
    private String getArabicColumnName(String column) {

        switch (column) {

            case "name":
                return "الاسم";

            case "address":
                return "العنوان";

            case "phone":
                return "رقم الهاتف";

            case "guardian_phone":
                return "رقم هاتف ولي الأمر";

            case "created_at":
                return "تاريخ التسجيل";

            case "level":
                return "المستوى الدراسي";

            case "group_name":
                return "اسم الفوج";

            case "session_number":
                return "رقم الحصة";

            case "session_date":
                return "تاريخ الحصة";

            case "start_time":
                return "وقت البداية";

            case "end_time":
                return "وقت النهاية";

            case "present_count":
                return "عدد الحاضرين";

            case "absent_count":
                return "عدد الغائبين";

            case "price_per_student":
                return "سعر الحصة للتلميذ";

            case "session_price":
                return "سعر الحصة";

            case "amount":
                return "المبلغ";

            case "payment_date":
                return "تاريخ الدفع";

            case "notes":
                return "ملاحظات";

            default:
                return "بيانات إضافية";
        }
    }

    // عرض بيانات الاستعلام
    private void addQuerySection(
            PdfWriter writer,
            String title,
            String sql,
            String[] args
    ) {

        writer.subTitle(title);

        Cursor cursor = null;

        try {

            cursor = dbHelper.getReadableDatabase().rawQuery(
                    sql,
                    args
            );

            if (cursor.getCount() == 0) {

                writer.infoBox(
                        "لا توجد بيانات مسجلة في هذا القسم."
                );

                return;
            }

            int rowNumber = 1;

            while (cursor.moveToNext()) {

                writer.recordNumber(rowNumber++);

                for (int i = 0; i < cursor.getColumnCount(); i++) {

                    String column = cursor.getColumnName(i);

                    String value = cursor.isNull(i)
                            ? "غير محدد"
                            : cursor.getString(i);

                    if (value == null || value.trim().isEmpty()) {
                        value = "غير محدد";
                    }

                    String arabicName =
                            getArabicColumnName(column);

                    writer.dataLine(
                            arabicName,
                            value
                    );
                }

                writer.recordSeparator();
            }

        } catch (Exception e) {

            writer.infoBox(
                    "تعذر عرض بيانات هذا القسم."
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

        writer.financialLine(
                "مستحقات الحصص الجماعية",
                money(groupDue)
        );

        writer.financialLine(
                "مستحقات الحصص الفردية",
                money(individualDue)
        );

        writer.financialTotal(
                "إجمالي المستحقات",
                money(totalDue)
        );

        writer.financialLine(
                "مدفوعات الأفواج",
                money(groupPaid)
        );

        writer.financialLine(
                "المدفوعات الفردية",
                money(individualPaid)
        );

        writer.financialTotal(
                "إجمالي المدفوعات",
                money(totalPaid)
        );

        writer.financialBalance(
                "الرصيد المتبقي",
                money(remaining)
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

    // تنسيق المبالغ المالية
    private String money(double value) {

        return String.format(
                Locale.US,
                "%,.2f دج",
                value
        );
    }

    // عرض رسالة الخطأ
    private void showError(Exception e) {

        new AlertDialog.Builder(context)
                .setTitle("تعذر إنشاء التقرير")
                .setMessage(
                        e.getMessage() == null
                                ? "حدث خطأ أثناء إنشاء التقرير."
                                : e.getMessage()
                )
                .setPositiveButton("حسناً", null)
                .show();
    }

    // للتوافق مع الواجهة الرئيسية
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // الحفظ يتم مباشرة داخل مجلد التنزيلات.
    }
    
    // =====================================================
    // محرك إنشاء ملف PDF وتصميم صفحاته
    // =====================================================

    private class PdfWriter {

        private final File file;
        private final PdfDocument document;

        private PdfDocument.Page page;
        private Canvas canvas;

        private int pageNumber = 0;

        private final int pageWidth = 595;
        private final int pageHeight = 842;

        private final float left = 42;
        private final float right = 553;
        private final float contentWidth = 511;

        private float y = 0;

        private final TextPaint normalPaint = new TextPaint(
                Paint.ANTI_ALIAS_FLAG
        );

        private final TextPaint boldPaint = new TextPaint(
                Paint.ANTI_ALIAS_FLAG
        );

        private final TextPaint whitePaint = new TextPaint(
                Paint.ANTI_ALIAS_FLAG
        );

        private final TextPaint smallPaint = new TextPaint(
                Paint.ANTI_ALIAS_FLAG
        );

        PdfWriter(File file) {

            this.file = file;
            this.document = new PdfDocument();

            normalPaint.setColor(darkText);
            normalPaint.setTextSize(13.5f);
            normalPaint.setTypeface(Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
            ));

            boldPaint.setColor(navy);
            boldPaint.setTextSize(15);
            boldPaint.setTypeface(Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
            ));

            whitePaint.setColor(white);
            whitePaint.setTextSize(15);
            whitePaint.setTypeface(Typeface.create(
                    "sans-serif",
                    Typeface.BOLD
            ));

            smallPaint.setColor(grayText);
            smallPaint.setTextSize(10.5f);
            smallPaint.setTypeface(Typeface.create(
                    "sans-serif",
                    Typeface.NORMAL
            ));

            newPage();
        }

        // إنشاء صفحة جديدة
        void newPage() {

            if (page != null) {
                drawFooter();
                document.finishPage(page);
            }

            pageNumber++;

            PdfDocument.PageInfo pageInfo =
                    new PdfDocument.PageInfo.Builder(
                            pageWidth,
                            pageHeight,
                            pageNumber
                    ).create();

            page = document.startPage(pageInfo);
            canvas = page.getCanvas();

            canvas.drawColor(white);

            drawHeader();

            y = 105;
        }

        // ترويسة الصفحة
        private void drawHeader() {

            Paint background = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            background.setColor(navy);

            canvas.drawRect(
                    0,
                    0,
                    pageWidth,
                    65,
                    background
            );

            Paint brandPaint = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            brandPaint.setColor(white);
            brandPaint.setTextSize(23);
            brandPaint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            canvas.drawText(
                    "UstadhPro",
                    left,
                    42,
                    brandPaint
            );

            Paint linePaint = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            linePaint.setColor(gold);
            linePaint.setStrokeWidth(3);

            canvas.drawLine(
                    left,
                    72,
                    right,
                    72,
                    linePaint
            );
        }

        // تذييل الصفحة
        private void drawFooter() {

            Paint linePaint = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            linePaint.setColor(borderColor);
            linePaint.setStrokeWidth(1);

            canvas.drawLine(
                    left,
                    800,
                    right,
                    800,
                    linePaint
            );

            TextPaint footerPaint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            footerPaint.setColor(grayText);
            footerPaint.setTextSize(10);

            drawRtlText(
                    "صفحة " + pageNumber,
                    left,
                    808,
                    150,
                    footerPaint
            );

            Paint brand = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            brand.setColor(royalBlue);
            brand.setTextSize(10);
            brand.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            canvas.drawText(
                    "UstadhPro",
                    right - 75,
                    822,
                    brand
            );
        }

        // إنشاء تخطيط للنص العربي
        private StaticLayout createLayout(
                String value,
                TextPaint paint,
                int width
        ) {

            if (Build.VERSION.SDK_INT >= 23) {

                return StaticLayout.Builder
                        .obtain(
                                value,
                                0,
                                value.length(),
                                paint,
                                Math.max(1, width)
                        )
                        .setAlignment(
                                Layout.Alignment.ALIGN_NORMAL
                        )
                        .setTextDirection(
                                TextDirectionHeuristics.RTL
                        )
                        .setIncludePad(true)
                        .build();

            } else {

                return new StaticLayout(
                        value,
                        paint,
                        Math.max(1, width),
                        Layout.Alignment.ALIGN_NORMAL,
                        1.15f,
                        0,
                        true
                );
            }
        }

        // رسم النص العربي مع الحفاظ على اتجاهه
        private int drawRtlText(
                String value,
                float x,
                float top,
                float width,
                TextPaint paint
        ) {

            if (value == null) {
                value = "";
            }

            StaticLayout layout = createLayout(
                    value,
                    paint,
                    (int) width
            );

            canvas.save();

            canvas.translate(x, top);
            layout.draw(canvas);

            canvas.restore();

            return layout.getHeight();
        }

        // التأكد من وجود مساحة كافية
        private void ensureSpace(float needed) {

            if (y + needed > 780) {
                newPage();
            }
        }

        // العنوان الرئيسي
        void title(String value) {

            ensureSpace(85);

            Paint background = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            background.setColor(lightBlue);

            canvas.drawRoundRect(
                    left,
                    y,
                    right,
                    y + 58,
                    13,
                    13,
                    background
            );

            Paint line = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            line.setColor(gold);
            line.setStrokeWidth(4);

            canvas.drawLine(
                    right - 5,
                    y + 10,
                    right - 5,
                    y + 48,
                    line
            );

            TextPaint titlePaint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            titlePaint.setColor(navy);
            titlePaint.setTextSize(22);
            titlePaint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            int height = drawRtlText(
                    value,
                    left + 15,
                    y + 13,
                    contentWidth - 30,
                    titlePaint
            );

            y += Math.max(70, height + 28);
        }

        // عنوان قسم
        void section(String value) {

            ensureSpace(55);

            Paint background = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            background.setColor(navy);

            canvas.drawRoundRect(
                    left,
                    y,
                    right,
                    y + 38,
                    9,
                    9,
                    background
            );

            drawRtlText(
                    value,
                    left + 12,
                    y + 9,
                    contentWidth - 24,
                    whitePaint
            );

            y += 52;
        }

        // عنوان فرعي
        void subTitle(String value) {

            ensureSpace(45);

            TextPaint paint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(royalBlue);
            paint.setTextSize(15);
            paint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            int height = drawRtlText(
                    value,
                    left,
                    y,
                    contentWidth,
                    paint
            );

            y += height + 12;

            Paint line = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            line.setColor(borderColor);

            canvas.drawLine(
                    left,
                    y,
                    right,
                    y,
                    line
            );

            y += 12;
        }

        // فقرة نصية
        void paragraph(String value) {

            TextPaint paint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(darkText);
            paint.setTextSize(13.5f);

            StaticLayout layout = createLayout(
                    value,
                    paint,
                    (int) contentWidth
            );

            ensureSpace(layout.getHeight() + 15);

            canvas.save();

            canvas.translate(left, y);
            layout.draw(canvas);

            canvas.restore();

            y += layout.getHeight() + 12;
        }

        // صندوق معلومات
        void infoBox(String value) {

            TextPaint paint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(royalBlue);
            paint.setTextSize(13);

            StaticLayout layout = createLayout(
                    value,
                    paint,
                    (int) (contentWidth - 30)
            );

            float height = layout.getHeight() + 25;

            ensureSpace(height + 10);

            Paint background = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            background.setColor(lightBlue);

            canvas.drawRoundRect(
                    left,
                    y,
                    right,
                    y + height,
                    10,
                    10,
                    background
            );

            canvas.save();

            canvas.translate(
                    left + 15,
                    y + 12
            );

            layout.draw(canvas);

            canvas.restore();

            y += height + 12;
        }

        // رقم السجل
        void recordNumber(int number) {

            ensureSpace(35);

            TextPaint paint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(royalBlue);
            paint.setTextSize(14);
            paint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            drawRtlText(
                    "السجل رقم " + number,
                    left,
                    y,
                    contentWidth,
                    paint
            );

            y += 25;
        }

        // سطر بيانات
        void dataLine(String label, String value) {

            TextPaint labelPaint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            labelPaint.setColor(royalBlue);
            labelPaint.setTextSize(12.5f);
            labelPaint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            TextPaint valuePaint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            valuePaint.setColor(darkText);
            valuePaint.setTextSize(13);

            StaticLayout valueLayout = createLayout(
                    value,
                    valuePaint,
                    (int) (contentWidth * 0.56f)
            );

            float height = Math.max(
                    25,
                    valueLayout.getHeight() + 5
            );

            ensureSpace(height + 5);

            drawRtlText(
                    label,
                    left + contentWidth * 0.57f,
                    y,
                    contentWidth * 0.43f,
                    labelPaint
            );

            canvas.save();

            canvas.translate(
                    left,
                    y
            );

            valueLayout.draw(canvas);

            canvas.restore();

            y += height + 5;
        }

        // فاصل بين السجلات
        void recordSeparator() {

            ensureSpace(20);

            Paint paint = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(borderColor);
            paint.setStrokeWidth(1);

            canvas.drawLine(
                    left + 20,
                    y,
                    right - 20,
                    y,
                    paint
            );

            y += 15;
        }

        // سطر مالي عادي
        void financialLine(
                String label,
                String value
        ) {

            financialCard(
                    label,
                    value,
                    lightBlue,
                    royalBlue,
                    13
            );
        }

        // إجمالي مالي
        void financialTotal(
                String label,
                String value
        ) {

            financialCard(
                    label,
                    value,
                    paleGold,
                    navy,
                    14
            );
        }

        // الرصيد المتبقي
        void financialBalance(
                String label,
                String value
        ) {

            financialCard(
                    label,
                    value,
                    navy,
                    white,
                    15
            );
        }

        // تصميم البطاقة المالية
        private void financialCard(
                String label,
                String value,
                int backgroundColor,
                int textColor,
                float textSize
        ) {

            TextPaint paint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(textColor);
            paint.setTextSize(textSize);
            paint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            Typeface.BOLD
                    )
            );

            StaticLayout labelLayout = createLayout(
                    label,
                    paint,
                    (int) (contentWidth * 0.48f)
            );

            StaticLayout valueLayout = createLayout(
                    value,
                    paint,
                    (int) (contentWidth * 0.43f)
            );

            float height = Math.max(
                    48,
                    Math.max(
                            labelLayout.getHeight(),
                            valueLayout.getHeight()
                    ) + 22
            );

            ensureSpace(height + 10);

            Paint background = new Paint(
                    Paint.ANTI_ALIAS_FLAG
            );

            background.setColor(backgroundColor);

            canvas.drawRoundRect(
                    left,
                    y,
                    right,
                    y + height,
                    10,
                    10,
                    background
            );

            canvas.save();

            canvas.translate(
                    left + 12,
                    y + (height - labelLayout.getHeight()) / 2
            );

            labelLayout.draw(canvas);

            canvas.restore();

            canvas.save();

            canvas.translate(
                    right - contentWidth * 0.43f - 12,
                    y + (height - valueLayout.getHeight()) / 2
            );

            valueLayout.draw(canvas);

            canvas.restore();

            y += height + 10;
        }

        // حفظ الملف النهائي
        void finish() throws Exception {

            if (page != null) {

                drawFooter();

                document.finishPage(page);

                page = null;
            }

            FileOutputStream output =
                    new FileOutputStream(file);

            try {

                document.writeTo(output);

                output.flush();

            } finally {

                output.close();

                document.close();
            }
        }
    }
}
