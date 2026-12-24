package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.text.TextDirectionHeuristics;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExportHelper {

    // =====================================================
    // المتغيرات الأساسية
    // =====================================================

    private final Context context;
    private final Activity activity;
    private final DatabaseHelper dbHelper;

    // ألوان التقرير
    private static final int NAVY = Color.rgb(16, 27, 53);
    private static final int DEEP_BLUE = Color.rgb(25, 52, 95);
    private static final int ROYAL_BLUE = Color.rgb(50, 108, 229);
    private static final int GOLD = Color.rgb(217, 185, 120);
    private static final int BACKGROUND = Color.rgb(244, 246, 250);
    private static final int WHITE = Color.WHITE;
    private static final int INK = Color.rgb(32, 45, 69);
    private static final int MUTED = Color.rgb(137, 147, 165);
    private static final int BORDER = Color.rgb(226, 231, 240);
    private static final int GREEN = Color.rgb(39, 155, 131);
    private static final int RED = Color.rgb(211, 106, 106);

    // إعدادات PDF
    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;

    private static final float MARGIN = 30f;
    private static final float CONTENT_WIDTH =
            PAGE_WIDTH - (MARGIN * 2);

    private static final float HEADER_HEIGHT = 145f;
    private static final float FOOTER_HEIGHT = 38f;

    // أحجام خطوط الجداول
    private static final float TABLE_HEADER_SIZE = 14f;
    private static final float TABLE_ROW_SIZE = 12f;

    // قالب التقرير
    private Bitmap reportTemplate;

    // مستند PDF والصفحة الحالية
    private PdfDocument pdfDocument;
    private PdfDocument.Page currentPage;
    private Canvas pageCanvas;

    private int pageNumber = 0;
    private float currentY = 0;

    // نوع التصدير
    // 0 = مؤسسة واحدة
    // 1 = جميع المؤسسات في ملف واحد
    private int selectedExportType = 0;

    // الفترة المحددة
    private String startDate;
    private String endDate;

    private final DecimalFormat moneyFormat =
            new DecimalFormat("#,##0.00");

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    // =====================================================
    // المنشئ
    // =====================================================

    public ExportHelper(Context context) {
        this.context = context;
        this.activity = (Activity) context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // =====================================================
    // واجهة خيارات التصدير
    // =====================================================

    public void showPdfExportDialog() {

        String[] options = {
                "تصدير تقرير مؤسسة واحدة",
                "تصدير جميع المؤسسات في ملف PDF واحد"
        };

        new AlertDialog.Builder(context)
                .setTitle("تصدير التقارير")
                .setItems(options, (dialog, which) -> {

                    selectedExportType = which;
                    showDateRangeDialog();

                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =====================================================
    // اختيار الفترة الزمنية
    // =====================================================

    private void showDateRangeDialog() {

        Calendar calendar = Calendar.getInstance();

        String today = dateFormat.format(calendar.getTime());

        startDate = today;
        endDate = today;

        showDateRangeDialogAfterSelection();
    }

    private void showDateRangeDialogAfterSelection() {

        String[] values = {
                "من تاريخ: " + startDate,
                "إلى تاريخ: " + endDate
        };

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة التقرير")
                .setItems(values, (dialog, which) -> {

                    if (which == 0) {
                        showDatePicker(true);
                    } else {
                        showDatePicker(false);
                    }

                })
                .setPositiveButton("متابعة", (dialog, which) -> {

                    if (startDate.compareTo(endDate) > 0) {

                        showMessage(
                                "تاريخ البداية يجب أن يكون قبل تاريخ النهاية"
                        );

                        showDateRangeDialogAfterSelection();
                        return;
                    }

                    continueExport();

                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showDatePicker(boolean isStartDate) {

        Calendar calendar = Calendar.getInstance();

        String currentValue =
                isStartDate ? startDate : endDate;

        try {
            Date parsed = dateFormat.parse(currentValue);

            if (parsed != null) {
                calendar.setTime(parsed);
            }
        } catch (Exception ignored) {
        }

        DatePickerDialog picker = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    Calendar selected = Calendar.getInstance();

                    selected.set(year, month, day);

                    String value =
                            dateFormat.format(selected.getTime());

                    if (isStartDate) {
                        startDate = value;
                    } else {
                        endDate = value;
                    }

                    showDateRangeDialogAfterSelection();

                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    // =====================================================
    // بدء عملية التصدير
    // =====================================================

    private void continueExport() {

        if (selectedExportType == 0) {
            showSchoolPicker();
        } else {
            generateAllSchoolsPdf();
        }
    }

    // =====================================================
    // بيانات المؤسسات
    // =====================================================

    private static class SchoolItem {

        long id;
        String name;

        SchoolItem(long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    private List<SchoolItem> getSchools() {

        List<SchoolItem> schools = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT id, name FROM schools ORDER BY name ASC",
                    null
            );

            while (cursor.moveToNext()) {

                schools.add(
                        new SchoolItem(
                                cursor.getLong(0),
                                cursor.getString(1)
                        )
                );
            }

        } catch (Exception e) {

            showMessage(
                    "تعذر قراءة المؤسسات: " + e.getMessage()
            );

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return schools;
    }

    // =====================================================
    // اختيار المؤسسة
    // =====================================================

    private void showSchoolPicker() {

        List<SchoolItem> schools = getSchools();

        if (schools.isEmpty()) {

            showMessage("لا توجد مؤسسات مسجلة");
            return;
        }

        String[] names = new String[schools.size()];

        for (int i = 0; i < schools.size(); i++) {
            names[i] = schools.get(i).name;
        }

        new AlertDialog.Builder(context)
                .setTitle("اختر المؤسسة")
                .setItems(names, (dialog, which) -> {

                    SchoolItem selected = schools.get(which);

                    generateSingleSchoolPdf(
                            selected.id,
                            selected.name
                    );

                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // =====================================================
    // نماذج بيانات التقرير
    // =====================================================

    private static class SchoolInfo {

        long id;
        String name;
        String address;
        String phone;

        SchoolInfo(
                long id,
                String name,
                String address,
                String phone
        ) {
            this.id = id;
            this.name = name;
            this.address = address;
            this.phone = phone;
        }
    }

    private static class GroupReportRow {

        String level;
        String groupName;

        int sessionCount;
        int presentCount;

        double unitPrice;
        double revenue;

        GroupReportRow(
                String level,
                String groupName,
                int sessionCount,
                int presentCount,
                double unitPrice,
                double revenue
        ) {
            this.level = level;
            this.groupName = groupName;
            this.sessionCount = sessionCount;
            this.presentCount = presentCount;
            this.unitPrice = unitPrice;
            this.revenue = revenue;
        }
    }

    private static class IndividualReportRow {

        String studentName;

        int sessionCount;

        double averagePrice;
        double revenue;

        IndividualReportRow(
                String studentName,
                int sessionCount,
                double averagePrice,
                double revenue
        ) {
            this.studentName = studentName;
            this.sessionCount = sessionCount;
            this.averagePrice = averagePrice;
            this.revenue = revenue;
        }
    }

    private static class FinancialSummary {

        double groupDue;
        double individualDue;

        double groupPaid;
        double individualPaid;

        double totalDue;
        double totalPaid;
        double remaining;
    }

    // =====================================================
    // قراءة معلومات المؤسسة
    // =====================================================

    private SchoolInfo getSchoolInfo(long schoolId) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT id, name, address, phone " +
                    "FROM schools WHERE id = ? LIMIT 1",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {

                return new SchoolInfo(
                        cursor.getLong(0),
                        safeText(cursor.getString(1)),
                        safeText(cursor.getString(2)),
                        safeText(cursor.getString(3))
                );
            }

        } catch (Exception e) {

            showMessage(
                    "خطأ في قراءة معلومات المؤسسة: " + e.getMessage()
            );

        } finally {

            if (cursor != null) cursor.close();
        }

        return null;
    }

    // =====================================================
    // قراءة الأفواج والحصص الجماعية
    // =====================================================

    private List<GroupReportRow> getGroupReportRows(long schoolId) {

        List<GroupReportRow> rows = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        String sql =
                "SELECT " +
                "g.level, " +
                "g.group_name, " +
                "COUNT(gs.id), " +
                "COALESCE(SUM(gs.present_count), 0), " +
                "COALESCE(SUM(gs.present_count * gs.price_per_student), 0), " +
                "CASE WHEN COALESCE(SUM(gs.present_count), 0) > 0 " +
                "THEN COALESCE(SUM(gs.present_count * gs.price_per_student), 0) " +
                "/ SUM(gs.present_count) ELSE 0 END " +
                "FROM groups_table g " +
                "LEFT JOIN group_sessions gs " +
                "ON gs.group_id = g.id " +
                "AND gs.session_date BETWEEN ? AND ? " +
                "WHERE g.school_id = ? " +
                "GROUP BY g.id, g.level, g.group_name " +
                "ORDER BY g.level, g.group_name";

        try {

            cursor = db.rawQuery(
                    sql,
                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            while (cursor.moveToNext()) {

                rows.add(
                        new GroupReportRow(
                                safeText(cursor.getString(0)),
                                safeText(cursor.getString(1)),
                                cursor.getInt(2),
                                cursor.getInt(3),
                                cursor.getDouble(5),
                                cursor.getDouble(4)
                        )
                );
            }

        } catch (Exception e) {

            showMessage(
                    "خطأ في قراءة الأفواج: " + e.getMessage()
            );

        } finally {

            if (cursor != null) cursor.close();
        }

        return rows;
    }

    // =====================================================
    // قراءة التلاميذ والحصص الفردية
    // =====================================================

    private List<IndividualReportRow> getIndividualReportRows(
            long schoolId
    ) {

        List<IndividualReportRow> rows = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = null;

        String sql =
                "SELECT " +
                "s.name, " +
                "COUNT(i.id), " +
                "COALESCE(AVG(i.amount), 0), " +
                "COALESCE(SUM(i.amount), 0) " +
                "FROM students s " +
                "LEFT JOIN individual_sessions i " +
                "ON i.student_id = s.id " +
                "AND i.session_date BETWEEN ? AND ? " +
                "WHERE s.school_id = ? " +
                "GROUP BY s.id, s.name " +
                "ORDER BY s.name";

        try {

            cursor = db.rawQuery(
                    sql,
                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            while (cursor.moveToNext()) {

                rows.add(
                        new IndividualReportRow(
                                safeText(cursor.getString(0)),
                                cursor.getInt(1),
                                cursor.getDouble(2),
                                cursor.getDouble(3)
                        )
                );
            }

        } catch (Exception e) {

            showMessage(
                    "خطأ في قراءة التلاميذ: " + e.getMessage()
            );

        } finally {

            if (cursor != null) cursor.close();
        }

        return rows;
    }
        // =====================================================
    // قراءة الحصيلة المالية
    // =====================================================

    private FinancialSummary getFinancialSummary(long schoolId) {

        FinancialSummary summary = new FinancialSummary();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            // المستحقات الجماعية
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(gs.present_count * gs.price_per_student), 0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g ON g.id = gs.group_id " +
                    "WHERE g.school_id = ? " +
                    "AND gs.session_date BETWEEN ? AND ?",
                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.groupDue = cursor.getDouble(0);
            }

            cursor.close();
            cursor = null;

            // المستحقات الفردية
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(i.amount), 0) " +
                    "FROM individual_sessions i " +
                    "INNER JOIN students s ON s.id = i.student_id " +
                    "WHERE s.school_id = ? " +
                    "AND i.session_date BETWEEN ? AND ?",
                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.individualDue = cursor.getDouble(0);
            }

            cursor.close();
            cursor = null;

            // المبالغ المحصلة جماعياً
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(p.amount), 0) " +
                    "FROM group_payments p " +
                    "INNER JOIN groups_table g ON g.id = p.group_id " +
                    "WHERE g.school_id = ? " +
                    "AND p.payment_date BETWEEN ? AND ?",
                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.groupPaid = cursor.getDouble(0);
            }

            cursor.close();
            cursor = null;

            // المبالغ المحصلة فردياً
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(p.amount), 0) " +
                    "FROM individual_payments p " +
                    "INNER JOIN students s ON s.id = p.student_id " +
                    "WHERE s.school_id = ? " +
                    "AND p.payment_date BETWEEN ? AND ?",
                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.individualPaid = cursor.getDouble(0);
            }

        } catch (Exception e) {

            showMessage(
                    "خطأ في حساب الحصيلة المالية: " + e.getMessage()
            );

        } finally {

            if (cursor != null) cursor.close();
        }

        summary.totalDue =
                summary.groupDue + summary.individualDue;

        summary.totalPaid =
                summary.groupPaid + summary.individualPaid;

        summary.remaining =
                summary.totalDue - summary.totalPaid;

        return summary;
    }

    // =====================================================
    // تنسيق النصوص والأرقام
    // =====================================================

    private String safeText(String value) {

        if (value == null || value.trim().isEmpty()) {
            return "—";
        }

        return value.trim();
    }

    private String formatMoney(double value) {

        return moneyFormat.format(value) + " دج";
    }

    private String getPeriodText() {

        return "من " + startDate + " إلى " + endDate;
    }

    private void showMessage(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    // =====================================================
    // تحميل قالب التقرير
    // =====================================================

    private void loadReportTemplate() {

        try {

            BitmapFactory.Options options =
                    new BitmapFactory.Options();

            options.inScaled = false;

            reportTemplate = BitmapFactory.decodeResource(
                    context.getResources(),
                    R.drawable.ustadhpro_report_template,
                    options
            );

        } catch (Exception e) {

            reportTemplate = null;
        }
    }

    // =====================================================
    // بدء مستند PDF
    // =====================================================

    private void beginPdf() {

        pdfDocument = new PdfDocument();

        pageNumber = 0;

        loadReportTemplate();

        startNewPage();
    }

    // =====================================================
    // إنشاء صفحة جديدة
    // =====================================================

    private void startNewPage() {

        finishCurrentPage();

        pageNumber++;

        PdfDocument.PageInfo pageInfo =
                new PdfDocument.PageInfo.Builder(
                        PAGE_WIDTH,
                        PAGE_HEIGHT,
                        pageNumber
                ).create();

        currentPage = pdfDocument.startPage(pageInfo);

        pageCanvas = currentPage.getCanvas();

        pageCanvas.drawColor(WHITE);

        drawPageHeader();

        drawPageFooter();

        currentY = HEADER_HEIGHT + 24;
    }

    // =====================================================
    // إنهاء الصفحة الحالية
    // =====================================================

    private void finishCurrentPage() {

        if (pdfDocument != null && currentPage != null) {

            pdfDocument.finishPage(currentPage);

            currentPage = null;
            pageCanvas = null;
        }
    }

    // =====================================================
    // رأسية الصفحة
    // =====================================================

    private void drawPageHeader() {

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(NAVY);

        pageCanvas.drawRect(
                0,
                0,
                PAGE_WIDTH,
                HEADER_HEIGHT,
                paint
        );

        if (reportTemplate != null) {

            Paint imagePaint =
                    new Paint(
                            Paint.ANTI_ALIAS_FLAG |
                            Paint.FILTER_BITMAP_FLAG
                    );

            Rect source = new Rect(
                    0,
                    0,
                    reportTemplate.getWidth(),
                    reportTemplate.getHeight()
            );

            RectF destination = new RectF(
                    0,
                    0,
                    PAGE_WIDTH,
                    HEADER_HEIGHT
            );

            pageCanvas.drawBitmap(
                    reportTemplate,
                    source,
                    destination,
                    imagePaint
            );

        } else {

            paint.setColor(GOLD);
            paint.setStrokeWidth(3);

            pageCanvas.drawLine(
                    MARGIN,
                    HEADER_HEIGHT - 4,
                    PAGE_WIDTH - MARGIN,
                    HEADER_HEIGHT - 4,
                    paint
            );
        }
    }

    // =====================================================
    // تذييل الصفحة
    // =====================================================

    private void drawPageFooter() {

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(NAVY);

        pageCanvas.drawRect(
                0,
                PAGE_HEIGHT - FOOTER_HEIGHT,
                PAGE_WIDTH,
                PAGE_HEIGHT,
                paint
        );

        paint.setColor(GOLD);
        paint.setTextSize(9);

        paint.setTypeface(
                Typeface.create("sans-serif", Typeface.BOLD)
        );

        paint.setTextAlign(Paint.Align.CENTER);

        pageCanvas.drawText(
                "USTADHPRO",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 14,
                paint
        );

        paint.setColor(WHITE);
        paint.setTextSize(8);

        pageCanvas.drawText(
                "صفحة " + pageNumber,
                PAGE_WIDTH - MARGIN - 20,
                PAGE_HEIGHT - 14,
                paint
        );
    }

    // =====================================================
    // رسم النص العربي مع دعم الاتجاه من اليمين لليسار
    // =====================================================

    private void drawText(
            String text,
            float x,
            float y,
            float size,
            int color,
            boolean bold,
            Paint.Align align
    ) {

        if (text == null) return;

        TextPaint paint = new TextPaint(
                Paint.ANTI_ALIAS_FLAG
        );

        paint.setColor(color);
        paint.setTextSize(size);
        paint.setTextAlign(align);

        paint.setTypeface(
                Typeface.create(
                        "sans-serif",
                        bold ? Typeface.BOLD : Typeface.NORMAL
                )
        );

        StaticLayout.Builder builder =
                StaticLayout.Builder.obtain(
                        text,
                        0,
                        text.length(),
                        paint,
                        Math.max(1, (int) Math.ceil(paint.measureText(text)) + 4)
                );

        builder.setAlignment(Layout.Alignment.ALIGN_NORMAL);
        builder.setTextDirection(TextDirectionHeuristics.RTL);
        builder.setIncludePad(false);
        builder.setMaxLines(1);

        StaticLayout layout = builder.build();

        float textWidth = layout.getWidth();

        float left;

        if (align == Paint.Align.CENTER) {
            left = x - textWidth / 2f;
        } else if (align == Paint.Align.RIGHT) {
            left = x - textWidth;
        } else {
            left = x;
        }

        pageCanvas.save();

        pageCanvas.translate(
                left,
                y - paint.getFontMetrics().ascent
        );

        layout.draw(pageCanvas);

        pageCanvas.restore();
    }

    // =====================================================
    // رسم صندوق مستدير
    // =====================================================

    private void drawRoundedBox(
            float left,
            float top,
            float right,
            float bottom,
            int color,
            float radius
    ) {

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(color);

        pageCanvas.drawRoundRect(
                new RectF(left, top, right, bottom),
                radius,
                radius,
                paint
        );
    }

    // =====================================================
    // رسم خط
    // =====================================================

    private void drawLine(
            float x1,
            float y1,
            float x2,
            float y2,
            int color,
            float width
    ) {

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(color);
        paint.setStrokeWidth(width);

        pageCanvas.drawLine(
                x1,
                y1,
                x2,
                y2,
                paint
        );
    }
        // =====================================================
    // عنوان القسم
    // =====================================================

    private void drawSectionTitle(String title) {

        ensurePageSpace(42);

        drawRoundedBox(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + 34,
                NAVY,
                9
        );

        drawRoundedBox(
                PAGE_WIDTH - MARGIN - 5,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + 34,
                GOLD,
                4
        );

        drawText(
                title,
                PAGE_WIDTH - MARGIN - 18,
                currentY + 23,
                12,
                WHITE,
                true,
                Paint.Align.RIGHT
        );

        currentY += 44;
    }

    // =====================================================
    // عنوان التقرير
    // =====================================================

    private void drawReportTitle() {

        drawText(
                "التقرير الإداري والمالي",
                PAGE_WIDTH / 2f,
                currentY,
                20,
                NAVY,
                true,
                Paint.Align.CENTER
        );

        currentY += 28;

        drawText(
                getPeriodText(),
                PAGE_WIDTH / 2f,
                currentY,
                10,
                MUTED,
                false,
                Paint.Align.CENTER
        );

        currentY += 25;
    }

    // =====================================================
    // معلومات المؤسسة
    // =====================================================

    private void drawSchoolInformation(SchoolInfo school) {

        drawSectionTitle("معلومات المؤسسة");

        drawRoundedBox(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + 72,
                BACKGROUND,
                10
        );

        drawText(
                "اسم المؤسسة",
                PAGE_WIDTH - MARGIN - 12,
                currentY + 21,
                9,
                MUTED,
                true,
                Paint.Align.RIGHT
        );

        drawText(
                school.name,
                PAGE_WIDTH - MARGIN - 12,
                currentY + 40,
                11,
                INK,
                true,
                Paint.Align.RIGHT
        );

        drawText(
                "العنوان: " + safeText(school.address),
                MARGIN + 12,
                currentY + 25,
                9,
                INK,
                false,
                Paint.Align.LEFT
        );

        drawText(
                "الهاتف: " + safeText(school.phone),
                MARGIN + 12,
                currentY + 49,
                9,
                INK,
                false,
                Paint.Align.LEFT
        );

        currentY += 84;
    }

    // =====================================================
    // رأس الجدول - اتجاه عربي RTL
    // =====================================================

    private void drawTableHeader(
            String[] columns,
            float[] widths
    ) {

        float x = PAGE_WIDTH - MARGIN;

        drawRoundedBox(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + 30,
                DEEP_BLUE,
                5
        );

        for (int i = 0; i < columns.length; i++) {

            float center = x - widths[i] / 2f;

            drawText(
                    columns[i],
                    center,
                    currentY + 20,
                    TABLE_HEADER_SIZE,
                    WHITE,
                    true,
                    Paint.Align.CENTER
            );

            x -= widths[i];
        }

        currentY += 30;
    }

    // =====================================================
    // صفوف الجدول - خط عريض RTL
    // =====================================================

    private void drawTableRow(
            String[] values,
            float[] widths,
            int index
    ) {

        float rowHeight = 30;

        int backgroundColor =
                index % 2 == 0 ? WHITE : BACKGROUND;

        drawRoundedBox(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + rowHeight,
                backgroundColor,
                3
        );

        float x = PAGE_WIDTH - MARGIN;

        for (int i = 0; i < values.length; i++) {

            drawText(
                    values[i],
                    x - widths[i] / 2f,
                    currentY + 20,
                    TABLE_ROW_SIZE,
                    INK,
                    true,
                    Paint.Align.CENTER
            );

            x -= widths[i];
        }

        currentY += rowHeight;

        drawLine(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY,
                BORDER,
                0.5f
        );
    }

    // =====================================================
    // جدول الأفواج الجماعية
    // =====================================================

    private void drawGroupTable(List<GroupReportRow> rows) {

        drawSectionTitle("المستويات والأفواج الجماعية");

        String[] columns = {
                "المستوى",
                "الفوج",
                "الحصص",
                "الحضور",
                "سعر الحصة",
                "المداخيل"
        };

        float[] widths = {
                75, 105, 55, 60, 85, 155
        };

        drawTableHeader(columns, widths);

        if (rows.isEmpty()) {

            drawTableRow(
                    new String[]{
                            "—",
                            "لا توجد أفواج",
                            "0",
                            "0",
                            "0",
                            "0"
                    },
                    widths,
                    0
            );

            currentY += 10;
            return;
        }

        for (int i = 0; i < rows.size(); i++) {

            ensurePageSpace(36);

            if (currentY == HEADER_HEIGHT + 24) {

                drawContinuationTitle(
                        "متابعة الأفواج الجماعية"
                );

                drawTableHeader(columns, widths);
            }

            GroupReportRow row = rows.get(i);

            drawTableRow(
                    new String[]{
                            row.level,
                            row.groupName,
                            String.valueOf(row.sessionCount),
                            String.valueOf(row.presentCount),
                            moneyFormat.format(row.unitPrice),
                            moneyFormat.format(row.revenue)
                    },
                    widths,
                    i
            );
        }

        currentY += 12;
    }

    // =====================================================
    // جدول الحصص الفردية
    // =====================================================

    private void drawIndividualTable(
            List<IndividualReportRow> rows
    ) {

        drawSectionTitle("التلاميذ والحصص الفردية");

        String[] columns = {
                "اسم التلميذ واللقب",
                "عدد الحصص",
                "متوسط سعر الحصة",
                "المداخيل"
        };

        float[] widths = {
                190, 90, 130, 125
        };

        drawTableHeader(columns, widths);

        if (rows.isEmpty()) {

            drawTableRow(
                    new String[]{
                            "لا يوجد تلاميذ",
                            "0",
                            "0",
                            "0"
                    },
                    widths,
                    0
            );

            currentY += 10;
            return;
        }

        for (int i = 0; i < rows.size(); i++) {

            ensurePageSpace(36);

            if (currentY == HEADER_HEIGHT + 24) {

                drawContinuationTitle(
                        "متابعة الحصص الفردية"
                );

                drawTableHeader(columns, widths);
            }

            IndividualReportRow row = rows.get(i);

            drawTableRow(
                    new String[]{
                            row.studentName,
                            String.valueOf(row.sessionCount),
                            moneyFormat.format(row.averagePrice),
                            moneyFormat.format(row.revenue)
                    },
                    widths,
                    i
            );
        }

        currentY += 12;
    }

    // =====================================================
    // بطاقة الحصيلة المالية
    // =====================================================

    private void drawFinancialCard(
            String title,
            double value,
            float left,
            float top,
            float right,
            int color
    ) {

        drawRoundedBox(
                left,
                top,
                right,
                top + 72,
                WHITE,
                9
        );

        Paint borderPaint =
                new Paint(Paint.ANTI_ALIAS_FLAG);

        borderPaint.setColor(BORDER);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(1);

        pageCanvas.drawRoundRect(
                new RectF(left, top, right, top + 72),
                9,
                9,
                borderPaint
        );

        drawRoundedBox(
                right - 5,
                top + 8,
                right - 2,
                top + 64,
                color,
                2
        );

        drawText(
                title,
                (left + right) / 2f,
                top + 25,
                8,
                MUTED,
                true,
                Paint.Align.CENTER
        );

        drawText(
                moneyFormat.format(value) + " دج",
                (left + right) / 2f,
                top + 48,
                10,
                color,
                true,
                Paint.Align.CENTER
        );
    }

    // =====================================================
    // الحصيلة المالية
    // =====================================================

    private void drawFinancialSummary(
            FinancialSummary summary
    ) {

        ensurePageSpace(230);

        drawSectionTitle("الحصيلة المالية");

        float gap = 10;

        float cardWidth =
                (CONTENT_WIDTH - gap) / 2f;

        float left = MARGIN;
        float right = MARGIN + cardWidth;

        drawFinancialCard(
                "المداخيل الجماعية",
                summary.groupDue,
                left,
                currentY,
                right,
                ROYAL_BLUE
        );

        drawFinancialCard(
                "المداخيل الفردية",
                summary.individualDue,
                right + gap,
                currentY,
                PAGE_WIDTH - MARGIN,
                DEEP_BLUE
        );

        currentY += 82;

        drawFinancialCard(
                "إجمالي المستحقات",
                summary.totalDue,
                left,
                currentY,
                right,
                NAVY
        );

        drawFinancialCard(
                "المبالغ المحصلة",
                summary.totalPaid,
                right + gap,
                currentY,
                PAGE_WIDTH - MARGIN,
                GREEN
        );

        currentY += 82;

        drawFinancialCard(
                "المبلغ المتبقي",
                summary.remaining,
                MARGIN + 65,
                currentY,
                PAGE_WIDTH - MARGIN - 65,
                RED
        );

        currentY += 85;
    }

    // =====================================================
    // الانتقال بين الصفحات
    // =====================================================

    private float getContentBottom() {

        return PAGE_HEIGHT - FOOTER_HEIGHT - 15;
    }

    private void ensurePageSpace(float neededHeight) {

        if (currentY + neededHeight > getContentBottom()) {

            startNewPage();
        }
    }

    private void drawContinuationTitle(String title) {

        drawRoundedBox(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + 25,
                BACKGROUND,
                5
        );

        drawText(
                title,
                PAGE_WIDTH / 2f,
                currentY + 17,
                10,
                NAVY,
                true,
                Paint.Align.CENTER
        );

        currentY += 30;
    }
        // =====================================================
    // إنشاء تقرير مؤسسة كاملة
    // =====================================================

    private void drawCompleteSchoolReport(SchoolInfo school) {

        List<GroupReportRow> groups =
                getGroupReportRows(school.id);

        List<IndividualReportRow> individuals =
                getIndividualReportRows(school.id);

        FinancialSummary financial =
                getFinancialSummary(school.id);

        drawReportTitle();

        drawSchoolInformation(school);

        drawGroupTable(groups);

        drawIndividualTable(individuals);

        drawFinancialSummary(financial);
    }

    // =====================================================
    // تصدير مؤسسة واحدة
    // =====================================================

    private void generateSingleSchoolPdf(
            long schoolId,
            String schoolName
    ) {

        try {

            SchoolInfo school = getSchoolInfo(schoolId);

            if (school == null) {

                showMessage("تعذر العثور على المؤسسة");
                return;
            }

            beginPdf();

            drawCompleteSchoolReport(school);

            savePdf(
                    "UstadhPro_" + schoolName + "_" +
                            startDate + "_" + endDate,
                    schoolName
            );

        } catch (Exception e) {

            showMessage(
                    "خطأ في إنشاء التقرير: " + e.getMessage()
            );

        } finally {

            closePdf();
        }
    }

    // =====================================================
    // تصدير جميع المؤسسات في ملف PDF واحد
    // =====================================================

    private void generateAllSchoolsPdf() {

        List<SchoolItem> schools = getSchools();

        if (schools.isEmpty()) {

            showMessage("لا توجد مؤسسات مسجلة");
            return;
        }

        try {

            beginPdf();

            boolean firstSchool = true;

            for (SchoolItem item : schools) {

                SchoolInfo school = getSchoolInfo(item.id);

                if (school == null) continue;

                if (!firstSchool) {
                    startNewPage();
                }

                drawCompleteSchoolReport(school);

                firstSchool = false;
            }

            if (firstSchool) {

                showMessage("تعذر قراءة معلومات المؤسسات");
                return;
            }

            savePdf(
                    "UstadhPro_All_Schools_" +
                            startDate + "_" + endDate,
                    "جميع المؤسسات"
            );

        } catch (Exception e) {

            showMessage(
                    "خطأ في إنشاء التقارير: " + e.getMessage()
            );

        } finally {

            closePdf();
        }
    }

    // =====================================================
    // تنظيف اسم ملف PDF
    // =====================================================

    private String cleanFileName(String name) {

        if (name == null || name.trim().isEmpty()) {
            return "UstadhPro_Report";
        }

        return name.replaceAll("[\\\\/:*?\"<>|]", "_")
                .trim();
    }

    // =====================================================
    // حفظ ملف PDF ومشاركته
    // =====================================================

    private void savePdf(
            String fileName,
            String displayName
    ) {

        if (pdfDocument == null) return;

        OutputStream outputStream = null;

        Uri savedUri = null;

        try {

            finishCurrentPage();

            fileName = cleanFileName(fileName);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                ContentValues values = new ContentValues();

                values.put(
                        MediaStore.Downloads.DISPLAY_NAME,
                        fileName + ".pdf"
                );

                values.put(
                        MediaStore.Downloads.MIME_TYPE,
                        "application/pdf"
                );

                values.put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS
                );

                savedUri = context.getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );

                if (savedUri == null) {
                    throw new Exception("تعذر إنشاء ملف PDF");
                }

                outputStream =
                        context.getContentResolver()
                                .openOutputStream(savedUri);

            } else {

                File directory =
                        Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS
                        );

                if (!directory.exists() && !directory.mkdirs()) {
                    throw new Exception("تعذر إنشاء مجلد التنزيلات");
                }

                File file = new File(
                        directory,
                        fileName + ".pdf"
                );

                outputStream = new FileOutputStream(file);

                savedUri = Uri.fromFile(file);
            }

            if (outputStream == null) {
                throw new Exception("تعذر فتح ملف PDF");
            }

            pdfDocument.writeTo(outputStream);

            outputStream.flush();
            outputStream.close();
            outputStream = null;

            showMessage(
                    "تم حفظ تقرير " + displayName +
                            " في مجلد Downloads"
            );

            Intent shareIntent = new Intent(
                    Intent.ACTION_SEND
            );

            shareIntent.setType("application/pdf");

            shareIntent.putExtra(
                    Intent.EXTRA_STREAM,
                    savedUri
            );

            shareIntent.addFlags(
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            );

            context.startActivity(
                    Intent.createChooser(
                            shareIntent,
                            "مشاركة التقرير"
                    )
            );

        } catch (Exception e) {

            showMessage(
                    "تعذر حفظ التقرير: " + e.getMessage()
            );

        } finally {

            if (outputStream != null) {

                try {
                    outputStream.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    // =====================================================
    // إغلاق مستند PDF وتحرير الذاكرة
    // =====================================================

    private void closePdf() {

        if (pdfDocument != null) {

            try {

                finishCurrentPage();

                pdfDocument.close();

            } catch (Exception ignored) {
            }

            pdfDocument = null;
        }

        currentPage = null;
        pageCanvas = null;

        if (reportTemplate != null) {

            try {
                reportTemplate.recycle();
            } catch (Exception ignored) {
            }

            reportTemplate = null;
        }
    }

    // =====================================================
    // استقبال نتيجة النشاط
    // =====================================================

    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // لا نحتاج إلى نتيجة نشاط في طريقة الحفظ الحالية.
    }

}
