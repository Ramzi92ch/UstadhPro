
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
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExportHelper {

    // =====================================================
    // 01 - الإعدادات الأساسية
    // =====================================================

    private final Context context;
    private final Activity activity;
    private final DatabaseHelper dbHelper;

    // ألوان الهوية البصرية
    private static final int NAVY =
            Color.rgb(16, 27, 53);

    private static final int DEEP_BLUE =
            Color.rgb(25, 52, 95);

    private static final int ROYAL_BLUE =
            Color.rgb(50, 108, 229);

    private static final int GOLD =
            Color.rgb(217, 185, 120);

    private static final int BACKGROUND =
            Color.rgb(244, 246, 250);

    private static final int WHITE =
            Color.WHITE;

    private static final int INK =
            Color.rgb(32, 45, 69);

    private static final int MUTED =
            Color.rgb(137, 147, 165);

    private static final int BORDER =
            Color.rgb(226, 231, 240);

    private static final int GREEN =
            Color.rgb(39, 155, 131);

    private static final int RED =
            Color.rgb(211, 106, 106);

    // أبعاد صفحة A4
    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;

    private static final float MARGIN = 30f;

    private static final float CONTENT_WIDTH =
            PAGE_WIDTH - (MARGIN * 2);

    // المساحة المحجوزة للرأس والتذييل
    private static final float HEADER_HEIGHT = 145f;
    private static final float FOOTER_HEIGHT = 38f;

    private static final float CONTENT_TOP =
            HEADER_HEIGHT + 24f;

    private static final float CONTENT_BOTTOM =
            PAGE_HEIGHT - FOOTER_HEIGHT - 18f;

    // ارتفاعات عناصر التقرير
    private static final float SECTION_HEIGHT = 36f;
    private static final float TABLE_HEADER_HEIGHT = 34f;
    private static final float TABLE_ROW_HEIGHT = 32f;

    // حجم الخطوط
    private static final float TITLE_SIZE = 20f;
    private static final float SECTION_SIZE = 12f;
    private static final float TABLE_HEADER_SIZE = 10f;
    private static final float TABLE_ROW_SIZE = 9.5f;

    // قالب التقرير
    private Bitmap reportTemplate;

    // خطوط التقرير
    private Typeface titleTypeface;
    private Typeface sectionTypeface;
    private Typeface bodyTypeface;
    private Typeface numberTypeface;

    // مستند PDF
    private PdfDocument pdfDocument;
    private PdfDocument.Page currentPage;
    private Canvas pageCanvas;

    private int pageNumber = 0;
    private float currentY = 0f;

    // نوع التصدير
    // 0 = مؤسسة واحدة
    // 1 = جميع المؤسسات
    private int selectedExportType = 0;

    // الفترة المحددة
    private String startDate;
    private String endDate;

    // تنسيق الأرقام
    private final DecimalFormat moneyFormat;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat(
                    "yyyy-MM-dd",
                    Locale.US
            );

    // =====================================================
    // 02 - المنشئ
    // =====================================================

    public ExportHelper(Context context) {

        this.context = context;
        this.activity = (Activity) context;
        this.dbHelper = new DatabaseHelper(context);

        DecimalFormatSymbols symbols =
                new DecimalFormatSymbols(Locale.US);

        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');

        moneyFormat = new DecimalFormat(
                "#,##0.00",
                symbols
        );

        moneyFormat.setGroupingUsed(true);
    }

    // =====================================================
    // 03 - واجهة خيارات التصدير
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
    // 04 - اختيار الفترة الزمنية
    // =====================================================

    private void showDateRangeDialog() {

        Calendar calendar = Calendar.getInstance();

        String today =
                dateFormat.format(calendar.getTime());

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

                    showDatePicker(which == 0);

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

        DatePickerDialog picker =
                new DatePickerDialog(
                        context,
                        (view, year, month, day) -> {

                            Calendar selected =
                                    Calendar.getInstance();

                            selected.set(
                                    year,
                                    month,
                                    day
                            );

                            String value =
                                    dateFormat.format(
                                            selected.getTime()
                                    );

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
    // 05 - بدء التصدير
    // =====================================================

    private void continueExport() {

        if (selectedExportType == 0) {

            showSchoolPicker();

        } else {

            generateAllSchoolsPdf();

        }
    }

    // =====================================================
    // 06 - بيانات المؤسسات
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

        SQLiteDatabase db =
                dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT id, name " +
                    "FROM schools " +
                    "ORDER BY name ASC",
                    null
            );

            while (cursor.moveToNext()) {

                schools.add(
                        new SchoolItem(
                                cursor.getLong(0),
                                safeText(cursor.getString(1))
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
    // 07 - اختيار المؤسسة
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
    // 08 - نماذج بيانات التقرير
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
    // 09 - قراءة معلومات المؤسسة
    // =====================================================

    private SchoolInfo getSchoolInfo(long schoolId) {

        SQLiteDatabase db =
                dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            cursor = db.rawQuery(
                    "SELECT id, name, address, phone " +
                    "FROM schools " +
                    "WHERE id = ? LIMIT 1",
                    new String[]{
                            String.valueOf(schoolId)
                    }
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
                    "خطأ في قراءة معلومات المؤسسة: " +
                    e.getMessage()
            );

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return null;
    }

    // =====================================================
    // 10 - قراءة الأفواج والحصص الجماعية
    // =====================================================

    private List<GroupReportRow> getGroupReportRows(
            long schoolId
    ) {

        List<GroupReportRow> rows = new ArrayList<>();

        SQLiteDatabase db =
                dbHelper.getReadableDatabase();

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
                    "خطأ في قراءة الأفواج: " +
                    e.getMessage()
            );

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return rows;
    }

    // =====================================================
    // 11 - قراءة التلاميذ والحصص الفردية
    // =====================================================

    private List<IndividualReportRow> getIndividualReportRows(
            long schoolId
    ) {

        List<IndividualReportRow> rows =
                new ArrayList<>();

        SQLiteDatabase db =
                dbHelper.getReadableDatabase();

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
                    "خطأ في قراءة التلاميذ: " +
                    e.getMessage()
            );

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return rows;
    }

    // =====================================================
    // 12 - قراءة الحصيلة المالية
    // =====================================================

    private FinancialSummary getFinancialSummary(
            long schoolId
    ) {

        FinancialSummary summary =
                new FinancialSummary();

        SQLiteDatabase db =
                dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            // المستحقات الجماعية
            cursor = db.rawQuery(
                    "SELECT COALESCE(" +
                    "SUM(gs.present_count * gs.price_per_student), 0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g " +
                    "ON g.id = gs.group_id " +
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
                    "INNER JOIN students s " +
                    "ON s.id = i.student_id " +
                    "WHERE s.school_id = ? " +
                    "AND i.session_date BETWEEN ? AND ?",

                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.individualDue =
                        cursor.getDouble(0);
            }

            cursor.close();
            cursor = null;

            // المبالغ المحصلة جماعياً
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(p.amount), 0) " +
                    "FROM group_payments p " +
                    "INNER JOIN groups_table g " +
                    "ON g.id = p.group_id " +
                    "WHERE g.school_id = ? " +
                    "AND p.payment_date BETWEEN ? AND ?",

                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.groupPaid =
                        cursor.getDouble(0);
            }

            cursor.close();
            cursor = null;

            // المبالغ المحصلة فردياً
            cursor = db.rawQuery(
                    "SELECT COALESCE(SUM(p.amount), 0) " +
                    "FROM individual_payments p " +
                    "INNER JOIN students s " +
                    "ON s.id = p.student_id " +
                    "WHERE s.school_id = ? " +
                    "AND p.payment_date BETWEEN ? AND ?",

                    new String[]{
                            String.valueOf(schoolId),
                            startDate,
                            endDate
                    }
            );

            if (cursor.moveToFirst()) {
                summary.individualPaid =
                        cursor.getDouble(0);
            }

        } catch (Exception e) {

            showMessage(
                    "خطأ في حساب الحصيلة المالية: " +
                    e.getMessage()
            );

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        summary.totalDue =
                summary.groupDue +
                summary.individualDue;

        summary.totalPaid =
                summary.groupPaid +
                summary.individualPaid;

        summary.remaining =
                summary.totalDue -
                summary.totalPaid;

        return summary;
    }

    
    // =====================================================
    // 13 - تنسيق النصوص والأرقام
    // =====================================================

    private String safeText(String value) {

        if (value == null || value.trim().isEmpty()) {
            return "—";
        }

        return value.trim();
    }

    private String formatMoney(double value) {

        return moneyFormat.format(value);
    }

    private String formatMoneyWithCurrency(double value) {

        return formatMoney(value) + " دج";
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
    // 14 - إعداد الخطوط
    // =====================================================

    private void initializeFonts() {

        // خطوط احتياطية لضمان عمل التقرير
        // يمكن استبدالها بخطوط Tajawal وCairo
        // وNoto Naskh Arabic عند إضافتها للمشروع.

        titleTypeface = Typeface.create(
                "serif",
                Typeface.BOLD
        );

        sectionTypeface = Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL
        );

        bodyTypeface = Typeface.create(
                "sans-serif",
                Typeface.NORMAL
        );

        numberTypeface = Typeface.create(
                "sans-serif-medium",
                Typeface.NORMAL
        );
    }

    // =====================================================
    // 15 - تحميل قالب التقرير
    // =====================================================

    private void loadReportTemplate() {

        if (reportTemplate != null) {
            reportTemplate.recycle();
            reportTemplate = null;
        }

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
    // 16 - بدء مستند PDF
    // =====================================================

    private void beginPdf() {

        if (pdfDocument != null) {
            closePdf();
        }

        initializeFonts();

        pdfDocument = new PdfDocument();

        pageNumber = 0;

        currentPage = null;
        pageCanvas = null;

        currentY = CONTENT_TOP;

        loadReportTemplate();

        startNewPage();
    }

    // =====================================================
    // 17 - إنشاء صفحة جديدة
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

        currentPage =
                pdfDocument.startPage(pageInfo);

        pageCanvas =
                currentPage.getCanvas();

        pageCanvas.drawColor(WHITE);

        drawPageHeader();

        drawPageFooter();

        currentY = CONTENT_TOP;
    }

    // =====================================================
    // 18 - إنهاء الصفحة الحالية
    // =====================================================

    private void finishCurrentPage() {

        if (pdfDocument != null &&
                currentPage != null) {

            pdfDocument.finishPage(currentPage);

            currentPage = null;
            pageCanvas = null;
        }
    }

    // =====================================================
    // 19 - رسم رأسية الصفحة
    // =====================================================

    private void drawPageHeader() {

        Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        paint.setColor(NAVY);

        pageCanvas.drawRect(
                0,
                0,
                PAGE_WIDTH,
                HEADER_HEIGHT,
                paint
        );

        if (reportTemplate != null &&
                !reportTemplate.isRecycled()) {

            Paint imagePaint = new Paint(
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

            // رأسية بديلة عند غياب صورة القالب

            paint.setColor(DEEP_BLUE);

            pageCanvas.drawRect(
                    0,
                    0,
                    PAGE_WIDTH,
                    HEADER_HEIGHT,
                    paint
            );

            paint.setColor(GOLD);
            paint.setStrokeWidth(3);

            pageCanvas.drawLine(
                    MARGIN,
                    HEADER_HEIGHT - 5,
                    PAGE_WIDTH - MARGIN,
                    HEADER_HEIGHT - 5,
                    paint
            );

            drawText(
                    "USTADHPRO",
                    PAGE_WIDTH / 2f,
                    66,
                    30,
                    GOLD,
                    true,
                    Paint.Align.CENTER
            );

            drawText(
                    "إدارة ذكية • تنظيم أفضل • نجاح مستمر",
                    PAGE_WIDTH / 2f,
                    94,
                    11,
                    WHITE,
                    false,
                    Paint.Align.CENTER
            );
        }
    }

    // =====================================================
    // 20 - تذييل الصفحة
    // =====================================================

    private void drawPageFooter() {

        Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        paint.setColor(NAVY);

        pageCanvas.drawRect(
                0,
                PAGE_HEIGHT - FOOTER_HEIGHT,
                PAGE_WIDTH,
                PAGE_HEIGHT,
                paint
        );

        drawText(
                "USTADHPRO",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 14,
                9,
                GOLD,
                true,
                Paint.Align.CENTER
        );

        drawText(
                "صفحة " + pageNumber,
                PAGE_WIDTH - MARGIN - 5,
                PAGE_HEIGHT - 14,
                8,
                WHITE,
                false,
                Paint.Align.RIGHT
        );
    }

    // =====================================================
    // 21 - إنشاء TextPaint
    // =====================================================

    private TextPaint createTextPaint(
            float size,
            int color,
            boolean bold,
            Typeface customTypeface
    ) {

        TextPaint paint = new TextPaint(
                Paint.ANTI_ALIAS_FLAG |
                Paint.SUBPIXEL_TEXT_FLAG
        );

        paint.setColor(color);
        paint.setTextSize(size);

        paint.setTypeface(
                customTypeface != null
                        ? customTypeface
                        : bodyTypeface
        );

        paint.setFakeBoldText(bold);

        paint.setTextAlign(Paint.Align.LEFT);

        return paint;
    }

    // =====================================================
    // 22 - رسم النص العربي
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

        if (text == null ||
                text.isEmpty() ||
                pageCanvas == null) {
            return;
        }

        Typeface typeface = bodyTypeface;

        if (size >= 18) {
            typeface = titleTypeface;
        } else if (size >= 11 && bold) {
            typeface = sectionTypeface;
        }

        TextPaint paint = createTextPaint(
                size,
                color,
                bold,
                typeface
        );

        float measuredWidth =
                paint.measureText(text);

        int layoutWidth = Math.max(
                20,
                (int) Math.ceil(measuredWidth + 16)
        );

        StaticLayout.Builder builder =
                StaticLayout.Builder.obtain(
                        text,
                        0,
                        text.length(),
                        paint,
                        layoutWidth
                );

        builder.setAlignment(
                Layout.Alignment.ALIGN_NORMAL
        );

        builder.setTextDirection(
                TextDirectionHeuristics.RTL
        );

        builder.setIncludePad(false);

        builder.setMaxLines(1);

        StaticLayout layout = builder.build();

        float left;

        if (align == Paint.Align.CENTER) {

            left = x - layoutWidth / 2f;

        } else if (align == Paint.Align.RIGHT) {

            left = x - layoutWidth;

        } else {

            left = x;
        }

        Paint.FontMetrics metrics =
                paint.getFontMetrics();

        float textTop =
                y - metrics.ascent;

        pageCanvas.save();

        pageCanvas.translate(
                left,
                textTop
        );

        layout.draw(pageCanvas);

        pageCanvas.restore();
    }

    // =====================================================
    // 23 - رسم النص داخل مساحة محددة
    // =====================================================

    private void drawTextInBox(
            String text,
            float left,
            float top,
            float width,
            float height,
            float size,
            int color,
            boolean bold,
            Layout.Alignment alignment
    ) {

        if (text == null || pageCanvas == null) {
            return;
        }

        TextPaint paint = createTextPaint(
                size,
                color,
                bold,
                bodyTypeface
        );

        StaticLayout.Builder builder =
                StaticLayout.Builder.obtain(
                        text,
                        0,
                        text.length(),
                        paint,
                        Math.max(1, (int) width)
                );

        builder.setAlignment(alignment);

        builder.setTextDirection(
                TextDirectionHeuristics.RTL
        );

        builder.setIncludePad(false);

        builder.setMaxLines(2);

        StaticLayout layout = builder.build();

        pageCanvas.save();

        pageCanvas.clipRect(
                left,
                top,
                left + width,
                top + height
        );

        float verticalOffset =
                Math.max(
                        0,
                        (height - layout.getHeight()) / 2f
                );

        pageCanvas.translate(
                left,
                top + verticalOffset
        );

        layout.draw(pageCanvas);

        pageCanvas.restore();
    }

    // =====================================================
    // 24 - رسم صندوق مستدير
    // =====================================================

    private void drawRoundedBox(
            float left,
            float top,
            float right,
            float bottom,
            int color,
            float radius
    ) {

        Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        paint.setColor(color);

        pageCanvas.drawRoundRect(
                new RectF(
                        left,
                        top,
                        right,
                        bottom
                ),
                radius,
                radius,
                paint
        );
    }

    // =====================================================
    // 25 - رسم صندوق بحدود
    // =====================================================

    private void drawOutlinedBox(
            float left,
            float top,
            float right,
            float bottom,
            int fillColor,
            int borderColor,
            float radius
    ) {

        drawRoundedBox(
                left,
                top,
                right,
                bottom,
                fillColor,
                radius
        );

        Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        paint.setColor(borderColor);

        paint.setStyle(Paint.Style.STROKE);

        paint.setStrokeWidth(0.8f);

        pageCanvas.drawRoundRect(
                new RectF(
                        left,
                        top,
                        right,
                        bottom
                ),
                radius,
                radius,
                paint
        );
    }

    // =====================================================
    // 26 - رسم خط
    // =====================================================

    private void drawLine(
            float x1,
            float y1,
            float x2,
            float y2,
            int color,
            float width
    ) {

        Paint paint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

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
    // 27 - حساب المساحة المتبقية
    // =====================================================

    private float getRemainingSpace() {

        return CONTENT_BOTTOM - currentY;
    }

    private boolean hasEnoughSpace(float height) {

        return currentY + height <= CONTENT_BOTTOM;
    }

    private void ensurePageSpace(float neededHeight) {

        if (!hasEnoughSpace(neededHeight)) {

            startNewPage();
        }
    }

    // =====================================================
    // 28 - عنوان القسم
    // =====================================================

    private void drawSectionTitle(String title) {

        ensurePageSpace(SECTION_HEIGHT + 12);

        float top = currentY;

        drawRoundedBox(
                MARGIN,
                top,
                PAGE_WIDTH - MARGIN,
                top + SECTION_HEIGHT,
                NAVY,
                8
        );

        drawRoundedBox(
                PAGE_WIDTH - MARGIN - 5,
                top + 3,
                PAGE_WIDTH - MARGIN,
                top + SECTION_HEIGHT - 3,
                GOLD,
                3
        );

        drawText(
                title,
                PAGE_WIDTH - MARGIN - 17,
                top + 24,
                SECTION_SIZE,
                WHITE,
                true,
                Paint.Align.RIGHT
        );

        currentY += SECTION_HEIGHT + 10;
    }

    // =====================================================
    // 29 - عنوان التقرير
    // =====================================================

    private void drawReportTitle() {

        ensurePageSpace(75);

        drawText(
                "التقرير الإداري والمالي",
                PAGE_WIDTH / 2f,
                currentY + 20,
                TITLE_SIZE,
                NAVY,
                true,
                Paint.Align.CENTER
        );

        drawText(
                getPeriodText(),
                PAGE_WIDTH / 2f,
                currentY + 43,
                9,
                MUTED,
                false,
                Paint.Align.CENTER
        );

        drawLine(
                PAGE_WIDTH / 2f - 45,
                currentY + 53,
                PAGE_WIDTH / 2f + 45,
                currentY + 53,
                GOLD,
                2
        );

        currentY += 70;
    }

    // =====================================================
    // 30 - معلومات المؤسسة
    // =====================================================

    private void drawSchoolInformation(
            SchoolInfo school
    ) {

        drawSectionTitle("معلومات المؤسسة");

        ensurePageSpace(82);

        float top = currentY;

        drawRoundedBox(
                MARGIN,
                top,
                PAGE_WIDTH - MARGIN,
                top + 72,
                BACKGROUND,
                10
        );

        // اسم المؤسسة
        drawText(
                "اسم المؤسسة",
                PAGE_WIDTH - MARGIN - 14,
                top + 21,
                8,
                MUTED,
                true,
                Paint.Align.RIGHT
        );

        drawText(
                school.name,
                PAGE_WIDTH - MARGIN - 14,
                top + 43,
                11,
                INK,
                true,
                Paint.Align.RIGHT
        );

        // العنوان والهاتف
        drawText(
                "العنوان: " + safeText(school.address),
                MARGIN + 12,
                top + 29,
                8,
                INK,
                false,
                Paint.Align.LEFT
        );

        drawText(
                "الهاتف: " + safeText(school.phone),
                MARGIN + 12,
                top + 52,
                8,
                INK,
                false,
                Paint.Align.LEFT
        );

        currentY += 84;
    }

    // =====================================================
    // 31 - رأس الجدول
    // =====================================================

    private void drawTableHeader(
            String[] columns,
            float[] widths
    ) {

        float totalWidth = 0;

        for (float width : widths) {
            totalWidth += width;
        }

        if (Math.abs(totalWidth - CONTENT_WIDTH) > 1) {

            throw new IllegalArgumentException(
                    "مجموع أعمدة الجدول لا يساوي عرض الصفحة"
            );
        }

        ensurePageSpace(TABLE_HEADER_HEIGHT + 4);

        float top = currentY;

        drawRoundedBox(
                MARGIN,
                top,
                PAGE_WIDTH - MARGIN,
                top + TABLE_HEADER_HEIGHT,
                DEEP_BLUE,
                6
        );

        float x = PAGE_WIDTH - MARGIN;

        for (int i = 0; i < columns.length; i++) {

            float center =
                    x - widths[i] / 2f;

            drawTextInBox(
                    columns[i],
                    center - widths[i] / 2f,
                    top + 2,
                    widths[i],
                    TABLE_HEADER_HEIGHT - 4,
                    TABLE_HEADER_SIZE,
                    WHITE,
                    true,
                    Layout.Alignment.ALIGN_CENTER
            );

            x -= widths[i];
        }

        currentY += TABLE_HEADER_HEIGHT;
    }

    // =====================================================
    // 32 - صف الجدول
    // =====================================================

    private void drawTableRow(
            String[] values,
            float[] widths,
            int index
    ) {

        if (values.length != widths.length) {

            throw new IllegalArgumentException(
                    "عدد قيم الصف لا يطابق عدد الأعمدة"
            );
        }

        ensurePageSpace(TABLE_ROW_HEIGHT + 2);

        float top = currentY;

        int backgroundColor =
                index % 2 == 0
                        ? WHITE
                        : BACKGROUND;

        drawRoundedBox(
                MARGIN,
                top,
                PAGE_WIDTH - MARGIN,
                top + TABLE_ROW_HEIGHT,
                backgroundColor,
                3
        );

        float x = PAGE_WIDTH - MARGIN;

        for (int i = 0; i < values.length; i++) {

            drawTextInBox(
                    safeText(values[i]),
                    x - widths[i],
                    top + 2,
                    widths[i],
                    TABLE_ROW_HEIGHT - 4,
                    TABLE_ROW_SIZE,
                    INK,
                    false,
                    Layout.Alignment.ALIGN_CENTER
            );

            x -= widths[i];
        }

        currentY += TABLE_ROW_HEIGHT;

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
    // 33 - عنوان متابعة الجدول
    // =====================================================

    private void drawContinuationTitle(String title) {

        ensurePageSpace(36);

        drawRoundedBox(
                MARGIN,
                currentY,
                PAGE_WIDTH - MARGIN,
                currentY + 27,
                BACKGROUND,
                5
        );

        drawText(
                title,
                PAGE_WIDTH / 2f,
                currentY + 18,
                9,
                NAVY,
                true,
                Paint.Align.CENTER
        );

        currentY += 32;
    }

    // =====================================================
    // 34 - إعداد جدول الأفواج الجماعية
    // =====================================================

    private String[] getGroupColumns() {

        return new String[]{
                "المستوى",
                "الفوج",
                "الحصص",
                "الحضور",
                "سعر الحصة",
                "المداخيل"
        };
    }

    private float[] getGroupColumnWidths() {

        return new float[]{
                75,
                105,
                55,
                60,
                85,
                155
        };
    }

    // =====================================================
    // 35 - رسم جدول الأفواج الجماعية
    // =====================================================

    private void drawGroupTable(
            List<GroupReportRow> rows
    ) {

        drawSectionTitle(
                "المستويات والأفواج الجماعية"
        );

        String[] columns = getGroupColumns();

        float[] widths = getGroupColumnWidths();

        drawTableHeader(columns, widths);

        if (rows.isEmpty()) {

            drawTableRow(
                    new String[]{
                            "—",
                            "لا توجد أفواج",
                            "0",
                            "0",
                            "0.00",
                            "0.00"
                    },
                    widths,
                    0
            );

            currentY += 12;

            return;
        }

        for (int i = 0; i < rows.size(); i++) {

            if (!hasEnoughSpace(TABLE_ROW_HEIGHT + 3)) {

                startNewPage();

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
                            formatMoney(row.unitPrice),
                            formatMoney(row.revenue)
                    },
                    widths,
                    i
            );
        }

        currentY += 12;
    }

    // =====================================================
    // 36 - إعداد جدول الحصص الفردية
    // =====================================================

    private String[] getIndividualColumns() {

        return new String[]{
                "اسم التلميذ واللقب",
                "عدد الحصص",
                "متوسط سعر الحصة",
                "المداخيل"
        };
    }

    private float[] getIndividualColumnWidths() {

        return new float[]{
                190,
                90,
                130,
                125
        };
    }

    // =====================================================
    // 37 - رسم جدول الحصص الفردية
    // =====================================================

    private void drawIndividualTable(
            List<IndividualReportRow> rows
    ) {

        drawSectionTitle(
                "التلاميذ والحصص الفردية"
        );

        String[] columns = getIndividualColumns();

        float[] widths =
                getIndividualColumnWidths();

        drawTableHeader(columns, widths);

        if (rows.isEmpty()) {

            drawTableRow(
                    new String[]{
                            "لا يوجد تلاميذ",
                            "0",
                            "0.00",
                            "0.00"
                    },
                    widths,
                    0
            );

            currentY += 12;

            return;
        }

        for (int i = 0; i < rows.size(); i++) {

            if (!hasEnoughSpace(TABLE_ROW_HEIGHT + 3)) {

                startNewPage();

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
                            formatMoney(row.averagePrice),
                            formatMoney(row.revenue)
                    },
                    widths,
                    i
            );
        }

        currentY += 12;
    }

    
    // =====================================================
    // 38 - بطاقة مالية احترافية
    // =====================================================

    private void drawFinancialCard(
            String title,
            double value,
            float left,
            float top,
            float right,
            int accentColor
    ) {

        float height = 76f;

        drawOutlinedBox(
                left,
                top,
                right,
                top + height,
                WHITE,
                BORDER,
                9
        );

        // شريط جانبي ذهبي أو ملون
        drawRoundedBox(
                right - 5,
                top + 9,
                right - 2,
                top + height - 9,
                accentColor,
                2
        );

        // عنوان البطاقة
        drawTextInBox(
                title,
                left + 7,
                top + 9,
                right - left - 20,
                23,
                8.5f,
                MUTED,
                true,
                Layout.Alignment.ALIGN_CENTER
        );

        // المبلغ
        drawTextInBox(
                formatMoneyWithCurrency(value),
                left + 5,
                top + 34,
                right - left - 17,
                30,
                10.5f,
                accentColor,
                true,
                Layout.Alignment.ALIGN_CENTER
        );
    }

    // =====================================================
    // 39 - بطاقة مالية كبيرة
    // =====================================================

    private void drawMainFinancialCard(
            String title,
            double value,
            float top
    ) {

        float left = MARGIN + 65;
        float right = PAGE_WIDTH - MARGIN - 65;
        float height = 84f;

        drawRoundedBox(
                left,
                top,
                right,
                top + height,
                NAVY,
                10
        );

        drawRoundedBox(
                right - 5,
                top + 10,
                right - 2,
                top + height - 10,
                GOLD,
                2
        );

        drawTextInBox(
                title,
                left + 10,
                top + 10,
                right - left - 25,
                25,
                10,
                GOLD,
                true,
                Layout.Alignment.ALIGN_CENTER
        );

        drawTextInBox(
                formatMoneyWithCurrency(value),
                left + 10,
                top + 40,
                right - left - 25,
                30,
                13,
                WHITE,
                true,
                Layout.Alignment.ALIGN_CENTER
        );
    }

    // =====================================================
    // 40 - رسم الحصيلة المالية
    // =====================================================

    private void drawFinancialSummary(
            FinancialSummary summary
    ) {

        float requiredHeight = 370f;

        ensurePageSpace(requiredHeight);

        drawSectionTitle("الحصيلة المالية");

        float gap = 10f;

        float cardWidth =
                (CONTENT_WIDTH - gap) / 2f;

        float left = MARGIN;
        float right = MARGIN + cardWidth;

        // الصف الأول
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

        currentY += 88;

        // الصف الثاني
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

        currentY += 94;

        // المبلغ المتبقي
        drawMainFinancialCard(
                "المبلغ المتبقي",
                summary.remaining,
                currentY
        );

        currentY += 100;
    }

    // =====================================================
    // 41 - معالجة الانتقال بين الصفحات
    // =====================================================

    private void moveToNewContentPage(
            String continuationTitle
    ) {

        startNewPage();

        if (continuationTitle != null &&
                !continuationTitle.trim().isEmpty()) {

            drawContinuationTitle(
                    continuationTitle
            );
        }
    }

    // =====================================================
    // 42 - التأكد من وجود صفحة صالحة
    // =====================================================

    private boolean isPdfReady() {

        return pdfDocument != null &&
                currentPage != null &&
                pageCanvas != null;
    }

    // =====================================================
    // 43 - رسم التقرير الكامل للمؤسسة
    // =====================================================

    private void drawCompleteSchoolReport(
            SchoolInfo school
    ) {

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
    // 44 - تصدير مؤسسة واحدة
    // =====================================================

    private void generateSingleSchoolPdf(
            long schoolId,
            String schoolName
    ) {

        try {

            SchoolInfo school =
                    getSchoolInfo(schoolId);

            if (school == null) {

                showMessage(
                        "تعذر العثور على المؤسسة"
                );

                return;
            }

            beginPdf();

            drawCompleteSchoolReport(school);

            savePdf(
                    "UstadhPro_" +
                    schoolName + "_" +
                    startDate + "_" +
                    endDate,
                    schoolName
            );

        } catch (Exception e) {

            showMessage(
                    "خطأ في إنشاء التقرير: " +
                    e.getMessage()
            );

        } finally {

            closePdf();
        }
    }

    // =====================================================
    // 45 - تصدير جميع المؤسسات
    // =====================================================

    private void generateAllSchoolsPdf() {

        List<SchoolItem> schools =
                getSchools();

        if (schools.isEmpty()) {

            showMessage(
                    "لا توجد مؤسسات مسجلة"
            );

            return;
        }

        boolean firstSchool = true;

        try {

            beginPdf();

            for (SchoolItem item : schools) {

                SchoolInfo school =
                        getSchoolInfo(item.id);

                if (school == null) {
                    continue;
                }

                if (!firstSchool) {

                    startNewPage();
                }

                drawCompleteSchoolReport(school);

                firstSchool = false;
            }

            if (firstSchool) {

                showMessage(
                        "تعذر قراءة معلومات المؤسسات"
                );

                return;
            }

            savePdf(
                    "UstadhPro_All_Schools_" +
                    startDate + "_" + endDate,
                    "جميع المؤسسات"
            );

        } catch (Exception e) {

            showMessage(
                    "خطأ في إنشاء التقارير: " +
                    e.getMessage()
            );

        } finally {

            closePdf();
        }
    }

    // =====================================================
    // 46 - تنظيف اسم ملف PDF
    // =====================================================

    private String cleanFileName(String name) {

        if (name == null ||
                name.trim().isEmpty()) {

            return "UstadhPro_Report";
        }

        return name.replaceAll(
                "[\\\\/:*?\"<>|]",
                "_"
        ).trim();
    }

    // =====================================================
    // 47 - حفظ PDF
    // =====================================================

    private void savePdf(
            String fileName,
            String displayName
    ) {

        if (pdfDocument == null) {

            showMessage(
                    "لا يوجد تقرير جاهز للحفظ"
            );

            return;
        }

        OutputStream outputStream = null;

        Uri savedUri = null;

        try {

            finishCurrentPage();

            fileName = cleanFileName(fileName);

            if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.Q) {

                ContentValues values =
                        new ContentValues();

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

                values.put(
                        MediaStore.Downloads.IS_PENDING,
                        1
                );

                savedUri =
                        context.getContentResolver().insert(
                                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                                values
                        );

                if (savedUri == null) {

                    throw new Exception(
                            "تعذر إنشاء ملف PDF"
                    );
                }

                outputStream =
                        context.getContentResolver()
                                .openOutputStream(savedUri);

            } else {

                File directory =
                        Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_DOWNLOADS
                        );

                if (!directory.exists() &&
                        !directory.mkdirs()) {

                    throw new Exception(
                            "تعذر إنشاء مجلد التنزيلات"
                    );
                }

                File file = new File(
                        directory,
                        fileName + ".pdf"
                );

                outputStream =
                        new FileOutputStream(file);

                savedUri = Uri.fromFile(file);
            }

            if (outputStream == null) {

                throw new Exception(
                        "تعذر فتح ملف PDF"
                );
            }

            pdfDocument.writeTo(outputStream);

            outputStream.flush();

            outputStream.close();

            outputStream = null;

            // إتمام نشر الملف في Android 10 فما فوق
            if (Build.VERSION.SDK_INT >=
                    Build.VERSION_CODES.Q) {

                ContentValues completed =
                        new ContentValues();

                completed.put(
                        MediaStore.Downloads.IS_PENDING,
                        0
                );

                context.getContentResolver().update(
                        savedUri,
                        completed,
                        null,
                        null
                );
            }

            showMessage(
                    "تم حفظ تقرير " +
                    displayName +
                    " في مجلد Downloads"
            );

            // مشاركة التقرير
            Intent shareIntent =
                    new Intent(Intent.ACTION_SEND);

            shareIntent.setType(
                    "application/pdf"
            );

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
                    "تعذر حفظ التقرير: " +
                    e.getMessage()
            );

            if (savedUri != null &&
                    Build.VERSION.SDK_INT >=
                            Build.VERSION_CODES.Q) {

                try {

                    context.getContentResolver().delete(
                            savedUri,
                            null,
                            null
                    );

                } catch (Exception ignored) {
                }
            }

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
    // 48 - إغلاق مستند PDF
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

        currentY = 0;

        if (reportTemplate != null) {

            try {

                if (!reportTemplate.isRecycled()) {
                    reportTemplate.recycle();
                }

            } catch (Exception ignored) {
            }

            reportTemplate = null;
        }
    }

    // =====================================================
    // 49 - استقبال نتيجة النشاط
    // =====================================================

    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        // لا نحتاج إلى نتيجة نشاط
        // في طريقة الحفظ الحالية.
    }

}

   
