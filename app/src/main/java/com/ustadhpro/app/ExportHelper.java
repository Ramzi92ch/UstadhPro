package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.TextPaint;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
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

    private final ArrayList<Uri> exportedUris =
            new ArrayList<>();

    // ألوان هوية USTADHPRO
    private static final int NAVY =
            Color.rgb(15, 31, 58);

    private static final int DEEP_BLUE =
            Color.rgb(28, 55, 94);

    private static final int BLUE =
            Color.rgb(43, 108, 190);

    private static final int GOLD =
            Color.rgb(218, 180, 95);

    private static final int LIGHT_BLUE =
            Color.rgb(235, 242, 252);

    private static final int LIGHT_GREEN =
            Color.rgb(229, 245, 237);

    private static final int LIGHT_GOLD =
            Color.rgb(255, 247, 224);

    private static final int LIGHT_RED =
            Color.rgb(255, 235, 235);

    private static final int GREEN =
            Color.rgb(31, 135, 91);

    private static final int RED =
            Color.rgb(180, 55, 62);

    private static final int DARK =
            Color.rgb(35, 47, 67);

    private static final int GRAY =
            Color.rgb(112, 122, 138);

    private static final int BORDER =
            Color.rgb(205, 214, 226);

    private static final int WHITE = Color.WHITE;

    public ExportHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // التاريخ الحالي
    private String getToday() {
        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    // بداية الشهر الحالي
    private String getMonthStart() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_MONTH, 1);

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    // اسم ملف آمن
    private String safeFileName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "UstadhPro";
        }

        return name.replaceAll(
                "[\\\\/:*?\"<>|]",
                "_"
        ).trim();
    }

    // مجلد الملفات المؤقتة
    private File getExportDirectory() {
        File base = context.getExternalFilesDir(
                Environment.DIRECTORY_DOCUMENTS
        );

        if (base == null) {
            base = context.getFilesDir();
        }

        File directory = new File(base, "UstadhPro");

        if (!directory.exists()) {
            directory.mkdirs();
        }

        return directory;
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

        new DatePickerDialog(
                context,
                (view, year, month, day) -> {
                    target.setText(String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            day
                    ));
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        ).show();
    }

    // واجهة اختيار طريقة التصدير
    public void showPdfExportDialog() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(28, 18, 28, 15);

        RadioGroup modes = new RadioGroup(context);
        modes.setOrientation(RadioGroup.VERTICAL);

        RadioButton one = new RadioButton(context);
        one.setText("مؤسسة واحدة في ملف مستقل");
        one.setId(1);

        RadioButton each = new RadioButton(context);
        each.setText("كل مؤسسة في ملف مستقل");
        each.setId(2);

        RadioButton all = new RadioButton(context);
        all.setText("جميع المؤسسات في ملف واحد");
        all.setId(3);

        modes.addView(one);
        modes.addView(each);
        modes.addView(all);

        one.setChecked(true);
        layout.addView(modes);

        TextView label = new TextView(context);
        label.setText("اختيار المؤسسة");
        label.setTextColor(DARK);
        label.setTextSize(14);
        label.setPadding(0, 14, 0, 5);
        layout.addView(label);

        Spinner spinner = new Spinner(context);

        ArrayList<String> names = new ArrayList<>();
        ArrayList<Long> ids = new ArrayList<>();

        Cursor cursor = null;

        try {
            cursor = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (cursor.moveToNext()) {
                ids.add(cursor.getLong(0));
                names.add(cursor.getString(1));
            }
        } catch (Exception e) {
            showError("تعذر قراءة قائمة المؤسسات");
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        context,
                        android.R.layout.simple_spinner_item,
                        names
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinner.setAdapter(adapter);
        layout.addView(spinner);

        TextView fromLabel = new TextView(context);
        fromLabel.setText("من تاريخ");
        fromLabel.setTextColor(DARK);
        fromLabel.setPadding(0, 14, 0, 5);
        layout.addView(fromLabel);

        TextView from = createDateView(getMonthStart());
        layout.addView(from);

        from.setOnClickListener(v ->
                showDatePicker(from, from.getText().toString())
        );

        TextView toLabel = new TextView(context);
        toLabel.setText("إلى تاريخ");
        toLabel.setTextColor(DARK);
        toLabel.setPadding(0, 14, 0, 5);
        layout.addView(toLabel);

        TextView to = createDateView(getToday());
        layout.addView(to);

        to.setOnClickListener(v ->
                showDatePicker(to, to.getText().toString())
        );

        modes.setOnCheckedChangeListener((group, checkedId) -> {
            boolean single = checkedId == 1;
            spinner.setEnabled(single);
            label.setEnabled(single);
        });

        new AlertDialog.Builder(context)
                .setTitle("تصدير تقارير PDF")
                .setView(layout)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("إنشاء التقرير", (dialog, which) -> {

                    String start = from.getText().toString();
                    String end = to.getText().toString();

                    if (start.compareTo(end) > 0) {
                        showError(
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية"
                        );
                        return;
                    }

                    if (ids.isEmpty()) {
                        showError("لا توجد مؤسسات مسجلة");
                        return;
                    }

                    int mode = modes.getCheckedRadioButtonId();

                    if (mode == 1) {
                        int position =
                                spinner.getSelectedItemPosition();

                        if (position < 0 || position >= ids.size()) {
                            showError("يرجى اختيار المؤسسة");
                            return;
                        }

                        exportedUris.clear();

                        File file = exportSchoolPDF(
                                ids.get(position),
                                names.get(position),
                                start,
                                end
                        );

                        if (file != null) {
                            Uri uri = saveToDownloads(file);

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

    private TextView createDateView(String value) {
        TextView view = new TextView(context);

        view.setText(value);
        view.setTextSize(15);
        view.setTextColor(BLUE);
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setPadding(14, 12, 14, 12);
        view.setBackgroundColor(LIGHT_BLUE);

        return view;
    }

    // إنشاء تقرير مؤسسة واحدة
    public File exportSchoolPDF(
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {
        PdfWriter writer = null;

        try {
            File file = new File(
                    getExportDirectory(),
                    safeFileName(schoolName) + "_تقرير.pdf"
            );

            writer = new PdfWriter();

            writeSchoolReport(
                    writer,
                    schoolId,
                    schoolName,
                    startDate,
                    endDate
            );

            writer.finish(file);
            writer = null;

            return file;

        } catch (Exception e) {
            showError("تعذر إنشاء تقرير المؤسسة");
            return null;

        } finally {
            if (writer != null) {
                writer.close();
            }
        }
    }

    // كل مؤسسة في ملف مستقل
    public void exportEachSchoolPDF(
            String startDate,
            String endDate
    ) {
        exportedUris.clear();

        Cursor cursor = null;

        try {
            cursor = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (cursor.moveToNext()) {
                File file = exportSchoolPDF(
                        cursor.getLong(0),
                        cursor.getString(1),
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
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    // جميع المؤسسات في ملف PDF واحد
    public void exportAllSchoolsPDF(
            String startDate,
            String endDate
    ) {
        exportedUris.clear();

        Cursor cursor = null;
        PdfWriter writer = null;

        try {
            File file = new File(
                    getExportDirectory(),
                    "تقارير_جميع_المؤسسات.pdf"
            );

            writer = new PdfWriter();

            cursor = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            boolean first = true;

            while (cursor.moveToNext()) {
                if (!first) {
                    writer.newPage();
                }

                writeSchoolReport(
                        writer,
                        cursor.getLong(0),
                        cursor.getString(1),
                        startDate,
                        endDate
                );

                first = false;
            }

            if (first) {
                writer.beginReport(
                        "تقارير المؤسسات",
                        startDate,
                        endDate
                );
                writer.section("لا توجد مؤسسات مسجلة");
            }

            cursor.close();
            cursor = null;

            writer.finish(file);
            writer = null;

            Uri uri = saveToDownloads(file);

            if (uri != null) {
                exportedUris.add(uri);
            }

            showExportActions();

        } catch (Exception e) {
            showError("تعذر إنشاء ملف التقارير");

        } finally {
            if (cursor != null) {
                cursor.close();
            }

            if (writer != null) {
                writer.close();
            }
        }
    }
        // حفظ PDF في مجلد التنزيلات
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

                if (uri == null) {
                    return null;
                }

                try (
                        InputStream input = new FileInputStream(source);
                        OutputStream output =
                                context.getContentResolver()
                                        .openOutputStream(uri)
                ) {
                    if (output == null) {
                        throw new Exception("تعذر فتح ملف التنزيل");
                    }

                    byte[] buffer = new byte[8192];
                    int length;

                    while ((length = input.read(buffer)) != -1) {
                        output.write(buffer, 0, length);
                    }

                    output.flush();
                }

                ContentValues completed = new ContentValues();
                completed.put(MediaStore.Downloads.IS_PENDING, 0);

                context.getContentResolver().update(
                        uri,
                        completed,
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
                        InputStream input = new FileInputStream(source);
                        OutputStream output =
                                new FileOutputStream(destination)
                ) {
                    byte[] buffer = new byte[8192];
                    int length;

                    while ((length = input.read(buffer)) != -1) {
                        output.write(buffer, 0, length);
                    }
                }

                return Uri.fromFile(destination);
            }

        } catch (Exception e) {
            showError("تعذر حفظ ملف PDF في التنزيلات");
            return null;
        }
    }

    // خيارات ما بعد إنشاء التقرير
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
                .setTitle("تم إنشاء التقرير")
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

    private void openFirstPdf() {
        try {
            if (exportedUris.isEmpty()) {
                return;
            }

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
            showError("لا يوجد تطبيق مناسب لفتح ملفات PDF");
        }
    }

    private void sharePdfs() {
        try {
            if (exportedUris.isEmpty()) {
                return;
            }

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
                            "مشاركة تقارير UstadhPro"
                    )
            );

        } catch (Exception e) {
            showError("تعذرت مشاركة ملفات PDF");
        }
    }

    // بيانات صف واحد في جدول الأفواج
    private static class GroupRow {
        String level;
        String name;
        int sessions;
        int attendance;
        double averagePrice;
        double income;
    }

    // بيانات صف واحد في جدول التلاميذ
    private static class StudentRow {
        String name;
        int sessions;
        double averagePrice;
        double income;
    }

    // جميع بيانات التقرير المالي
    private static class ReportData {
        String schoolName = "";
        String address = "";
        String phone = "";

        ArrayList<GroupRow> groups = new ArrayList<>();
        ArrayList<StudentRow> students = new ArrayList<>();

        double groupIncome;
        double individualIncome;
        double totalDue;
        double totalPaid;
        double remaining;
    }

    // تجهيز التقرير كاملاً
    private ReportData loadReportData(
            long schoolId,
            String startDate,
            String endDate
    ) {
        ReportData data = new ReportData();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // معلومات المؤسسة
        Cursor c = null;

        try {
            c = db.rawQuery(
                    "SELECT name, address, phone " +
                    "FROM schools WHERE id = ?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (c.moveToFirst()) {
                data.schoolName = value(c, 0);
                data.address = value(c, 1);
                data.phone = value(c, 2);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }

        // جميع الأفواج حتى التي لا تملك حصصاً
        c = null;

        try {
            c = db.rawQuery(
                    "SELECT " +
                    "g.level, " +
                    "g.group_name, " +
                    "COUNT(gs.id), " +
                    "COALESCE(SUM(gs.present_count), 0), " +
                    "CASE WHEN COALESCE(SUM(gs.present_count), 0) > 0 " +
                    "THEN SUM(gs.present_count * gs.price_per_student) * 1.0 " +
                    "/ SUM(gs.present_count) ELSE 0 END, " +
                    "COALESCE(SUM(gs.present_count * gs.price_per_student), 0) " +
                    "FROM groups_table g " +
                    "LEFT JOIN group_sessions gs " +
                    "ON gs.group_id = g.id " +
                    "AND gs.session_date BETWEEN ? AND ? " +
                    "WHERE g.school_id = ? " +
                    "GROUP BY g.id, g.level, g.group_name " +
                    "ORDER BY g.level, g.group_name",
                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            while (c.moveToNext()) {
                GroupRow row = new GroupRow();

                row.level = value(c, 0);
                row.name = value(c, 1);
                row.sessions = c.getInt(2);
                row.attendance = c.getInt(3);
                row.averagePrice = c.getDouble(4);
                row.income = c.getDouble(5);

                data.groups.add(row);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }

        // جميع التلاميذ حتى الذين لا يملكون حصصاً فردية
        c = null;

        try {
            c = db.rawQuery(
                    "SELECT " +
                    "st.name, " +
                    "COUNT(i.id), " +
                    "COALESCE(AVG(i.amount), 0), " +
                    "COALESCE(SUM(i.amount), 0) " +
                    "FROM students st " +
                    "LEFT JOIN individual_sessions i " +
                    "ON i.student_id = st.id " +
                    "AND i.session_date BETWEEN ? AND ? " +
                    "WHERE st.school_id = ? " +
                    "GROUP BY st.id, st.name " +
                    "ORDER BY st.name",
                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            while (c.moveToNext()) {
                StudentRow row = new StudentRow();

                row.name = value(c, 0);
                row.sessions = c.getInt(1);
                row.averagePrice = c.getDouble(2);
                row.income = c.getDouble(3);

                data.students.add(row);
            }
        } finally {
            if (c != null) {
                c.close();
            }
        }

        // المداخيل الجماعية
        data.groupIncome = getScalar(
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

        // المداخيل الفردية
        data.individualIncome = getScalar(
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

        // المبالغ المحصلة من الأفواج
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

        // المبالغ المحصلة من الحصص الفردية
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

        data.totalDue =
                data.groupIncome + data.individualIncome;

        data.totalPaid =
                groupPaid + individualPaid;

        data.remaining =
                data.totalDue - data.totalPaid;

        return data;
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
            if (c != null) {
                c.close();
            }
        }

        return 0;
    }

    private String value(Cursor cursor, int index) {
        String result = cursor.getString(index);
        return result == null ? "" : result;
    }

    private String money(double amount) {
        return String.format(
                Locale.US,
                "%,.2f دج",
                amount
        );
    }

    private void showError(String message) {
        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // التوافق مع MainActivity
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // لا يحتاج التصدير الحالي إلى اختيار ملف خارجي.
    }
        // كتابة تقرير مؤسسة واحدة
    private void writeSchoolReport(
            PdfWriter writer,
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {
        ReportData data = loadReportData(
                schoolId,
                startDate,
                endDate
        );

        writer.beginReport(
                data.schoolName.isEmpty()
                        ? schoolName
                        : data.schoolName,
                startDate,
                endDate
        );

        writer.drawReport(data);
    }

    // محرك إنشاء PDF
    private class PdfWriter {

        private static final int PAGE_WIDTH = 595;
        private static final int PAGE_HEIGHT = 842;

        private static final float MARGIN = 30;
        private static final float CONTENT_WIDTH =
                PAGE_WIDTH - MARGIN * 2;

        private PdfDocument document;
        private PdfDocument.Page page;
        private Canvas canvas;

        private float y;
        private int pageNumber = 0;
        private boolean finished = false;

        PdfWriter() {
            document = new PdfDocument();
            startPage();
        }

        // إنشاء صفحة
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

            canvas.drawColor(WHITE);

            drawHeader();
            drawFooterBackground();

            y = 126;
        }

        // رأس الصفحة
        private void drawHeader() {

            Paint navy = new Paint(Paint.ANTI_ALIAS_FLAG);
            navy.setColor(NAVY);

            Path header = new Path();

            header.moveTo(0, 0);
            header.lineTo(PAGE_WIDTH, 0);
            header.lineTo(PAGE_WIDTH, 94);

            header.cubicTo(
                    465, 128,
                    350, 103,
                    250, 119
            );

            header.cubicTo(
                    145, 138,
                    65, 119,
                    0, 105
            );

            header.close();

            canvas.drawPath(header, navy);

            Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
            gold.setColor(GOLD);
            gold.setStyle(Paint.Style.STROKE);
            gold.setStrokeWidth(3.5f);

            Path curve = new Path();

            curve.moveTo(0, 109);

            curve.cubicTo(
                    125, 145,
                    210, 126,
                    310, 116
            );

            curve.cubicTo(
                    420, 102,
                    500, 130,
                    PAGE_WIDTH, 102
            );

            canvas.drawPath(curve, gold);

            drawLogo();

            drawText(
                    "USTADHPRO",
                    112,
                    48,
                    21,
                    WHITE,
                    Typeface.BOLD,
                    false
            );

            drawText(
                    "SMART EDUCATION MANAGEMENT",
                    112,
                    68,
                    7,
                    GOLD,
                    Typeface.BOLD,
                    false
            );

            drawText(
                    "التقرير الإداري والمالي",
                    560,
                    58,
                    18,
                    WHITE,
                    Typeface.BOLD,
                    true
            );
        }

        // شعار U
        private void drawLogo() {

            Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
            gold.setColor(GOLD);
            gold.setStyle(Paint.Style.STROKE);
            gold.setStrokeWidth(7);
            gold.setStrokeCap(Paint.Cap.ROUND);

            Path uShape = new Path();

            uShape.moveTo(42, 35);
            uShape.lineTo(42, 73);

            uShape.quadTo(
                    42, 98,
                    66, 98
            );

            uShape.quadTo(
                    90, 98,
                    90, 73
            );

            uShape.lineTo(90, 35);

            canvas.drawPath(uShape, gold);

            Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
            cap.setColor(GOLD);

            Path hat = new Path();

            hat.moveTo(35, 23);
            hat.lineTo(66, 11);
            hat.lineTo(98, 23);
            hat.lineTo(66, 35);
            hat.close();

            canvas.drawPath(hat, cap);

            canvas.drawRect(
                    63,
                    32,
                    69,
                    42,
                    cap
            );
        }

        // خلفية التذييل
        private void drawFooterBackground() {

            Paint navy = new Paint(Paint.ANTI_ALIAS_FLAG);
            navy.setColor(NAVY);

            Path footer = new Path();

            footer.moveTo(0, 797);

            footer.cubicTo(
                    115, 768,
                    205, 810,
                    305, 792
            );

            footer.cubicTo(
                    420, 770,
                    505, 770,
                    PAGE_WIDTH, 795
            );

            footer.lineTo(PAGE_WIDTH, PAGE_HEIGHT);
            footer.lineTo(0, PAGE_HEIGHT);
            footer.close();

            canvas.drawPath(footer, navy);

            Paint gold = new Paint(Paint.ANTI_ALIAS_FLAG);
            gold.setColor(GOLD);
            gold.setStyle(Paint.Style.STROKE);
            gold.setStrokeWidth(3);

            Path curve = new Path();

            curve.moveTo(0, 797);

            curve.cubicTo(
                    115, 768,
                    205, 810,
                    305, 792
            );

            curve.cubicTo(
                    420, 770,
                    505, 770,
                    PAGE_WIDTH, 795
            );

            canvas.drawPath(curve, gold);
        }

        // عنوان التقرير والفترة
        void beginReport(
                String schoolName,
                String startDate,
                String endDate
        ) {
            drawText(
                    "التقرير الإداري والمالي",
                    PAGE_WIDTH / 2f,
                    y,
                    16,
                    NAVY,
                    Typeface.BOLD,
                    true
            );

            y += 21;

            drawText(
                    "المؤسسة: " + schoolName,
                    PAGE_WIDTH / 2f,
                    y,
                    10,
                    DARK,
                    Typeface.BOLD,
                    true
            );

            y += 17;

            drawText(
                    "الفترة: من " + startDate + " إلى " + endDate,
                    PAGE_WIDTH / 2f,
                    y,
                    8,
                    GRAY,
                    Typeface.BOLD,
                    true
            );

            y += 21;
        }

        // رسم التقرير كاملاً في صفحة واحدة
        void drawReport(ReportData data) {

            int totalRows =
                    data.groups.size() + data.students.size();

            float estimatedHeight =
                    390 + totalRows * 20f;

            float availableHeight = 640f;

            float scale = Math.min(
                    1f,
                    availableHeight / estimatedHeight
            );

            scale = Math.max(0.18f, scale);

            drawInstitutionInfo(data, scale);
            drawGroupTable(data, scale);
            drawStudentTable(data, scale);
            drawFinancialCards(data, scale);
        }

        // معلومات المؤسسة
        private void drawInstitutionInfo(
                ReportData data,
                float scale
        ) {
            section("معلومات المؤسسة", scale);

            float height = 54 * scale;
            float top = y;

            roundedRect(
                    MARGIN,
                    top,
                    PAGE_WIDTH - MARGIN,
                    top + height,
                    7,
                    LIGHT_BLUE,
                    BORDER
            );

            float column = CONTENT_WIDTH / 3f;

            drawInfoColumn(
                    MARGIN + column * 2,
                    top,
                    column,
                    "اسم المؤسسة",
                    data.schoolName,
                    scale
            );

            drawInfoColumn(
                    MARGIN + column,
                    top,
                    column,
                    "العنوان",
                    data.address,
                    scale
            );

            drawInfoColumn(
                    MARGIN,
                    top,
                    column,
                    "الهاتف",
                    data.phone,
                    scale
            );

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(GOLD);
            line.setStrokeWidth(1);

            canvas.drawLine(
                    MARGIN + column,
                    top + 7 * scale,
                    MARGIN + column,
                    top + height - 7 * scale,
                    line
            );

            canvas.drawLine(
                    MARGIN + column * 2,
                    top + 7 * scale,
                    MARGIN + column * 2,
                    top + height - 7 * scale,
                    line
            );

            y += height + 7 * scale;
        }

        private void drawInfoColumn(
                float left,
                float top,
                float width,
                String label,
                String value,
                float scale
        ) {
            drawText(
                    label,
                    left + width / 2f,
                    top + 19 * scale,
                    9 * scale,
                    NAVY,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    value,
                    left + width / 2f,
                    top + 39 * scale,
                    8 * scale,
                    DARK,
                    Typeface.BOLD,
                    true
            );
        }

        private void section(String title) {
    section(title, 1f);
        }
        
        // عنوان القسم
        private void section(
                String title,
                float scale
        ) {
            float height = 25 * scale;

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(GOLD);
            line.setStrokeWidth(1.2f * scale);

            canvas.drawLine(
                    MARGIN,
                    y + height / 2f,
                    PAGE_WIDTH - MARGIN,
                    y + height / 2f,
                    line
            );

            roundedRect(
                    PAGE_WIDTH - MARGIN - 205 * scale,
                    y,
                    PAGE_WIDTH - MARGIN,
                    y + height,
                    5 * scale,
                    NAVY,
                    NAVY
            );

            drawText(
                    title,
                    PAGE_WIDTH - MARGIN - 12 * scale,
                    y + 17 * scale,
                    10 * scale,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            y += height + 5 * scale;
        }

        // جدول الأفواج الجماعية
        private void drawGroupTable(
                ReportData data,
                float scale
        ) {
            section("المستويات والأفواج الجماعية", scale);

            float rowHeight = 19 * scale;

            float[] widths = {
                    92, 100, 75, 65, 75, 98
            };

            String[] headers = {
                    "المستوى",
                    "الفوج",
                    "عدد الحصص",
                    "الحضور",
                    "سعر الفرد",
                    "المداخيل"
            };

            drawTableHeader(headers, widths, rowHeight, scale);

            int sessionsTotal = 0;
            int attendanceTotal = 0;
            double incomeTotal = 0;

            for (int i = 0; i < data.groups.size(); i++) {
                GroupRow row = data.groups.get(i);

                String[] values = {
                        row.level,
                        row.name,
                        String.valueOf(row.sessions),
                        String.valueOf(row.attendance),
                        money(row.averagePrice),
                        money(row.income)
                };

                int background =
                        i % 2 == 0 ? WHITE : LIGHT_BLUE;

                drawTableRow(
                        values,
                        widths,
                        rowHeight,
                        background,
                        scale
                );

                sessionsTotal += row.sessions;
                attendanceTotal += row.attendance;
                incomeTotal += row.income;
            }

            String[] totalValues = {
                    "",
                    "المجموع",
                    String.valueOf(sessionsTotal),
                    String.valueOf(attendanceTotal),
                    "",
                    money(incomeTotal)
            };

            drawTableRow(
                    totalValues,
                    widths,
                    rowHeight,
                    LIGHT_GOLD,
                    scale
            );

            y += 5 * scale;
        }

        // جدول التلاميذ الفرديين
        private void drawStudentTable(
                ReportData data,
                float scale
        ) {
            section("قائمة التلاميذ للحصص الفردية", scale);

            float rowHeight = 19 * scale;

            float[] widths = {
                    175, 90, 125, 115
            };

            String[] headers = {
                    "اسم التلميذ",
                    "عدد الحصص",
                    "متوسط سعر الحصة",
                    "المداخيل"
            };

            drawTableHeader(headers, widths, rowHeight, scale);

            int sessionsTotal = 0;
            double incomeTotal = 0;

            for (int i = 0; i < data.students.size(); i++) {
                StudentRow row = data.students.get(i);

                String[] values = {
                        row.name,
                        String.valueOf(row.sessions),
                        money(row.averagePrice),
                        money(row.income)
                };

                int background =
                        i % 2 == 0 ? WHITE : LIGHT_BLUE;

                drawTableRow(
                        values,
                        widths,
                        rowHeight,
                        background,
                        scale
                );

                sessionsTotal += row.sessions;
                incomeTotal += row.income;
            }

            String[] totalValues = {
                    "المجموع",
                    String.valueOf(sessionsTotal),
                    "",
                    money(incomeTotal)
            };

            drawTableRow(
                    totalValues,
                    widths,
                    rowHeight,
                    LIGHT_GOLD,
                    scale
            );

            y += 5 * scale;
        }
                // رأس الجدول
        private void drawTableHeader(
                String[] headers,
                float[] originalWidths,
                float height,
                float scale
        ) {
            float[] widths = fitWidths(originalWidths);
            float x = MARGIN;

            for (int i = 0; i < headers.length; i++) {
                drawCell(
                        x,
                        y,
                        widths[i],
                        height,
                        headers[i],
                        NAVY,
                        WHITE,
                        7.5f * scale,
                        true,
                        scale
                );

                x += widths[i];
            }

            y += height;
        }

        // صف من الجدول
        private void drawTableRow(
                String[] values,
                float[] originalWidths,
                float height,
                int background,
                float scale
        ) {
            float[] widths = fitWidths(originalWidths);
            float x = MARGIN;

            for (int i = 0; i < values.length; i++) {
                drawCell(
                        x,
                        y,
                        widths[i],
                        height,
                        values[i],
                        background,
                        DARK,
                        7.2f * scale,
                        i == 0 || i == values.length - 1,
                        scale
                );

                x += widths[i];
            }

            y += height;
        }

        // ضبط عرض الأعمدة حتى تملأ عرض الصفحة
        private float[] fitWidths(float[] original) {
            float total = 0;

            for (float width : original) {
                total += width;
            }

            float[] result = new float[original.length];

            if (total <= 0) {
                return result;
            }

            for (int i = 0; i < original.length; i++) {
                result[i] =
                        original[i] * CONTENT_WIDTH / total;
            }

            return result;
        }

        // رسم خلية
        private void drawCell(
                float left,
                float top,
                float width,
                float height,
                String value,
                int background,
                int textColor,
                float textSize,
                boolean bold,
                float scale
        ) {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(background);

            canvas.drawRect(
                    left,
                    top,
                    left + width,
                    top + height,
                    bg
            );

            Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setColor(BORDER);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(
                    Math.max(0.35f, 0.7f * scale)
            );

            canvas.drawRect(
                    left,
                    top,
                    left + width,
                    top + height,
                    border
            );

            drawText(
                    value == null ? "" : value,
                    left + width / 2f,
                    top + height / 2f + textSize * 0.34f,
                    Math.max(3.5f, textSize),
                    textColor,
                    bold ? Typeface.BOLD : Typeface.NORMAL,
                    true
            );
        }

        // البطاقات المالية
        private void drawFinancialCards(
                ReportData data,
                float scale
        ) {
            section("الحصيلة المالية", scale);

            float gap = 7 * scale;
            float cardHeight = 57 * scale;

            float cardWidth =
                    (CONTENT_WIDTH - gap * 2) / 3f;

            financialCard(
                    MARGIN,
                    y,
                    cardWidth,
                    cardHeight,
                    "المداخيل الجماعية",
                    money(data.groupIncome),
                    LIGHT_BLUE,
                    BLUE,
                    scale
            );

            financialCard(
                    MARGIN + cardWidth + gap,
                    y,
                    cardWidth,
                    cardHeight,
                    "المداخيل الفردية",
                    money(data.individualIncome),
                    LIGHT_GREEN,
                    GREEN,
                    scale
            );

            financialCard(
                    MARGIN + (cardWidth + gap) * 2,
                    y,
                    cardWidth,
                    cardHeight,
                    "مجموع المستحقات",
                    money(data.totalDue),
                    LIGHT_GOLD,
                    Color.rgb(145, 105, 25),
                    scale
            );

            y += cardHeight + gap;

            float secondWidth =
                    (CONTENT_WIDTH - gap) / 2f;

            financialCard(
                    MARGIN,
                    y,
                    secondWidth,
                    cardHeight,
                    "المبالغ المحصلة",
                    money(data.totalPaid),
                    LIGHT_GREEN,
                    GREEN,
                    scale
            );

            financialCard(
                    MARGIN + secondWidth + gap,
                    y,
                    secondWidth,
                    cardHeight,
                    "المبلغ المتبقي",
                    money(data.remaining),
                    LIGHT_RED,
                    RED,
                    scale
            );

            y += cardHeight + 5 * scale;
        }

        // رسم بطاقة مالية
        private void financialCard(
                float left,
                float top,
                float width,
                float height,
                String label,
                String amount,
                int background,
                int accent,
                float scale
        ) {
            roundedRect(
                    left,
                    top,
                    left + width,
                    top + height,
                    7 * scale,
                    background,
                    accent
            );

            drawText(
                    label,
                    left + width / 2f,
                    top + 21 * scale,
                    8.5f * scale,
                    DARK,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    amount,
                    left + width / 2f,
                    top + 42 * scale,
                    10 * scale,
                    accent,
                    Typeface.BOLD,
                    true
            );
        }

        // مستطيل بحواف دائرية
        private void roundedRect(
                float left,
                float top,
                float right,
                float bottom,
                float radius,
                int background,
                int borderColor
        ) {
            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(background);

            canvas.drawRoundRect(
                    left,
                    top,
                    right,
                    bottom,
                    radius,
                    radius,
                    bg
            );

            Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setColor(borderColor);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(0.8f);

            canvas.drawRoundRect(
                    left,
                    top,
                    right,
                    bottom,
                    radius,
                    radius,
                    border
            );
        }

        // كتابة النص مع دعم الاتجاه العربي
        private void drawText(
                String value,
                float x,
                float baseline,
                float size,
                int color,
                int style,
                boolean centered
        ) {
            if (value == null || value.isEmpty()) {
                return;
            }

            TextPaint paint = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            paint.setColor(color);
            paint.setTextSize(Math.max(3.5f, size));

            paint.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            style
                    )
            );

            paint.setTextAlign(
                    centered
                            ? Paint.Align.CENTER
                            : Paint.Align.RIGHT
            );

            paint.setSubpixelText(true);

            canvas.drawText(
                    value,
                    x,
                    baseline,
                    paint
            );
        }

        // تذييل الصفحة
        private void drawFooter() {
            drawText(
                    "USTADHPRO",
                    MARGIN + 45,
                    825,
                    10,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    "إدارة تعليمية أكثر تنظيماً",
                    PAGE_WIDTH / 2f,
                    825,
                    9,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    "صفحة " + pageNumber,
                    PAGE_WIDTH - MARGIN - 40,
                    825,
                    9,
                    WHITE,
                    Typeface.BOLD,
                    true
            );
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

        // إنهاء وحفظ ملف PDF
        void finish(File file) throws Exception {
            if (finished) {
                return;
            }

            if (page != null) {
                drawFooter();
                document.finishPage(page);
                page = null;
            }

            try (FileOutputStream output =
                         new FileOutputStream(file)) {

                document.writeTo(output);
                output.flush();
            }

            document.close();
            finished = true;
        }

        // إغلاق المحرك عند حدوث خطأ
        void close() {
            if (finished) {
                return;
            }

            try {
                if (page != null) {
                    document.finishPage(page);
                    page = null;
                }

                document.close();
            } catch (Exception ignored) {
            }

            finished = true;
        }
    }
}
