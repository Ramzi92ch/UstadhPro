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
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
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

    // ألوان الهوية المعتمدة
    private static final int NAVY =
            Color.rgb(13, 37, 76);

    private static final int BLUE =
            Color.rgb(42, 105, 190);

    private static final int GOLD =
            Color.rgb(218, 177, 75);

    private static final int LIGHT_BLUE =
            Color.rgb(232, 242, 255);

    private static final int LIGHT_GREEN =
            Color.rgb(222, 244, 232);

    private static final int GREEN =
            Color.rgb(25, 132, 88);

    private static final int LIGHT_RED =
            Color.rgb(255, 230, 230);

    private static final int RED =
            Color.rgb(174, 42, 52);

    private static final int LIGHT_GOLD =
            Color.rgb(255, 243, 207);

    private static final int DARK =
            Color.rgb(25, 38, 60);

    private static final int GRAY =
            Color.rgb(110, 120, 135);

    private static final int BORDER =
            Color.rgb(178, 190, 207);

    private static final int WHITE = Color.WHITE;

    public ExportHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // مجلد حفظ ملفات العمل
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

    private String getToday() {

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    private String getMonthStart() {

        Calendar calendar = Calendar.getInstance();

        calendar.set(Calendar.DAY_OF_MONTH, 1);

        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(calendar.getTime());
    }

    private String safeFileName(String name) {

        if (name == null || name.trim().isEmpty()) {
            return "UstadhPro";
        }

        return name.replaceAll(
                "[\\\\/:*?\"<>|]",
                "_"
        ).trim();
    }

    // اختيار التاريخ
    private void showDatePicker(
            TextView target,
            String initialDate
    ) {

        Calendar calendar = Calendar.getInstance();

        try {
            String[] p = initialDate.split("-");

            calendar.set(
                    Integer.parseInt(p[0]),
                    Integer.parseInt(p[1]) - 1,
                    Integer.parseInt(p[2])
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

    // واجهة التصدير
    public void showPdfExportDialog() {

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(30, 20, 30, 15);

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
        label.setPadding(0, 15, 0, 5);
        layout.addView(label);

        Spinner spinner = new Spinner(context);

        ArrayList<String> names = new ArrayList<>();
        ArrayList<Long> ids = new ArrayList<>();

        Cursor c = null;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (c.moveToNext()) {
                ids.add(c.getLong(0));
                names.add(c.getString(1));
            }

        } finally {
            if (c != null) c.close();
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
        fromLabel.setPadding(0, 15, 0, 5);
        layout.addView(fromLabel);

        TextView from = createDateView(getMonthStart());
        layout.addView(from);

        from.setOnClickListener(v ->
                showDatePicker(from, from.getText().toString())
        );

        TextView toLabel = new TextView(context);
        toLabel.setText("إلى تاريخ");
        toLabel.setTextColor(DARK);
        toLabel.setPadding(0, 15, 0, 5);
        layout.addView(toLabel);

        TextView to = createDateView(getToday());
        layout.addView(to);

        to.setOnClickListener(v ->
                showDatePicker(to, to.getText().toString())
        );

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

                        int pos = spinner.getSelectedItemPosition();

                        if (pos < 0 || pos >= ids.size()) {
                            showError("يرجى اختيار المؤسسة");
                            return;
                        }

                        exportedUris.clear();

                        File file = exportSchoolPDF(
                                ids.get(pos),
                                names.get(pos),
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

        Cursor c = null;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id, name FROM schools ORDER BY name",
                    null
            );

            while (c.moveToNext()) {

                File file = exportSchoolPDF(
                        c.getLong(0),
                        c.getString(1),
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

        Cursor c = null;
        PdfWriter writer = null;

        try {
            File file = new File(
                    getExportDirectory(),
                    "تقارير_جميع_المؤسسات.pdf"
            );

            writer = new PdfWriter();

            c = dbHelper.getReadableDatabase().rawQuery(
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
                writer.beginReport(
                        "تقارير المؤسسات",
                        startDate,
                        endDate
                );

                writer.section("لا توجد مؤسسات مسجلة");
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
        // حفظ التقرير في مجلد التنزيلات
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
                        InputStream input =
                                new java.io.FileInputStream(source);

                        OutputStream output =
                                context.getContentResolver()
                                        .openOutputStream(uri)
                ) {

                    if (output == null) {
                        throw new Exception("تعذر فتح ملف التنزيل");
                    }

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
                        InputStream input =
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
            showError("تعذر حفظ ملف PDF في التنزيلات");
            return null;
        }
    }

    // خيارات التقرير بعد إنشائه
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
            showError("لا يوجد تطبيق لفتح ملفات PDF");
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
                            "مشاركة تقارير PDF"
                    )
            );

        } catch (Exception e) {
            showError("تعذرت مشاركة ملفات PDF");
        }
    }

    // بناء تقرير المؤسسة
    private void writeSchoolReport(
            PdfWriter writer,
            long schoolId,
            String schoolName,
            String startDate,
            String endDate
    ) {

        writer.beginReport(
                schoolName,
                startDate,
                endDate
        );

        addSchoolInformation(writer, schoolId);

        addGroupSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );

        // الصفحة الثانية: الحصص الفردية والحصيلة
        writer.newPage();

        addIndividualSummary(
                writer,
                schoolId,
                startDate,
                endDate
        );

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

        Cursor c = null;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT name, address, phone " +
                    "FROM schools WHERE id = ?",
                    new String[]{
                            String.valueOf(schoolId)
                    }
            );

            if (c.moveToFirst()) {

                writer.institutionInfo(
                        value(c, 0),
                        value(c, 1),
                        value(c, 2)
                );
            }

        } catch (Exception e) {
            writer.institutionInfo(
                    "",
                    "",
                    ""
            );
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    // جدول المستويات والأفواج الجماعية
    private void addGroupSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        Cursor c = null;

        int totalSessions = 0;
        int totalAttendance = 0;
        double totalIncome = 0;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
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
                    "HAVING COUNT(gs.id) > 0 " +
                    "ORDER BY g.level, g.group_name",

                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            writer.beginGroupTable();

            while (c.moveToNext()) {

                String level = value(c, 0);
                String groupName = value(c, 1);

                int sessions = c.getInt(2);
                int attendance = c.getInt(3);

                double averagePrice = c.getDouble(4);
                double income = c.getDouble(5);

                totalSessions += sessions;
                totalAttendance += attendance;
                totalIncome += income;

                writer.groupRow(
                        level,
                        groupName,
                        String.valueOf(sessions),
                        String.valueOf(attendance),
                        money(averagePrice),
                        money(income)
                );
            }

            writer.groupTotal(
                    totalSessions,
                    totalAttendance,
                    totalIncome
            );

            writer.endGroupTable();

        } catch (Exception e) {
            writer.noData("تعذر استخراج بيانات الأفواج الجماعية");
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    // جدول قائمة التلاميذ للحصص الفردية
    private void addIndividualSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        Cursor c = null;

        try {
            c = dbHelper.getReadableDatabase().rawQuery(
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

            writer.beginIndividualTable();

            while (c.moveToNext()) {

                String studentName = value(c, 0);

                int sessions = c.getInt(1);

                double averagePrice = c.getDouble(2);

                double income = c.getDouble(3);

                writer.individualRow(
                        studentName,
                        String.valueOf(sessions),
                        money(averagePrice),
                        money(income)
                );
            }

            writer.endIndividualTable();

        } catch (Exception e) {
            writer.noData("تعذر استخراج قائمة التلاميذ");
        } finally {
            if (c != null) {
                c.close();
            }
        }
    }

    // بطاقات الحصيلة المالية
    private void addFinancialSummary(
            PdfWriter writer,
            long schoolId,
            String startDate,
            String endDate
    ) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        double groupIncome = getScalar(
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

        double individualIncome = getScalar(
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

        double totalDue =
                groupIncome + individualIncome;

        double totalPaid =
                groupPaid + individualPaid;

        double remaining =
                totalDue - totalPaid;

        writer.financialCards(
                groupIncome,
                individualIncome,
                totalDue,
                totalPaid,
                remaining
        );
    }

    // استخراج رقم من قاعدة البيانات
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

    private String value(Cursor c, int index) {

        String result = c.getString(index);

        return result == null ? "" : result;
    }

    private String money(double amount) {

        return String.format(
                Locale.US,
                "%.2f دج",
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

    // للتوافق مع MainActivity
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // التصدير الحالي لا يحتاج إلى اختيار ملف خارجي.
    }

        // محرك رسم ملف PDF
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

        private boolean groupTableStarted = false;
        private boolean individualTableStarted = false;

        PdfWriter() {
            document = new PdfDocument();
            startPage();
        }

        // بدء صفحة جديدة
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

            y = 145;
        }

        // الرأس المنحني
        private void drawHeader() {

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(NAVY);

            Path header = new Path();

            header.moveTo(0, 0);
            header.lineTo(PAGE_WIDTH, 0);
            header.lineTo(PAGE_WIDTH, 105);

            header.cubicTo(
                    475, 145,
                    350, 105,
                    245, 132
            );

            header.cubicTo(
                    150, 155,
                    65, 135,
                    0, 112
            );

            header.close();

            canvas.drawPath(header, p);

            Paint goldPaint =
                    new Paint(Paint.ANTI_ALIAS_FLAG);

            goldPaint.setColor(GOLD);
            goldPaint.setStyle(Paint.Style.STROKE);
            goldPaint.setStrokeWidth(5);

            Path goldCurve = new Path();

            goldCurve.moveTo(0, 116);

            goldCurve.cubicTo(
                    130, 165,
                    220, 138,
                    320, 125
            );

            goldCurve.cubicTo(
                    425, 108,
                    500, 145,
                    PAGE_WIDTH, 111
            );

            canvas.drawPath(goldCurve, goldPaint);

            drawLogo();

            drawText(
                    "USTADHPRO",
                    92,
                    52,
                    22,
                    WHITE,
                    Typeface.BOLD,
                    false
            );

            drawText(
                    "إدارة أسهل • تنظيم أفضل • نجاح مستمر",
                    92,
                    78,
                    9,
                    WHITE,
                    Typeface.NORMAL,
                    false
            );

            drawText(
                    "التقرير الإداري للمؤسسة",
                    555,
                    62,
                    19,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    "▤",
                    555,
                    103,
                    25,
                    GOLD,
                    Typeface.BOLD,
                    true
            );
        }

        // رسم شعار مبسط
        private void drawLogo() {

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(GOLD);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(9);
            p.setStrokeCap(Paint.Cap.ROUND);

            Path u = new Path();

            u.moveTo(49, 37);
            u.lineTo(49, 82);

            u.quadTo(
                    49, 112,
                    73, 112
            );

            u.quadTo(
                    96, 112,
                    96, 82
            );

            u.lineTo(96, 37);

            canvas.drawPath(u, p);

            Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
            cap.setColor(GOLD);

            Path hat = new Path();

            hat.moveTo(43, 24);
            hat.lineTo(72, 12);
            hat.lineTo(104, 24);
            hat.lineTo(73, 35);
            hat.close();

            canvas.drawPath(hat, cap);

            canvas.drawRect(
                    69,
                    32,
                    76,
                    43,
                    cap
            );
        }

        // خلفية التذييل
        private void drawFooterBackground() {

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(NAVY);

            Path footer = new Path();

            footer.moveTo(0, 790);

            footer.cubicTo(
                    100, 758,
                    190, 805,
                    290, 790
            );

            footer.cubicTo(
                    410, 775,
                    500, 760,
                    PAGE_WIDTH, 790
            );

            footer.lineTo(PAGE_WIDTH, PAGE_HEIGHT);
            footer.lineTo(0, PAGE_HEIGHT);
            footer.close();

            canvas.drawPath(footer, p);

            Paint goldLine =
                    new Paint(Paint.ANTI_ALIAS_FLAG);

            goldLine.setColor(GOLD);
            goldLine.setStyle(Paint.Style.STROKE);
            goldLine.setStrokeWidth(4);

            Path curve = new Path();

            curve.moveTo(0, 790);

            curve.cubicTo(
                    120, 758,
                    200, 810,
                    300, 790
            );

            curve.cubicTo(
                    420, 770,
                    500, 760,
                    PAGE_WIDTH, 790
            );

            canvas.drawPath(curve, goldLine);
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
                    17,
                    NAVY,
                    Typeface.BOLD,
                    true
            );

            y += 23;

            drawText(
                    "المؤسسة: " + schoolName,
                    PAGE_WIDTH / 2f,
                    y,
                    10,
                    DARK,
                    Typeface.BOLD,
                    true
            );

            y += 18;

            drawText(
                    "الفترة: من " + startDate + " إلى " + endDate,
                    PAGE_WIDTH / 2f,
                    y,
                    9,
                    GRAY,
                    Typeface.NORMAL,
                    true
            );

            y += 28;
        }

        // معلومات المؤسسة
        void institutionInfo(
                String name,
                String address,
                String phone
        ) {

            section("معلومات المؤسسة");

            float top = y;
            float height = 66;
            float column = CONTENT_WIDTH / 3f;

            roundedRect(
                    MARGIN,
                    top,
                    PAGE_WIDTH - MARGIN,
                    top + height,
                    9,
                    LIGHT_BLUE,
                    BORDER
            );

            drawInfoColumn(
                    MARGIN,
                    top,
                    column,
                    "الهاتف",
                    phone
            );

            drawInfoColumn(
                    MARGIN + column,
                    top,
                    column,
                    "العنوان",
                    address
            );

            drawInfoColumn(
                    MARGIN + column * 2,
                    top,
                    column,
                    "اسم المؤسسة",
                    name
            );

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(GOLD);
            line.setStrokeWidth(1.5f);

            canvas.drawLine(
                    MARGIN + column,
                    top + 10,
                    MARGIN + column,
                    top + height - 10,
                    line
            );

            canvas.drawLine(
                    MARGIN + column * 2,
                    top + 10,
                    MARGIN + column * 2,
                    top + height - 10,
                    line
            );

            y += height + 25;
        }

        private void drawInfoColumn(
                float left,
                float top,
                float width,
                String label,
                String value
        ) {

            drawText(
                    label,
                    left + width / 2f,
                    top + 24,
                    11,
                    NAVY,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    value,
                    left + width / 2f,
                    top + 47,
                    10,
                    DARK,
                    Typeface.NORMAL,
                    true
            );
        }

        // عنوان قسم
        private void section(String title) {

            if (y + 48 > 770) {
                newPage();
            }

            float top = y;

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(GOLD);
            line.setStrokeWidth(1.5f);

            canvas.drawLine(
                    MARGIN,
                    top + 15,
                    PAGE_WIDTH - MARGIN,
                    top + 15,
                    line
            );

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(NAVY);

            Path shape = new Path();

            shape.moveTo(PAGE_WIDTH - MARGIN - 205, top - 3);
            shape.lineTo(PAGE_WIDTH - MARGIN, top - 3);
            shape.lineTo(PAGE_WIDTH - MARGIN, top + 31);
            shape.lineTo(PAGE_WIDTH - MARGIN - 220, top + 31);
            shape.quadTo(
                    PAGE_WIDTH - MARGIN - 205,
                    top + 31,
                    PAGE_WIDTH - MARGIN - 205,
                    top - 3
            );

            shape.close();

            canvas.drawPath(shape, bg);

            drawText(
                    title,
                    PAGE_WIDTH - MARGIN - 16,
                    top + 21,
                    14,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    "◆",
                    PAGE_WIDTH - MARGIN - 18,
                    top + 20,
                    12,
                    GOLD,
                    Typeface.BOLD,
                    true
            );

            y += 48;
        }

        // جدول الأفواج
        void beginGroupTable() {

            section("المستويات والأفواج الجماعية");

            groupTableStarted = true;

            drawGroupHeader();
        }

        private void drawGroupHeader() {

            String[] headers = {
                    "مداخيل الفوج",
                    "سعر الفرد الحاضر",
                    "مجموع الحضور",
                    "عدد الحصص",
                    "الفوج",
                    "المستوى"
            };

            float[] widths = {
                    105, 110, 85, 75, 75, 69
            };

            drawTableHeader(headers, widths);
        }

        void groupRow(
                String level,
                String group,
                String sessions,
                String attendance,
                String price,
                String income
        ) {

            if (y + 42 > 770) {
                newPage();

                section("استكمال جدول الأفواج");
                drawGroupHeader();
            }

            String[] values = {
                    income,
                    price,
                    attendance,
                    sessions,
                    group,
                    level
            };

            float[] widths = {
                    105, 110, 85, 75, 75, 69
            };

            drawTableRow(values, widths, WHITE, 40);
        }

        void groupTotal(
                int sessions,
                int attendance,
                double income
        ) {

            if (y + 45 > 770) {
                newPage();
                section("مجموع الأفواج الجماعية");
            }

            float[] widths = {
                    105, 110, 85, 75, 75, 69
            };

            float x = MARGIN;

            drawCell(
                    x,
                    y,
                    widths[0],
                    38,
                    money(income),
                    NAVY,
                    WHITE,
                    11,
                    true
            );

            x += widths[0];

            drawCell(
                    x,
                    y,
                    widths[1],
                    38,
                    "",
                    LIGHT_BLUE,
                    DARK,
                    10,
                    false
            );

            x += widths[1];

            drawCell(
                    x,
                    y,
                    widths[2],
                    38,
                    String.valueOf(attendance),
                    LIGHT_BLUE,
                    NAVY,
                    12,
                    true
            );

            x += widths[2];

            drawCell(
                    x,
                    y,
                    widths[3],
                    38,
                    String.valueOf(sessions),
                    LIGHT_BLUE,
                    NAVY,
                    12,
                    true
            );

            x += widths[3];

            drawCell(
                    x,
                    y,
                    widths[4] + widths[5],
                    38,
                    "المجموع العام",
                    LIGHT_BLUE,
                    NAVY,
                    12,
                    true
            );

            y += 43;
        }

        void endGroupTable() {
            y += 20;
            groupTableStarted = false;
        }
                // ألوان التصميم
        private final int NAVY = Color.rgb(15, 31, 60);
        private final int GOLD = Color.rgb(218, 180, 95);
        private final int WHITE = Color.WHITE;
        private final int DARK = Color.rgb(30, 43, 65);
        private final int GRAY = Color.rgb(100, 110, 125);
        private final int LIGHT_BLUE = Color.rgb(235, 242, 252);
        private final int BORDER = Color.rgb(190, 203, 220);
        private final int GREEN = Color.rgb(25, 130, 90);
        private final int PALE_GREEN = Color.rgb(225, 245, 235);
        private final int RED = Color.rgb(180, 45, 55);
        private final int PALE_RED = Color.rgb(255, 232, 232);
        private final int PALE_GOLD = Color.rgb(255, 243, 210);

        // جدول التلاميذ
        void beginIndividualTable() {

            section("قائمة التلاميذ للحصص الفردية");

            individualTableStarted = true;

            drawIndividualHeader();
        }

        private void drawIndividualHeader() {

            String[] headers = {
                    "مداخيل التلميذ",
                    "متوسط سعر الحصة",
                    "عدد الحصص",
                    "اسم التلميذ"
            };

            float[] widths = {
                    130, 120, 100, 169
            };

            drawTableHeader(headers, widths);
        }

        void individualRow(
                String name,
                String sessions,
                String averagePrice,
                String income
        ) {

            if (y + 42 > 770) {
                newPage();
                section("استكمال قائمة التلاميذ");
                drawIndividualHeader();
            }

            String[] values = {
                    income,
                    averagePrice,
                    sessions,
                    name
            };

            float[] widths = {
                    130, 120, 100, 169
            };

            drawTableRow(
                    values,
                    widths,
                    WHITE,
                    40
            );
        }

        void endIndividualTable() {
            y += 20;
            individualTableStarted = false;
        }

        // رأس الجدول
        private void drawTableHeader(
                String[] headers,
                float[] widths
        ) {

            float x = MARGIN;

            for (int i = 0; i < headers.length; i++) {

                drawCell(
                        x,
                        y,
                        widths[i],
                        34,
                        headers[i],
                        NAVY,
                        WHITE,
                        9,
                        true
                );

                x += widths[i];
            }

            y += 34;
        }

        // صف من الجدول
        private void drawTableRow(
                String[] values,
                float[] widths,
                int background,
                float height
        ) {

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
                        10,
                        false
                );

                x += widths[i];
            }

            y += height;
        }

        // خلية الجدول
        private void drawCell(
                float x,
                float top,
                float width,
                float height,
                String value,
                int background,
                int textColor,
                float textSize,
                boolean bold
        ) {

            Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
            bg.setColor(background);

            canvas.drawRect(
                    x,
                    top,
                    x + width,
                    top + height,
                    bg
            );

            Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
            border.setColor(BORDER);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(0.8f);

            canvas.drawRect(
                    x,
                    top,
                    x + width,
                    top + height,
                    border
            );

            drawText(
                    value == null ? "" : value,
                    x + width / 2f,
                    top + height / 2f + textSize / 3f,
                    textSize,
                    textColor,
                    bold ? Typeface.BOLD : Typeface.NORMAL,
                    true
            );
        }

        // البطاقات المالية
        void financialSummary(
                double groupIncome,
                double individualIncome,
                double totalDue,
                double totalPaid,
                double remaining
        ) {

            section("الحصيلة المالية");

            if (y + 180 > 770) {
                newPage();
                section("الحصيلة المالية");
            }

            float gap = 9;
            float cardWidth = (CONTENT_WIDTH - gap * 2) / 3f;
            float cardHeight = 80;

            // الصف الأول
            financialCard(
                    MARGIN,
                    y,
                    cardWidth,
                    cardHeight,
                    "مداخيل الحصص الجماعية",
                    money(groupIncome),
                    LIGHT_BLUE,
                    Color.rgb(40, 100, 180)
            );

            financialCard(
                    MARGIN + cardWidth + gap,
                    y,
                    cardWidth,
                    cardHeight,
                    "مداخيل الحصص الفردية",
                    money(individualIncome),
                    PALE_GREEN,
                    GREEN
            );

            financialCard(
                    MARGIN + (cardWidth + gap) * 2,
                    y,
                    cardWidth,
                    cardHeight,
                    "مجموع المستحقات",
                    money(totalDue),
                    PALE_GOLD,
                    Color.rgb(145, 105, 25)
            );

            y += cardHeight + 13;

            // الصف الثاني
            float secondWidth = (CONTENT_WIDTH - gap) / 2f;

            financialCard(
                    MARGIN,
                    y,
                    secondWidth,
                    cardHeight,
                    "المبالغ المحصلة",
                    money(totalPaid),
                    PALE_GREEN,
                    GREEN
            );

            financialCard(
                    MARGIN + secondWidth + gap,
                    y,
                    secondWidth,
                    cardHeight,
                    "المبلغ المتبقي",
                    money(remaining),
                    PALE_RED,
                    RED
            );

            y += cardHeight + 25;
        }

        // رسم البطاقة المالية
        private void financialCard(
                float left,
                float top,
                float width,
                float height,
                String label,
                String value,
                int background,
                int accent
        ) {

            roundedRect(
                    left,
                    top,
                    left + width,
                    top + height,
                    10,
                    background,
                    accent
            );

            drawText(
                    label,
                    left + width / 2f,
                    top + 28,
                    11,
                    DARK,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    value,
                    left + width / 2f,
                    top + 57,
                    13,
                    accent,
                    Typeface.BOLD,
                    true
            );
        }

        // رسم مستطيل بحواف دائرية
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
            border.setStrokeWidth(1);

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

        // فاصل زخرفي ذهبي
        void decorativeDivider() {

            float center = PAGE_WIDTH / 2f;

            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(GOLD);
            p.setStrokeWidth(1.5f);

            canvas.drawLine(
                    center - 130,
                    y,
                    center - 12,
                    y,
                    p
            );

            canvas.drawLine(
                    center + 12,
                    y,
                    center + 130,
                    y,
                    p
            );

            canvas.drawText(
                    "◆",
                    center - 5,
                    y + 4,
                    p
            );

            y += 25;
        }

        // تنسيق المبالغ
        private String money(double amount) {

            return String.format(
                    Locale.US,
                    "%.2f دج",
                    amount
            );
        }

        // كتابة النص
        private void drawText(
                String value,
                float x,
                float baseline,
                float size,
                int color,
                int style,
                boolean centered
        ) {

            if (value == null) return;

            TextPaint p = new TextPaint(
                    Paint.ANTI_ALIAS_FLAG
            );

            p.setColor(color);
            p.setTextSize(size);

            p.setTypeface(
                    Typeface.create(
                            "sans-serif",
                            style
                    )
            );

            p.setTextAlign(
                    centered
                            ? Paint.Align.CENTER
                            : Paint.Align.RIGHT
            );

            canvas.drawText(
                    value,
                    x,
                    baseline,
                    p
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

        // تذييل الصفحة
        private void drawFooter() {

            drawText(
                    "USTADHPRO",
                    MARGIN + 55,
                    823,
                    11,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    "معاً نحو تعليم أفضل",
                    PAGE_WIDTH / 2f,
                    823,
                    11,
                    WHITE,
                    Typeface.BOLD,
                    true
            );

            drawText(
                    "صفحة " + pageNumber,
                    PAGE_WIDTH - MARGIN - 45,
                    823,
                    10,
                    WHITE,
                    Typeface.NORMAL,
                    true
            );
        }

        // إنهاء وحفظ ملف PDF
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
