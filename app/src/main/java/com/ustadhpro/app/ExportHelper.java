
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.Calendar;

public class ExportHelper {

    private final Context context;
    private final DatabaseHelper databaseHelper;

    private static final int MODE_ONE = 0;
    private static final int MODE_EACH = 1;
    private static final int MODE_ALL = 2;

    private final ArrayList<Long> schoolIds = new ArrayList<>();
    private final ArrayList<String> schoolNames = new ArrayList<>();

    private String fromDate = "";
    private String toDate = "";

    public ExportHelper(Context context) {
        this.context = context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    // =====================================================
    // مجلد التصدير
    // =====================================================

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
                "yyyy-MM-dd_HH-mm-ss",
                Locale.US
        ).format(new Date());
    }

    private String safeFileName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_")
                .replaceAll("\\s+", "_");
    }

    // =====================================================
    // واجهة اختيار التصدير
    // =====================================================

    public void showPdfExportDialog() {

        try {
            loadSchools();

            if (schoolIds.isEmpty()) {
                Toast.makeText(
                        context,
                        "لا توجد مؤسسات مسجلة",
                        Toast.LENGTH_LONG
                ).show();
                return;
            }

            LinearLayout root = new LinearLayout(context);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setPadding(35, 20, 35, 10);

            TextView title = new TextView(context);
            title.setText("إعداد تصدير ملفات PDF");
            title.setTextSize(19);
            title.setTypeface(null, Typeface.BOLD);
            title.setGravity(Gravity.CENTER);
            root.addView(title);

            TextView modeLabel = new TextView(context);
            modeLabel.setText("طريقة التصدير:");
            modeLabel.setTextSize(16);
            modeLabel.setPadding(0, 25, 0, 8);
            root.addView(modeLabel);

            RadioGroup modes = new RadioGroup(context);
            modes.setOrientation(RadioGroup.VERTICAL);

            RadioButton one = new RadioButton(context);
            one.setText("مؤسسة واحدة في ملف PDF");
            one.setId(1001);

            RadioButton each = new RadioButton(context);
            each.setText("كل مؤسسة في ملف PDF مستقل");
            each.setId(1002);

            RadioButton all = new RadioButton(context);
            all.setText("جميع المؤسسات في ملف PDF واحد");
            all.setId(1003);

            modes.addView(one);
            modes.addView(each);
            modes.addView(all);
            modes.check(1001);

            root.addView(modes);

            TextView schoolLabel = new TextView(context);
            schoolLabel.setText("اختر المؤسسة:");
            schoolLabel.setTextSize(16);
            schoolLabel.setPadding(0, 20, 0, 5);
            root.addView(schoolLabel);

            Spinner schoolSpinner = new Spinner(context);

            ArrayAdapter<String> adapter =
                    new ArrayAdapter<>(
                            context,
                            android.R.layout.simple_spinner_item,
                            schoolNames
                    );

            adapter.setDropDownViewResource(
                    android.R.layout.simple_spinner_dropdown_item
            );

            schoolSpinner.setAdapter(adapter);
            root.addView(schoolSpinner);

            TextView dateLabel = new TextView(context);
            dateLabel.setText("الفترة المطلوبة:");
            dateLabel.setTextSize(16);
            dateLabel.setPadding(0, 20, 0, 5);
            root.addView(dateLabel);

            Button fromButton = new Button(context);
            Button toButton = new Button(context);

            fromDate = today();
            toDate = today();

            fromButton.setText("من تاريخ: " + fromDate);
            toButton.setText("إلى تاريخ: " + toDate);

            root.addView(fromButton);
            root.addView(toButton);

            fromButton.setOnClickListener(v ->
                    chooseDate(true, fromButton)
            );

            toButton.setOnClickListener(v ->
                    chooseDate(false, toButton)
            );

            modes.setOnCheckedChangeListener((group, checkedId) -> {

                int visibility = checkedId == 1001
                        ? View.VISIBLE
                        : View.GONE;

                schoolLabel.setVisibility(visibility);
                schoolSpinner.setVisibility(visibility);
            });

            new AlertDialog.Builder(context)
                    .setTitle("تصدير PDF")
                    .setView(root)
                    .setNegativeButton("إلغاء", null)
                    .setPositiveButton("إنشاء ملفات PDF", (dialog, which) -> {

                        int selectedMode = modes.getCheckedRadioButtonId();

                        int mode = MODE_ONE;

                        if (selectedMode == 1002) {
                            mode = MODE_EACH;
                        } else if (selectedMode == 1003) {
                            mode = MODE_ALL;
                        }

                        if (fromDate.compareTo(toDate) > 0) {
                            Toast.makeText(
                                    context,
                                    "تاريخ البداية يجب أن يسبق تاريخ النهاية",
                                    Toast.LENGTH_LONG
                            ).show();
                            return;
                        }

                        try {

                            if (mode == MODE_ONE) {

                                int position =
                                        schoolSpinner.getSelectedItemPosition();

                                if (position < 0 || position >= schoolIds.size()) {
                                    throw new Exception("اختر المؤسسة");
                                }

                                long id = schoolIds.get(position);

                                exportSchoolPDF(id, fromDate, toDate);

                            } else if (mode == MODE_EACH) {

                                exportEachSchoolPDF(fromDate, toDate);

                            } else {

                                exportAllSchoolsPDF(fromDate, toDate);
                            }

                        } catch (Exception e) {
                            showError(e);
                        }
                    })
                    .show();

        } catch (Exception e) {
            showError(e);
        }
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd",
                Locale.US
        ).format(new Date());
    }

    private void chooseDate(
            boolean start,
            Button button
    ) {

        Calendar calendar = Calendar.getInstance();

        DatePickerDialog picker = new DatePickerDialog(
                context,
                (view, year, month, day) -> {

                    String value = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            year,
                            month + 1,
                            day
                    );

                    if (start) {
                        fromDate = value;
                        button.setText("من تاريخ: " + value);
                    } else {
                        toDate = value;
                        button.setText("إلى تاريخ: " + value);
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    private void loadSchools() {

        schoolIds.clear();
        schoolNames.clear();

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        try (Cursor c = db.rawQuery(
                "SELECT id, name FROM schools ORDER BY name",
                null
        )) {

            while (c.moveToNext()) {
                schoolIds.add(c.getLong(0));
                schoolNames.add(c.getString(1));
            }
        }
    }

    // =====================================================
    // تصدير مؤسسة واحدة
    // =====================================================

    public File exportSchoolPDF(
            long schoolId,
            String from,
            String to
    ) throws Exception {

        PdfWriter writer = new PdfWriter();

        try {

            writeSchoolReport(
                    writer,
                    schoolId,
                    from,
                    to
            );

            String schoolName = getSchoolName(schoolId);

            File file = new File(
                    getExportDirectory(),
                    safeFileName(schoolName)
                            + "_" + from
                            + "_" + to
                            + "_" + getDateSuffix()
                            + ".pdf"
            );

            writer.save(file);

            showSuccess(file);

            return file;

        } finally {
            writer.close();
        }
    }

    // =====================================================
    // كل مؤسسة في ملف مستقل
    // =====================================================

    public ArrayList<File> exportEachSchoolPDF(
            String from,
            String to
    ) throws Exception {

        loadSchools();

        ArrayList<File> files = new ArrayList<>();

        for (int i = 0; i < schoolIds.size(); i++) {

            PdfWriter writer = new PdfWriter();

            try {

                long id = schoolIds.get(i);

                writeSchoolReport(
                        writer,
                        id,
                        from,
                        to
                );

                File file = new File(
                        getExportDirectory(),
                        safeFileName(schoolNames.get(i))
                                + "_" + from
                                + "_" + to
                                + "_" + getDateSuffix()
                                + ".pdf"
                );

                writer.save(file);
                files.add(file);

            } finally {
                writer.close();
            }
        }

        Toast.makeText(
                context,
                "تم إنشاء " + files.size()
                        + " ملف PDF بنجاح",
                Toast.LENGTH_LONG
        ).show();

        return files;
    }

    // =====================================================
    // جميع المؤسسات في ملف واحد
    // =====================================================

    public File exportAllSchoolsPDF(
            String from,
            String to
    ) throws Exception {

        loadSchools();

        PdfWriter writer = new PdfWriter();

        try {

            writer.paragraph(
                    "التقرير الشامل لجميع المؤسسات",
                    22,
                    true
            );

            writer.paragraph(
                    "الفترة: " + from + " إلى " + to,
                    13,
                    false
            );

            for (long id : schoolIds) {

                writer.newPage();

                writeSchoolReport(
                        writer,
                        id,
                        from,
                        to
                );
            }

            File file = new File(
                    getExportDirectory(),
                    "جميع_المؤسسات_"
                            + from + "_" + to
                            + "_" + getDateSuffix()
                            + ".pdf"
            );

            writer.save(file);

            showSuccess(file);

            return file;

        } finally {
            writer.close();
        }
    }

    // =====================================================
    // تقرير المؤسسة
    // =====================================================

    private void writeSchoolReport(
            PdfWriter writer,
            long schoolId,
            String from,
            String to
    ) throws Exception {

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        String schoolName = getSchoolName(schoolId);

        writer.paragraph(
                "تقرير المؤسسة: " + schoolName,
                21,
                true
        );

        writer.paragraph(
                "الفترة: " + from + " إلى " + to,
                12,
                false
        );

        writer.section("معلومات المؤسسة");

        addQuerySection(
                writer,
                db,
                "SELECT name, address, phone, created_at " +
                "FROM schools WHERE id=?",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("المستويات");

        addQuerySection(
                writer,
                db,
                "SELECT name, created_at FROM school_levels " +
                "WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("الأفواج");

        addQuerySection(
                writer,
                db,
                "SELECT level, group_name, created_at " +
                "FROM groups_table WHERE school_id=? " +
                "ORDER BY level, group_name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("التلاميذ");

        addQuerySection(
                writer,
                db,
                "SELECT name, phone, guardian_phone, level, " +
                "session_price, notes " +
                "FROM students WHERE school_id=? ORDER BY name",
                new String[]{String.valueOf(schoolId)}
        );

        writer.section("حصص الأفواج خلال الفترة");

        addQuerySection(
                writer,
                db,
                "SELECT g.group_name, g.level, s.session_number, " +
                "s.session_date, s.start_time, s.end_time, " +
                "s.present_count, s.absent_count, " +
                "s.price_per_student, s.notes " +
                "FROM group_sessions s " +
                "JOIN groups_table g ON g.id=s.group_id " +
                "WHERE g.school_id=? " +
                "AND date(s.session_date) BETWEEN date(?) AND date(?) " +
                "ORDER BY s.session_date, g.group_name",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        writer.section("مدفوعات الأفواج خلال الفترة");

        addQuerySection(
                writer,
                db,
                "SELECT g.group_name, g.level, p.amount, " +
                "p.payment_date, p.notes " +
                "FROM group_payments p " +
                "JOIN groups_table g ON g.id=p.group_id " +
                "WHERE g.school_id=? " +
                "AND date(p.payment_date) BETWEEN date(?) AND date(?) " +
                "ORDER BY p.payment_date",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        writer.section("الحصص الفردية خلال الفترة");

        addQuerySection(
                writer,
                db,
                "SELECT st.name, s.session_number, s.session_date, " +
                "s.start_time, s.end_time, s.amount, s.notes " +
                "FROM individual_sessions s " +
                "JOIN students st ON st.id=s.student_id " +
                "WHERE st.school_id=? " +
                "AND date(s.session_date) BETWEEN date(?) AND date(?) " +
                "ORDER BY s.session_date, st.name",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        writer.section("مدفوعات الحصص الفردية خلال الفترة");

        addQuerySection(
                writer,
                db,
                "SELECT st.name, p.amount, p.payment_date, p.notes " +
                "FROM individual_payments p " +
                "JOIN students st ON st.id=p.student_id " +
                "WHERE st.school_id=? " +
                "AND date(p.payment_date) BETWEEN date(?) AND date(?) " +
                "ORDER BY p.payment_date",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        writer.section("الحصيلة المالية للفترة");

        addFinancialSummary(
                writer,
                db,
                schoolId,
                from,
                to
        );
    }

    // =====================================================
    // عرض نتائج SQL
    // =====================================================

    private void addQuerySection(
            PdfWriter writer,
            SQLiteDatabase db,
            String sql,
            String[] args
    ) throws Exception {

        try (Cursor cursor = db.rawQuery(sql, args)) {

            if (cursor.getCount() == 0) {

                writer.paragraph(
                        "لا توجد بيانات خلال هذه الفترة.",
                        11,
                        false
                );

                return;
            }

            while (cursor.moveToNext()) {

                StringBuilder row = new StringBuilder();

                for (int i = 0; i < cursor.getColumnCount(); i++) {

                    if (i > 0) {
                        row.append("   |   ");
                    }

                    row.append(cursor.getColumnName(i));
                    row.append(": ");

                    if (!cursor.isNull(i)) {
                        row.append(cursor.getString(i));
                    } else {
                        row.append("-");
                    }
                }

                writer.paragraph(
                        row.toString(),
                        10,
                        false
                );
            }
        }
    }

    // =====================================================
    // الحصيلة المالية
    // =====================================================

    private void addFinancialSummary(
            PdfWriter writer,
            SQLiteDatabase db,
            long schoolId,
            String from,
            String to
    ) {

        double groupDue = scalar(
                db,
                "SELECT COALESCE(SUM(s.present_count * s.price_per_student),0) " +
                "FROM group_sessions s " +
                "JOIN groups_table g ON g.id=s.group_id " +
                "WHERE g.school_id=? " +
                "AND date(s.session_date) BETWEEN date(?) AND date(?)",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        double groupPaid = scalar(
                db,
                "SELECT COALESCE(SUM(p.amount),0) " +
                "FROM group_payments p " +
                "JOIN groups_table g ON g.id=p.group_id " +
                "WHERE g.school_id=? " +
                "AND date(p.payment_date) BETWEEN date(?) AND date(?)",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        double individualDue = scalar(
                db,
                "SELECT COALESCE(SUM(s.amount),0) " +
                "FROM individual_sessions s " +
                "JOIN students st ON st.id=s.student_id " +
                "WHERE st.school_id=? " +
                "AND date(s.session_date) BETWEEN date(?) AND date(?)",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        double individualPaid = scalar(
                db,
                "SELECT COALESCE(SUM(p.amount),0) " +
                "FROM individual_payments p " +
                "JOIN students st ON st.id=p.student_id " +
                "WHERE st.school_id=? " +
                "AND date(p.payment_date) BETWEEN date(?) AND date(?)",
                new String[]{
                        String.valueOf(schoolId),
                        from,
                        to
                }
        );

        writer.paragraph(
                "مستحقات الأفواج: " + money(groupDue),
                12,
                false
        );

        writer.paragraph(
                "مدفوعات الأفواج: " + money(groupPaid),
                12,
                false
        );

        writer.paragraph(
                "مستحقات الحصص الفردية: " + money(individualDue),
                12,
                false
        );

        writer.paragraph(
                "مدفوعات الحصص الفردية: " + money(individualPaid),
                12,
                false
        );

        writer.paragraph(
                "إجمالي المستحقات: "
                        + money(groupDue + individualDue),
                13,
                true
        );

        writer.paragraph(
                "إجمالي المدفوعات: "
                        + money(groupPaid + individualPaid),
                13,
                true
        );

        writer.paragraph(
                "الفرق بين المستحقات والمدفوعات: "
                        + money(
                        (groupDue + individualDue)
                                - (groupPaid + individualPaid)
                ),
                13,
                true
        );
    }

    private double scalar(
            SQLiteDatabase db,
            String sql,
            String[] args
    ) {

        try (Cursor c = db.rawQuery(sql, args)) {

            if (c.moveToFirst()) {
                return c.getDouble(0);
            }
        }

        return 0;
    }

    private String money(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    private String getSchoolName(long id) {

        SQLiteDatabase db =
                databaseHelper.getReadableDatabase();

        try (Cursor c = db.rawQuery(
                "SELECT name FROM schools WHERE id=?",
                new String[]{String.valueOf(id)}
        )) {

            if (c.moveToFirst()) {
                return c.getString(0);
            }
        }

        return "المؤسسة";
    }

    // =====================================================
    // كاتب PDF يدعم العربية وتقسيم الصفحات
    // =====================================================

    private class PdfWriter {

        private final PdfDocument document =
                new PdfDocument();

        private PdfDocument.Page page;
        private Canvas canvas;

        private int pageNumber = 0;

        private float y;

        private final int pageWidth = 595;
        private final int pageHeight = 842;
        private final int margin = 38;
        private final int contentWidth =
                pageWidth - (margin * 2);

        private final TextPaint textPaint =
                new TextPaint(Paint.ANTI_ALIAS_FLAG);

        PdfWriter() {
            startPage();
        }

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

            canvas.drawColor(0xFFFFFFFF);

            y = 45;

            Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
            line.setColor(0xFF17345D);
            line.setStrokeWidth(3);

            canvas.drawLine(
                    margin,
                    25,
                    pageWidth - margin,
                    25,
                    line
            );
        }

        void newPage() {

            if (page != null) {
                document.finishPage(page);
            }

            startPage();
        }

        void section(String title) {

            if (y > pageHeight - 90) {
                newPage();
            }

            Paint background =
                    new Paint(Paint.ANTI_ALIAS_FLAG);

            background.setColor(0xFFEAF0F8);

            canvas.drawRoundRect(
                    margin,
                    y,
                    pageWidth - margin,
                    y + 29,
                    7,
                    7,
                    background
            );

            y += 5;

            paragraph(title, 15, true);

            y += 5;
        }

        void paragraph(
                String value,
                float size,
                boolean bold
        ) {

            if (value == null || value.trim().isEmpty()) {
                return;
            }

            textPaint.setTextSize(size);
            textPaint.setColor(0xFF172B45);

            textPaint.setTypeface(
                    bold
                            ? Typeface.create(
                                    "sans-serif",
                                    Typeface.BOLD
                            )
                            : Typeface.create(
                                    "sans-serif",
                                    Typeface.NORMAL
                            )
            );

            
StaticLayout layout;

if (android.os.Build.VERSION.SDK_INT >= 23) {
    layout = StaticLayout.Builder
            .obtain(value, 0, value.length(), textPaint, contentWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(4f, 1.25f)
            .setIncludePad(false)
            .build();
} else {
    layout = new StaticLayout(
            value,
            textPaint,
            contentWidth,
            Layout.Alignment.ALIGN_NORMAL,
            1.25f,
            4f,
            false
    );
}
            

            int height = layout.getHeight();

            if (y + height > pageHeight - 45) {
                newPage();
            }

            canvas.save();

            canvas.translate(margin, y);
            layout.draw(canvas);

            canvas.restore();

            y += height + 8;
        }

        void save(File file) throws Exception {

            if (page != null) {
                document.finishPage(page);
                page = null;
            }

            try (FileOutputStream output =
                         new FileOutputStream(file)) {

                document.writeTo(output);
                output.flush();
            }
        }

        void close() {
            document.close();
        }
    }

    // =====================================================
    // وظائف CSV القديمة
    // =====================================================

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
                safeFileName(title)
                        + "_" + getDateSuffix()
                        + ".csv"
        );

        try (OutputStreamWriter writer =
                     new OutputStreamWriter(
                             new FileOutputStream(file),
                             StandardCharsets.UTF_8
                     )) {

            writer.write('\uFEFF');

            if (headers != null) {

                for (int i = 0; i < headers.length; i++) {

                    if (i > 0) {
                        writer.write(",");
                    }

                    writer.write(escapeCSV(headers[i]));
                }

                writer.write("\n");
            }

            if (rows != null) {

                for (String[] row : rows) {

                    for (int i = 0; i < row.length; i++) {

                        if (i > 0) {
                            writer.write(",");
                        }

                        writer.write(escapeCSV(row[i]));
                    }

                    writer.write("\n");
                }
            }
        }

        return file;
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

            int count = cursor.getColumnCount();

            String[] headers = new String[count];

            for (int i = 0; i < count; i++) {
                headers[i] = cursor.getColumnName(i);
            }

            ArrayList<String[]> rows =
                    new ArrayList<>();

            while (cursor.moveToNext()) {

                String[] row = new String[count];

                for (int i = 0; i < count; i++) {

                    row[i] = cursor.isNull(i)
                            ? ""
                            : cursor.getString(i);
                }

                rows.add(row);
            }

            return exportCSV(
                    title,
                    headers,
                    rows.toArray(new String[0][])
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
                    "تم التصدير بنجاح:\n"
                            + file.getAbsolutePath(),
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
                    "school_levels",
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
        exportSafely("حصص_الأفواج", "group_sessions");
    }

    public void exportGroupPayments() {
        exportSafely("مدفوعات_الأفواج", "group_payments");
    }

    public void exportIndividualSessions() {
        exportSafely("الحصص_الفردية", "individual_sessions");
    }

    public void exportIndividualPayments() {
        exportSafely("مدفوعات_التلاميذ", "individual_payments");
    }

    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {
        // محفوظ للتوافق مع MainActivity.
    }

    private void showSuccess(File file) {

        Toast.makeText(
                context,
                "تم إنشاء ملف PDF بنجاح:\n"
                        + file.getAbsolutePath(),
                Toast.LENGTH_LONG
        ).show();
    }

    private void showError(Exception e) {

        String message = e.getMessage();

        Toast.makeText(
                context,
                "فشل التصدير: "
                        + (message == null
                        ? "خطأ غير معروف"
                        : message),
                Toast.LENGTH_LONG
        ).show();
    }
}
