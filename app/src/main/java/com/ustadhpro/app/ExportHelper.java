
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
import android.graphics.Path;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.Gravity;
import android.widget.Toast;

import java.io.File;
import java.io.OutputStream;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExportHelper {

    private final Context context;
    private final Activity activity;
    private final DatabaseHelper dbHelper;

    private static final int CREATE_PDF_REQUEST = 701;

    private static final int NAVY =
            Color.rgb(10, 30, 70);

    private static final int DEEP_BLUE =
            Color.rgb(15, 48, 105);

    private static final int GOLD =
            Color.rgb(225, 170, 35);

    private static final int WHITE =
            Color.WHITE;

    private static final int DARK_TEXT =
            Color.rgb(25, 42, 75);

    private static final int LIGHT_BLUE =
            Color.rgb(235, 243, 255);

    private static final int GRAY =
            Color.rgb(110, 120, 140);

    private Bitmap reportTemplate;

    private int selectedExportType = 0;

    private String startDate = "";
    private String endDate = "";

    private final DecimalFormat moneyFormat =
            new DecimalFormat("#,##0.00");

    public ExportHelper(Context context) {
        this.context = context;
        this.activity = (Activity) context;
        this.dbHelper = new DatabaseHelper(context);
    }

    // نافذة خيارات تصدير التقارير
    public void showPdfExportDialog() {

        String[] options = {
                "تقرير مؤسسة واحدة",
                "كل مؤسسة في ملف PDF مستقل",
                "جميع المؤسسات في ملف PDF واحد"
        };

        new AlertDialog.Builder(context)
                .setTitle("تصدير التقرير الإداري والمالي")
                .setItems(options, (dialog, which) -> {

                    selectedExportType = which;

                    showDateRangeDialog();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    
    // اختيار الفترة الزمنية للتقرير
    private void showDateRangeDialog() {

        Calendar calendar = Calendar.getInstance();

        Calendar firstDay = (Calendar) calendar.clone();
        firstDay.set(Calendar.DAY_OF_MONTH, 1);

        startDate = formatDate(firstDay);
        endDate = formatDate(calendar);

        final String[] choices = {
                "تحديد تاريخ البداية",
                "تحديد تاريخ النهاية"
        };

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة التقرير")
                .setItems(choices, (dialog, which) -> {

                    if (which == 0) {
                        showDatePicker(true);
                    } else {
                        showDatePicker(false);
                    }
                })
                .setPositiveButton("متابعة", (dialog, which) -> {

                    if (startDate.compareTo(endDate) > 0) {
                        Toast.makeText(
                                context,
                                "تاريخ البداية يجب أن يسبق تاريخ النهاية",
                                Toast.LENGTH_LONG
                        ).show();
                        return;
                    }

                    continueExport();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // نافذة اختيار التاريخ
    private void showDatePicker(boolean isStartDate) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, day);

                    if (isStartDate) {
                        startDate = formatDate(selected);
                    } else {
                        endDate = formatDate(selected);
                    }

                    showDateRangeDialogAfterSelection();
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    private void showDateRangeDialogAfterSelection() {

        new AlertDialog.Builder(context)
                .setTitle("فترة التقرير")
                .setMessage(
                        "من: " + startDate +
                        "\nإلى: " + endDate
                )
                .setPositiveButton("تغيير البداية",
                        (d, w) -> showDatePicker(true))
                .setNeutralButton("تغيير النهاية",
                        (d, w) -> showDatePicker(false))
                .setNegativeButton("متابعة",
                        (d, w) -> continueExport())
                .show();
    }

    // تحويل التاريخ إلى الصيغة المعتمدة في قاعدة البيانات
    private String formatDate(Calendar calendar) {

        return String.format(
                Locale.US,
                "%04d-%02d-%02d",
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1,
                calendar.get(Calendar.DAY_OF_MONTH)
        );
    }

    // الانتقال إلى اختيار المؤسسة أو تصدير الجميع
    private void continueExport() {

        if (startDate.compareTo(endDate) > 0) {
            Toast.makeText(
                    context,
                    "فترة التاريخ غير صحيحة",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (selectedExportType == 0) {
            showSchoolPicker();
        } else if (selectedExportType == 1) {
            generateAllSchoolsPdf(true);
        } else {
            generateAllSchoolsPdf(false);
        }
    }

    // بيانات المؤسسة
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

    // قراءة المؤسسات من قاعدة البيانات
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

                schools.add(new SchoolItem(
                        cursor.getLong(0),
                        cursor.getString(1)
                ));
            }

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return schools;
    }

    // اختيار المؤسسة المراد تصدير تقريرها
    private void showSchoolPicker() {

        List<SchoolItem> schools = getSchools();

        if (schools.isEmpty()) {

            Toast.makeText(
                    context,
                    "لا توجد مؤسسات مسجلة",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String[] names = new String[schools.size()];

        for (int i = 0; i < schools.size(); i++) {
            names[i] = schools.get(i).name;
        }

        new AlertDialog.Builder(context)
                .setTitle("اختر المؤسسة")
                .setItems(names, (dialog, which) -> {

                    SchoolItem school = schools.get(which);

                    generateSingleSchoolPdf(
                            school.id,
                            school.name
                    );
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    
    // معلومات المؤسسة
    private static class SchoolInfo {
        long id;
        String name;
        String address;
        String phone;
    }

    // بيانات الفوج الجماعي
    private static class GroupReportRow {
        String level;
        String groupName;
        int sessionCount;
        int presentCount;
        double sessionPrice;
        double revenue;
    }

    // بيانات الحصص الفردية
    private static class IndividualReportRow {
        String studentName;
        int sessionCount;
        double averagePrice;
        double revenue;
    }

    // الحصيلة المالية
    private static class FinancialSummary {
        double groupDue;
        double individualDue;
        double groupPaid;
        double individualPaid;

        double getTotalDue() {
            return groupDue + individualDue;
        }

        double getTotalPaid() {
            return groupPaid + individualPaid;
        }

        double getRemaining() {
            return getTotalDue() - getTotalPaid();
        }

        double getTotalRevenue() {
            return groupDue + individualDue;
        }
    }

    // قراءة معلومات المؤسسة
    private SchoolInfo getSchoolInfo(long schoolId) {

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {
            cursor = db.rawQuery(
                    "SELECT id, name, address, phone " +
                    "FROM schools WHERE id = ?",
                    new String[]{String.valueOf(schoolId)}
            );

            if (cursor.moveToFirst()) {

                SchoolInfo info = new SchoolInfo();

                info.id = cursor.getLong(0);
                info.name = cursor.getString(1);
                info.address = cursor.getString(2);
                info.phone = cursor.getString(3);

                return info;
            }

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return null;
    }

    // قراءة جميع الأفواج الجماعية حتى التي ليس لها حصص
    private List<GroupReportRow> getGroupReportRows(long schoolId) {

        List<GroupReportRow> rows = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            String sql =
                    "SELECT " +
                    "g.level, " +
                    "g.group_name, " +
                    "COUNT(gs.id), " +
                    "COALESCE(SUM(gs.present_count), 0), " +
                    "COALESCE(SUM(gs.present_count * gs.price_per_student), 0), " +
                    "CASE " +
                    "WHEN COALESCE(SUM(gs.present_count), 0) > 0 " +
                    "THEN SUM(gs.present_count * gs.price_per_student) " +
                    "/ SUM(gs.present_count) " +
                    "ELSE 0 END " +
                    "FROM groups_table g " +
                    "LEFT JOIN group_sessions gs " +
                    "ON gs.group_id = g.id " +
                    "AND gs.session_date BETWEEN ? AND ? " +
                    "WHERE g.school_id = ? " +
                    "GROUP BY g.id, g.level, g.group_name " +
                    "ORDER BY g.level, g.group_name";

            cursor = db.rawQuery(
                    sql,
                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            while (cursor.moveToNext()) {

                GroupReportRow row = new GroupReportRow();

                row.level = cursor.getString(0);
                row.groupName = cursor.getString(1);
                row.sessionCount = cursor.getInt(2);
                row.presentCount = cursor.getInt(3);
                row.revenue = cursor.getDouble(4);
                row.sessionPrice = cursor.getDouble(5);

                rows.add(row);
            }

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return rows;
    }

    // قراءة جميع التلاميذ والحصص الفردية
    private List<IndividualReportRow> getIndividualReportRows(
            long schoolId) {

        List<IndividualReportRow> rows = new ArrayList<>();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            String sql =
                    "SELECT " +
                    "st.name, " +
                    "COUNT(ins.id), " +
                    "COALESCE(AVG(ins.amount), 0), " +
                    "COALESCE(SUM(ins.amount), 0) " +
                    "FROM students st " +
                    "LEFT JOIN individual_sessions ins " +
                    "ON ins.student_id = st.id " +
                    "AND ins.session_date BETWEEN ? AND ? " +
                    "WHERE st.school_id = ? " +
                    "GROUP BY st.id, st.name " +
                    "ORDER BY st.name";

            cursor = db.rawQuery(
                    sql,
                    new String[]{
                            startDate,
                            endDate,
                            String.valueOf(schoolId)
                    }
            );

            while (cursor.moveToNext()) {

                IndividualReportRow row =
                        new IndividualReportRow();

                row.studentName = cursor.getString(0);
                row.sessionCount = cursor.getInt(1);
                row.averagePrice = cursor.getDouble(2);
                row.revenue = cursor.getDouble(3);

                rows.add(row);
            }

        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        return rows;
    }

    
    // قراءة الحصيلة المالية للمؤسسة
    private FinancialSummary getFinancialSummary(long schoolId) {

        FinancialSummary summary = new FinancialSummary();

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = null;

        try {

            String sql =
                    "SELECT " +

                    // مستحقات الحصص الجماعية
                    "(SELECT COALESCE(SUM(" +
                    "gs.present_count * gs.price_per_student), 0) " +
                    "FROM group_sessions gs " +
                    "INNER JOIN groups_table g " +
                    "ON g.id = gs.group_id " +
                    "WHERE g.school_id = ? " +
                    "AND gs.session_date BETWEEN ? AND ?) AS group_due, " +

                    // مستحقات الحصص الفردية
                    "(SELECT COALESCE(SUM(ins.amount), 0) " +
                    "FROM individual_sessions ins " +
                    "INNER JOIN students st " +
                    "ON st.id = ins.student_id " +
                    "WHERE st.school_id = ? " +
                    "AND ins.session_date BETWEEN ? AND ?) AS individual_due, " +

                    // المبالغ المحصلة جماعياً
                    "(SELECT COALESCE(SUM(gp.amount), 0) " +
                    "FROM group_payments gp " +
                    "INNER JOIN groups_table g " +
                    "ON g.id = gp.group_id " +
                    "WHERE g.school_id = ? " +
                    "AND gp.payment_date BETWEEN ? AND ?) AS group_paid, " +

                    // المبالغ المحصلة فردياً
                    "(SELECT COALESCE(SUM(ip.amount), 0) " +
                    "FROM individual_payments ip " +
                    "INNER JOIN students st " +
                    "ON st.id = ip.student_id " +
                    "WHERE st.school_id = ? " +
                    "AND ip.payment_date BETWEEN ? AND ?) AS individual_paid";

            String[] args = {
                    String.valueOf(schoolId),
                    startDate,
                    endDate,

                    String.valueOf(schoolId),
                    startDate,
                    endDate,

                    String.valueOf(schoolId),
                    startDate,
                    endDate,

                    String.valueOf(schoolId),
                    startDate,
                    endDate
            };

            cursor = db.rawQuery(sql, args);

            if (cursor.moveToFirst()) {

                summary.groupDue = cursor.getDouble(0);
                summary.individualDue = cursor.getDouble(1);

                summary.groupPaid = cursor.getDouble(2);
                summary.individualPaid = cursor.getDouble(3);
            }

        } finally {

            if (cursor != null) {
                cursor.close();
            }
        }

        return summary;
    }

    // تنسيق المبالغ المالية
    private String formatMoney(double amount) {

        return moneyFormat.format(amount) + " دج";
    }

    // تحويل القيمة إلى نص آمن
    private String safeText(String value) {

        if (value == null || value.trim().isEmpty()) {
            return "غير محدد";
        }

        return value.trim();
    }

    // تنسيق الفترة الزمنية
    private String getPeriodText() {

        return "من " + startDate + " إلى " + endDate;
    }

    
    // أبعاد صفحة A4 بوحدة PDF
    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;

    private static final float PAGE_MARGIN = 30;

    private PdfDocument pdfDocument;
    private Canvas pageCanvas;
    private PdfDocument.Page currentPage;

    private int pageNumber = 0;

    // تحميل صورة القالب من موارد التطبيق
    private void loadReportTemplate() {

        if (reportTemplate != null) {
            return;
        }

        Bitmap original = BitmapFactory.decodeResource(
                context.getResources(),
                R.drawable.ustadhpro_report_template
        );

        if (original == null) {
            throw new IllegalStateException(
                    "تعذر تحميل قالب التقرير"
            );
        }

        // نأخذ الجزء العلوي المخصص للرأسية
        int cropHeight = Math.max(
                1,
                (int) (original.getHeight() * 0.27f)
        );

        reportTemplate = Bitmap.createBitmap(
                original,
                0,
                0,
                original.getWidth(),
                cropHeight
        );

        if (reportTemplate != original) {
            original.recycle();
        }
    }

    // إنشاء مستند PDF جديد
    private void beginPdf() {

        pdfDocument = new PdfDocument();
        pageNumber = 0;

        loadReportTemplate();
    }

    // بدء صفحة جديدة
    private void startNewPage() {

        if (currentPage != null) {
            finishCurrentPage();
        }

        pageNumber++;

        PdfDocument.PageInfo pageInfo =
                new PdfDocument.PageInfo.Builder(
                        PAGE_WIDTH,
                        PAGE_HEIGHT,
                        pageNumber
                ).create();

        currentPage = pdfDocument.startPage(pageInfo);

        pageCanvas = currentPage.getCanvas();

        // خلفية الصفحة
        Paint background = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        background.setColor(WHITE);

        pageCanvas.drawColor(WHITE);

        // رسم الرأسية
        drawPageHeader();

        // رسم التذييل
        drawPageFooter();
    }

    // رسم رأسية الصفحة
    private void drawPageHeader() {

        if (reportTemplate == null) {
            return;
        }

        Paint imagePaint = new Paint(
                Paint.ANTI_ALIAS_FLAG |
                Paint.FILTER_BITMAP_FLAG
        );

        float headerHeight = 145;

        pageCanvas.drawBitmap(
                reportTemplate,
                null,
                new android.graphics.RectF(
                        0,
                        0,
                        PAGE_WIDTH,
                        headerHeight
                ),
                imagePaint
        );

        // مساحة بيضاء خفيفة أسفل الرأسية
        Paint linePaint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        linePaint.setColor(GOLD);
        linePaint.setStrokeWidth(1.5f);

        pageCanvas.drawLine(
                PAGE_MARGIN,
                headerHeight + 5,
                PAGE_WIDTH - PAGE_MARGIN,
                headerHeight + 5,
                linePaint
        );
    }

    // رسم تذييل الصفحة
    private void drawPageFooter() {

        Paint navyPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        navyPaint.setColor(NAVY);

        pageCanvas.drawRect(
                0,
                PAGE_HEIGHT - 34,
                PAGE_WIDTH,
                PAGE_HEIGHT,
                navyPaint
        );

        Paint goldPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        goldPaint.setColor(GOLD);
        goldPaint.setStrokeWidth(2);

        pageCanvas.drawLine(
                0,
                PAGE_HEIGHT - 34,
                PAGE_WIDTH,
                PAGE_HEIGHT - 34,
                goldPaint
        );

        Paint textPaint = new Paint(
                Paint.ANTI_ALIAS_FLAG
        );

        textPaint.setColor(WHITE);
        textPaint.setTextSize(9);
        textPaint.setTypeface(
                Typeface.create(
                        Typeface.DEFAULT,
                        Typeface.BOLD
                )
        );

        textPaint.setTextAlign(Paint.Align.CENTER);

        pageCanvas.drawText(
                "USTADHPRO  |  " + pageNumber,
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 13,
                textPaint
        );
    }

    // إنهاء الصفحة الحالية
    private void finishCurrentPage() {

        if (currentPage != null) {

            pdfDocument.finishPage(currentPage);

            currentPage = null;
            pageCanvas = null;
        }
    }

    // إنهاء مستند PDF
    private void closePdf() {

        if (pdfDocument != null) {

            finishCurrentPage();

            pdfDocument.close();
            pdfDocument = null;
        }

        if (reportTemplate != null) {
            reportTemplate.recycle();
            reportTemplate = null;
        }
    }

    // مساحة بداية محتوى الصفحة
    private float getContentTop() {
        return 165f;
    }

    // المساحة المتاحة قبل التذييل
    private float getContentBottom() {
        return PAGE_HEIGHT - 48f;
    }

    
    // رسم نص داخل صفحة PDF
    private void drawText(
            String text,
            float x,
            float y,
            float size,
            int color,
            boolean bold,
            boolean rtl
    ) {

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(color);
        paint.setTextSize(size);

        paint.setTypeface(
                Typeface.create(
                        Typeface.DEFAULT,
                        bold ? Typeface.BOLD : Typeface.NORMAL
                )
        );

        paint.setTextAlign(
                rtl ? Paint.Align.RIGHT : Paint.Align.LEFT
        );

        pageCanvas.drawText(
                text == null ? "" : text,
                x,
                y,
                paint
        );
    }

    // رسم مستطيل بحدود مستديرة
    private void drawRoundedBox(
            float left,
            float top,
            float right,
            float bottom,
            int fillColor,
            int strokeColor
    ) {

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(fillColor);
        paint.setStyle(Paint.Style.FILL);

        pageCanvas.drawRoundRect(
                left,
                top,
                right,
                bottom,
                9,
                9,
                paint
        );

        paint.setColor(strokeColor);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1);

        pageCanvas.drawRoundRect(
                left,
                top,
                right,
                bottom,
                9,
                9,
                paint
        );
    }

    // عنوان قسم
    private void drawSectionTitle(String title, float y) {

        drawRoundedBox(
                PAGE_MARGIN,
                y - 19,
                PAGE_WIDTH - PAGE_MARGIN,
                y + 8,
                LIGHT_BLUE,
                GOLD
        );

        drawText(
                title,
                PAGE_WIDTH - PAGE_MARGIN - 12,
                y,
                12,
                NAVY,
                true,
                true
        );
    }

    // معلومات المؤسسة
    private float drawSchoolInformation(
            SchoolInfo school,
            float y
    ) {

        drawSectionTitle("معلومات المؤسسة", y);

        float top = y + 17;
        float bottom = top + 67;

        drawRoundedBox(
                PAGE_MARGIN,
                top,
                PAGE_WIDTH - PAGE_MARGIN,
                bottom,
                WHITE,
                GOLD
        );

        drawText(
                "المؤسسة: " + safeText(school.name),
                PAGE_WIDTH - PAGE_MARGIN - 12,
                top + 20,
                10,
                DARK_TEXT,
                true,
                true
        );

        drawText(
                "العنوان: " + safeText(school.address),
                PAGE_WIDTH - PAGE_MARGIN - 12,
                top + 39,
                9,
                DARK_TEXT,
                false,
                true
        );

        drawText(
                "الهاتف: " + safeText(school.phone),
                PAGE_MARGIN + 12,
                top + 58,
                9,
                DARK_TEXT,
                false,
                false
        );

        drawText(
                "الفترة: " + getPeriodText(),
                PAGE_WIDTH - PAGE_MARGIN - 12,
                top + 58,
                9,
                DARK_TEXT,
                false,
                true
        );

        return bottom + 15;
    }

    // رأس جدول
    private void drawTableHeader(
            String[] columns,
            float[] widths,
            float y
    ) {

        float x = PAGE_WIDTH - PAGE_MARGIN;

        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        paint.setColor(DEEP_BLUE);

        float totalWidth = 0;

        for (float width : widths) {
            totalWidth += width;
        }

        pageCanvas.drawRect(
                x - totalWidth,
                y - 17,
                x,
                y + 5,
                paint
        );

        for (int i = 0; i < columns.length; i++) {

            float center = x - widths[i] / 2f;

            drawText(
                    columns[i],
                    center,
                    y - 3,
                    7,
                    WHITE,
                    true,
                    false
            );

            x -= widths[i];
        }
    }

    // صف في الجدول
    private void drawTableRow(
            String[] values,
            float[] widths,
            float y,
            int rowIndex
    ) {

        float x = PAGE_WIDTH - PAGE_MARGIN;

        float totalWidth = 0;

        for (float width : widths) {
            totalWidth += width;
        }

        Paint background = new Paint(Paint.ANTI_ALIAS_FLAG);

        background.setColor(
                rowIndex % 2 == 0
                        ? WHITE
                        : LIGHT_BLUE
        );

        pageCanvas.drawRect(
                x - totalWidth,
                y - 15,
                x,
                y + 7,
                background
        );

        Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);

        border.setColor(Color.rgb(220, 225, 235));
        border.setStrokeWidth(0.5f);
        border.setStyle(Paint.Style.STROKE);

        pageCanvas.drawRect(
                x - totalWidth,
                y - 15,
                x,
                y + 7,
                border
        );

        for (int i = 0; i < values.length; i++) {

            drawText(
                    values[i],
                    x - widths[i] / 2f,
                    y,
                    7,
                    DARK_TEXT,
                    false,
                    false
            );

            x -= widths[i];
        }
    }

    // جدول الأفواج الجماعية
    private float drawGroupTable(
            List<GroupReportRow> rows,
            float y
    ) {

        drawSectionTitle("المستويات والأفواج الجماعية", y);

        y += 30;

        String[] columns = {
                "المستوى",
                "الفوج",
                "الحصص",
                "الحضور",
                "سعر الحصة",
                "المداخيل"
        };

        float[] widths = {
                85, 95, 55, 65, 75, 105
        };

        drawTableHeader(columns, widths, y);

        y += 24;

        int index = 0;

        for (GroupReportRow row : rows) {

            drawTableRow(
                    new String[]{
                            safeText(row.level),
                            safeText(row.groupName),
                            String.valueOf(row.sessionCount),
                            String.valueOf(row.presentCount),
                            formatMoney(row.sessionPrice),
                            formatMoney(row.revenue)
                    },
                    widths,
                    y,
                    index
            );

            y += 22;
            index++;
        }

        if (rows.isEmpty()) {

            drawTableRow(
                    new String[]{
                            "لا توجد أفواج",
                            "",
                            "0",
                            "0",
                            formatMoney(0),
                            formatMoney(0)
                    },
                    widths,
                    y,
                    0
            );

            y += 22;
        }

        return y + 12;
    }

    // جدول الحصص الفردية
    private float drawIndividualTable(
            List<IndividualReportRow> rows,
            float y
    ) {

        drawSectionTitle("الحصص الفردية", y);

        y += 30;

        String[] columns = {
                "اسم التلميذ",
                "عدد الحصص",
                "متوسط سعر الحصة",
                "مجموع المداخيل"
        };

        float[] widths = {
                150, 90, 120, 120
        };

        drawTableHeader(columns, widths, y);

        y += 24;

        int index = 0;

        for (IndividualReportRow row : rows) {

            drawTableRow(
                    new String[]{
                            safeText(row.studentName),
                            String.valueOf(row.sessionCount),
                            formatMoney(row.averagePrice),
                            formatMoney(row.revenue)
                    },
                    widths,
                    y,
                    index
            );

            y += 22;
            index++;
        }

        if (rows.isEmpty()) {

            drawTableRow(
                    new String[]{
                            "لا يوجد تلاميذ",
                            "0",
                            formatMoney(0),
                            formatMoney(0)
                    },
                    widths,
                    y,
                    0
            );

            y += 22;
        }

        return y + 12;
    }

    
    // رسم بطاقة مالية
    private void drawFinancialCard(
            String title,
            double amount,
            float left,
            float top,
            float width,
            float height,
            int accentColor
    ) {

        float right = left + width;
        float bottom = top + height;

        drawRoundedBox(
                left,
                top,
                right,
                bottom,
                WHITE,
                accentColor
        );

        Paint stripe = new Paint(Paint.ANTI_ALIAS_FLAG);
        stripe.setColor(accentColor);

        pageCanvas.drawRoundRect(
                right - 5,
                top + 5,
                right - 1,
                bottom - 5,
                2,
                2,
                stripe
        );

        drawText(
                title,
                right - 13,
                top + 22,
                9,
                DARK_TEXT,
                true,
                true
        );

        drawText(
                formatMoney(amount),
                right - 13,
                top + 46,
                10,
                accentColor,
                true,
                true
        );
    }

    // رسم الحصيلة المالية
    private float drawFinancialSummary(
            FinancialSummary summary,
            float y
    ) {

        drawSectionTitle("الحصيلة المالية", y);

        y += 22;

        float gap = 9;

        float cardWidth =
                (PAGE_WIDTH - PAGE_MARGIN * 2 - gap) / 2f;

        float cardHeight = 62;

        drawFinancialCard(
                "المداخيل الجماعية",
                summary.groupDue,
                PAGE_MARGIN,
                y,
                cardWidth,
                cardHeight,
                DEEP_BLUE
        );

        drawFinancialCard(
                "المداخيل الفردية",
                summary.individualDue,
                PAGE_MARGIN + cardWidth + gap,
                y,
                cardWidth,
                cardHeight,
                GOLD
        );

        y += cardHeight + 10;

        drawFinancialCard(
                "إجمالي المستحقات",
                summary.getTotalDue(),
                PAGE_MARGIN,
                y,
                cardWidth,
                cardHeight,
                DEEP_BLUE
        );

        drawFinancialCard(
                "المبالغ المحصلة",
                summary.getTotalPaid(),
                PAGE_MARGIN + cardWidth + gap,
                y,
                cardWidth,
                cardHeight,
                Color.rgb(35, 145, 105)
        );

        y += cardHeight + 10;

        drawFinancialCard(
                "المبلغ المتبقي",
                summary.getRemaining(),
                PAGE_MARGIN,
                y,
                PAGE_WIDTH - PAGE_MARGIN * 2,
                cardHeight,
                Color.rgb(190, 65, 65)
        );

        return y + cardHeight + 15;
    }

    // رسم عنوان التقرير
    private void drawReportTitle(float y) {

        drawText(
                "التقرير الإداري والمالي",
                PAGE_WIDTH / 2f,
                y,
                17,
                NAVY,
                true,
                false
        );

        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);

        line.setColor(GOLD);
        line.setStrokeWidth(2);

        pageCanvas.drawLine(
                190,
                y + 9,
                PAGE_WIDTH - 190,
                y + 9,
                line
        );
    }

    
    // التأكد من توفر مساحة كافية قبل الرسم
    private float ensurePageSpace(float currentY, float neededHeight) {

        if (currentY + neededHeight > getContentBottom()) {

            startNewPage();

            return getContentTop();
        }

        return currentY;
    }

    // رسم صف جماعي مع الانتقال التلقائي
    private float drawGroupRowsWithPagination(
            List<GroupReportRow> rows,
            float y
    ) {

        String[] columns = {
                "المستوى",
                "الفوج",
                "الحصص",
                "الحضور",
                "سعر الحصة",
                "المداخيل"
        };

        float[] widths = {
                85, 95, 55, 65, 75, 105
        };

        int index = 0;

        for (GroupReportRow row : rows) {

            y = ensurePageSpace(y, 45);

            if (y == getContentTop()) {

                drawSectionTitle(
                        "المستويات والأفواج الجماعية - متابعة",
                        y
                );

                y += 30;

                drawTableHeader(columns, widths, y);

                y += 24;
            }

            drawTableRow(
                    new String[]{
                            safeText(row.level),
                            safeText(row.groupName),
                            String.valueOf(row.sessionCount),
                            String.valueOf(row.presentCount),
                            formatMoney(row.sessionPrice),
                            formatMoney(row.revenue)
                    },
                    widths,
                    y,
                    index
            );

            y += 22;
            index++;
        }

        return y + 12;
    }

    // رسم صفوف التلاميذ مع الانتقال التلقائي
    private float drawIndividualRowsWithPagination(
            List<IndividualReportRow> rows,
            float y
    ) {

        String[] columns = {
                "اسم التلميذ",
                "عدد الحصص",
                "متوسط سعر الحصة",
                "مجموع المداخيل"
        };

        float[] widths = {
                150, 90, 120, 120
        };

        int index = 0;

        for (IndividualReportRow row : rows) {

            y = ensurePageSpace(y, 45);

            if (y == getContentTop()) {

                drawSectionTitle(
                        "الحصص الفردية - متابعة",
                        y
                );

                y += 30;

                drawTableHeader(columns, widths, y);

                y += 24;
            }

            drawTableRow(
                    new String[]{
                            safeText(row.studentName),
                            String.valueOf(row.sessionCount),
                            formatMoney(row.averagePrice),
                            formatMoney(row.revenue)
                    },
                    widths,
                    y,
                    index
            );

            y += 22;
            index++;
        }

        return y + 12;
    }

    // الانتقال إلى صفحة جديدة مع المحافظة على التصميم
    private void moveToNextPage() {

        startNewPage();
    }

    // رسم معلومات متابعة الصفحة
    private void drawContinuationTitle(String title) {

        drawSectionTitle(title, getContentTop());
    }

    private void drawCompleteSchoolReport(SchoolInfo school) {
    
        List<GroupReportRow> groups =
                getGroupReportRows(school.id);

        List<IndividualReportRow> individuals =
                getIndividualReportRows(school.id);

        FinancialSummary summary =
                getFinancialSummary(school.id);

        float y = getContentTop();

        drawReportTitle(y);
        y += 35;

        y = drawSchoolInformation(school, y);

        y = ensurePageSpace(y, 65);

        drawSectionTitle("المستويات والأفواج الجماعية", y);
        y += 30;

        String[] groupColumns = {
                "المستوى",
                "الفوج",
                "الحصص",
                "الحضور",
                "سعر الحصة",
                "المداخيل"
        };

        float[] groupWidths = {
                85, 95, 55, 65, 75, 105
        };

        drawTableHeader(groupColumns, groupWidths, y);
        y += 24;

        y = drawGroupRowsWithPagination(groups, y);

        y = ensurePageSpace(y, 65);

        drawSectionTitle("الحصص الفردية", y);
        y += 30;

        String[] individualColumns = {
                "اسم التلميذ",
                "عدد الحصص",
                "متوسط سعر الحصة",
                "مجموع المداخيل"
        };

        float[] individualWidths = {
                150, 90, 120, 120
        };

        drawTableHeader(individualColumns, individualWidths, y);
        y += 24;

        y = drawIndividualRowsWithPagination(
                individuals,
                y
        );

        y = ensurePageSpace(y, 230);

        drawFinancialSummary(summary, y);
    }

    // عرض رسالة للمستخدم
    private void showMessage(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
    
    // حفظ ملف PDF في مجلد التنزيلات
    private void savePdf(String fileName, String displayName) {

        if (pdfDocument == null) {
            showMessage("لا يوجد تقرير لحفظه");
            return;
        }

        OutputStream outputStream = null;

        try {

            String cleanName = fileName.replaceAll(
                    "[\\\\/:*?\"<>|]",
                    "_"
            );

            ContentValues values = new ContentValues();

            values.put(
                    MediaStore.Downloads.DISPLAY_NAME,
                    cleanName + ".pdf"
            );

            values.put(
                    MediaStore.Downloads.MIME_TYPE,
                    "application/pdf"
            );

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                values.put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS
                );

                Uri uri = context.getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );

                if (uri == null) {
                    throw new Exception("تعذر إنشاء ملف PDF");
                }

                outputStream =
                        context.getContentResolver().openOutputStream(uri);

                if (outputStream == null) {
                    throw new Exception("تعذر فتح ملف الحفظ");
                }

                pdfDocument.writeTo(outputStream);

                outputStream.flush();

                showMessage(
                        "تم حفظ التقرير في التنزيلات: " + cleanName
                );

                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("application/pdf");
                shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
                shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                context.startActivity(
                        Intent.createChooser(
                                shareIntent,
                                "مشاركة التقرير"
                        )
                );

            } else {

                File downloads = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS
                );

                if (!downloads.exists()) {
                    downloads.mkdirs();
                }

                File file = new File(
                        downloads,
                        cleanName + ".pdf"
                );

                outputStream = new java.io.FileOutputStream(file);

                pdfDocument.writeTo(outputStream);

                outputStream.flush();

                showMessage(
                        "تم حفظ التقرير في: " + file.getAbsolutePath()
                );
            }

        } catch (Exception e) {

            showMessage(
                    "حدث خطأ أثناء حفظ التقرير: " + e.getMessage()
            );

        } finally {

            try {
                if (outputStream != null) {
                    outputStream.close();
                }
            } catch (Exception ignored) {
            }
        }
    }

    // استقبال نتيجة اختيار الملف
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // الحفظ يتم مباشرة عبر MediaStore.
    }

    // إغلاق مستند PDF وتحرير الذاكرة
    private void closePdf() {

        if (pdfDocument != null) {

            try {
                pdfDocument.close();
            } catch (Exception ignored) {
            }

            pdfDocument = null;
            pageCanvas = null;
            currentPage = null;
        }

        if (reportTemplate != null) {
            reportTemplate.recycle();
            reportTemplate = null;
        }
    }

}

