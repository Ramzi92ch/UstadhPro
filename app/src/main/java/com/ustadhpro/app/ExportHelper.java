
package com.ustadhpro.app;

import android.app.*;
import android.content.*;
import android.content.ContentValues;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.*;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.text.*;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.*;
import android.widget.*;

import java.io.*;
import java.text.*;
import java.util.*;

public class ExportHelper {

    private final Context context;
    private final DatabaseHelper dbHelper;

    private final int NAVY = Color.rgb(25, 52, 95);
    private final int BLUE = Color.rgb(50, 108, 229);
    private final int GOLD = Color.rgb(217, 185, 120);
    private final int BG = Color.rgb(244, 246, 250);
    private final int INK = Color.rgb(32, 45, 69);
    private final int MUTED = Color.rgb(120, 130, 145);
    private final int WHITE = Color.WHITE;

    private final int W = 595;
    private final int H = 842;
    private final int M = 28;
    private final int CW = 539;
    private final int BOTTOM = 805;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private final DecimalFormat money =
            new DecimalFormat("#,##0.00");

    private PdfDocument pdf;
    private PdfDocument.Page page;
    private Canvas canvas;
    private Bitmap header;

    private float y;
    private int pageNumber;
    private float contentScale = 1f;

    private String startDate;
    private String endDate;
    private School currentSchool;

    private static class School {
        int id;
        String name;

        School(int id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private static class GroupRow {
        String level, group;
        int sessions, present;
        double price, total;
    }

    private static class IndividualRow {
        String student;
        int sessions;
        double total;
    }

    private static class Finance {
        double group;
        double individual;

        double total() {
            return group + individual;
        }
    }

    public ExportHelper(Context context) {
        this.context = context;
        this.dbHelper = new DatabaseHelper(context);
        dateFormat.setLenient(false);
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private String amount(double value) {
        return money.format(value) + " دج";
    }

    private List<School> getSchools() {
        List<School> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        try (Cursor c = db.rawQuery(
                "SELECT id,name FROM schools ORDER BY name", null)) {

            while (c.moveToNext()) {
                result.add(new School(
                        c.getInt(0),
                        safe(c.getString(1))
                ));
            }
        }

        return result;
    }

    public void showPdfExportDialog() {
        String[] options = {
                "تصدير تقرير مؤسسة",
                "تصدير تقارير جميع المؤسسات"
        };

        new AlertDialog.Builder(context)
                .setTitle("تصدير تقرير PDF")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) chooseSchool();
                    else chooseDates(null);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void chooseSchool() {
        List<School> schools = getSchools();

        if (schools.isEmpty()) {
            Toast.makeText(context,
                    "لا توجد مؤسسات للتصدير",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[schools.size()];

        for (int i = 0; i < schools.size(); i++) {
            names[i] = schools.get(i).name;
        }

        new AlertDialog.Builder(context)
                .setTitle("اختر المؤسسة")
                .setItems(names, (d, which) ->
                        chooseDates(schools.get(which)))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void chooseDates(School school) {
        String today = dateFormat.format(new Date());

        LinearLayout box = new LinearLayout(context);
        box.setPadding(35, 20, 35, 10);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        EditText from = new EditText(context);
        from.setSingleLine(true);
        from.setHint("من تاريخ: 2026-01-01");
        from.setText(today);

        EditText to = new EditText(context);
        to.setSingleLine(true);
        to.setHint("إلى تاريخ: 2026-12-31");
        to.setText(today);

        box.addView(from);
        box.addView(to);

        new AlertDialog.Builder(context)
                .setTitle("فترة التقرير")
                .setView(box)
                .setPositiveButton("إنشاء PDF", (d, w) -> {
                    startDate = from.getText().toString().trim();
                    endDate = to.getText().toString().trim();

                    if (!validDates()) {
                        Toast.makeText(context,
                                "تحقق من صيغة وترتيب التاريخ",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (school == null) exportAll();
                    else exportOne(school);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private boolean validDates() {
        try {
            Date a = dateFormat.parse(startDate);
            Date b = dateFormat.parse(endDate);

            return a != null && b != null && !a.after(b);
        } catch (Exception e) {
            return false;
        }
    }

    private List<GroupRow> groupRows(int schoolId) {
        List<GroupRow> rows = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql =
                "SELECT g.level,g.group_name," +
                "COUNT(s.id),COALESCE(SUM(s.present_count),0)," +
                "COALESCE(AVG(s.price_per_student),0)," +
                "COALESCE(SUM(s.present_count*s.price_per_student),0) " +
                "FROM groups_table g " +
                "LEFT JOIN group_sessions s ON s.group_id=g.id " +
                "AND s.session_date BETWEEN ? AND ? " +
                "WHERE g.school_id=? " +
                "GROUP BY g.id ORDER BY g.level,g.group_name";

        try (Cursor c = db.rawQuery(sql, new String[]{
                startDate, endDate, String.valueOf(schoolId)
        })) {
            while (c.moveToNext()) {
                GroupRow r = new GroupRow();
                r.level = safe(c.getString(0));
                r.group = safe(c.getString(1));
                r.sessions = c.getInt(2);
                r.present = c.getInt(3);
                r.price = c.getDouble(4);
                r.total = c.getDouble(5);
                rows.add(r);
            }
        }

        return rows;
    }

    private List<IndividualRow> individualRows(int schoolId) {
        List<IndividualRow> rows = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql =
                "SELECT st.name,COUNT(s.id)," +
                "COALESCE(SUM(s.amount),0) " +
                "FROM students st " +
                "LEFT JOIN individual_sessions s ON s.student_id=st.id " +
                "AND s.session_date BETWEEN ? AND ? " +
                "WHERE st.school_id=? " +
                "GROUP BY st.id ORDER BY st.name";

        try (Cursor c = db.rawQuery(sql, new String[]{
                startDate, endDate, String.valueOf(schoolId)
        })) {
            while (c.moveToNext()) {
                IndividualRow r = new IndividualRow();
                r.student = safe(c.getString(0));
                r.sessions = c.getInt(1);
                r.total = c.getDouble(2);
                rows.add(r);
            }
        }

        return rows;
    }

    private Finance finance(int schoolId) {
        Finance f = new Finance();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String groupSql =
                "SELECT COALESCE(SUM(s.present_count*s.price_per_student),0) " +
                "FROM group_sessions s " +
                "JOIN groups_table g ON g.id=s.group_id " +
                "WHERE g.school_id=? AND s.session_date BETWEEN ? AND ?";

        String individualSql =
                "SELECT COALESCE(SUM(s.amount),0) " +
                "FROM individual_sessions s " +
                "JOIN students st ON st.id=s.student_id " +
                "WHERE st.school_id=? AND s.session_date BETWEEN ? AND ?";

        try (Cursor c = db.rawQuery(groupSql, new String[]{
                String.valueOf(schoolId), startDate, endDate
        })) {
            if (c.moveToFirst()) f.group = c.getDouble(0);
        }

        try (Cursor c = db.rawQuery(individualSql, new String[]{
                String.valueOf(schoolId), startDate, endDate
        })) {
            if (c.moveToFirst()) f.individual = c.getDouble(0);
        }

        return f;
    }

    private TextPaint paint(int size, int color, boolean bold) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(bold
                ? Typeface.create("sans-serif", Typeface.BOLD)
                : Typeface.create("sans-serif", Typeface.NORMAL));
        return p;
    }

    private void drawText(String value, float x, float top,
                          int width, int size, int color,
                          boolean bold, Layout.Alignment alignment) {

        String text = safe(value);
        TextPaint p = paint(size, color, bold);

        StaticLayout layout = StaticLayout.Builder
                .obtain(text, 0, text.length(), p, Math.max(1, width))
                .setAlignment(alignment)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build();

        canvas.save();
        canvas.translate(x, top);
        layout.draw(canvas);
        canvas.restore();
    }

    private void startPage(float scale) {
        pageNumber++;

        PdfDocument.PageInfo info =
                new PdfDocument.PageInfo.Builder(W, H, pageNumber).create();

        page = pdf.startPage(info);
        canvas = page.getCanvas();
        canvas.drawColor(WHITE);

        float top = 22;

        if (header != null) {
            float ratio = (float) header.getHeight() / header.getWidth();
            float imageHeight = W * ratio;

            RectF dst = new RectF(0, top, W, top + imageHeight);

            canvas.drawBitmap(header, null, dst,
                    new Paint(Paint.ANTI_ALIAS_FLAG));

            top += imageHeight + 15;
        }

        y = Math.max(top, 190);

        contentScale = scale;

        // تصغير محتوى التقرير فقط مع إبقاء الشعار بحجمه
        canvas.save();
        canvas.scale(contentScale, contentScale, W / 2f, y);

        drawText("المؤسسة: " + currentSchool.name,
                M, y, CW, 22, NAVY, true,
                Layout.Alignment.ALIGN_NORMAL);

        y += 31;

        drawText("الفترة: " + startDate + "  إلى  " + endDate,
                M, y, CW, 18, MUTED, false,
                Layout.Alignment.ALIGN_NORMAL);

        y += 40;
    }

    private void finishPage() {
        if (page != null) {
            canvas.restore();

            canvas.drawText("USTADHPRO",
                    W / 2f - 35, H - 17,
                    paint(12, NAVY, true));

            pdf.finishPage(page);
            page = null;
            canvas = null;
        }
    }

    private void ensureSpace(float height) {
        // لا يتم إنشاء صفحات إضافية.
        // يتم احتواء المحتوى بالتصغير التلقائي.
    }

    private void sectionTitle(String title) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(NAVY);

        canvas.drawRoundRect(
                new RectF(M, y, W - M, y + 39),
                8, 8, p
        );

        drawText(title, M + 5, y + 7, CW - 10,
                20, WHITE, true,
                Layout.Alignment.ALIGN_CENTER);

        y += 48;
    }

    private void drawCell(String value, float x, float top,
                          int width, int height, boolean headerCell) {

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(headerCell ? BG : WHITE);

        canvas.drawRect(x, top, x + width, top + height, bg);

        Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setColor(Color.rgb(232, 236, 243));
        line.setStrokeWidth(0.8f);

        canvas.drawLine(x, top + height, x + width,
                top + height, line);

        drawText(value, x + 3, top + 7, width - 6,
                headerCell ? 16 : 17,
                headerCell ? NAVY : INK,
                headerCell, Layout.Alignment.ALIGN_CENTER);
    }

    private void drawTable(String[] headers,
                           int[] widths,
                           List<String[]> rows) {

        int totalWidth = 0;
        for (int width : widths) totalWidth += width;

        int right = (W + totalWidth) / 2;

        drawTableRow(headers, widths, right, true);

        for (String[] row : rows) {
            drawTableRow(row, widths, right, false);
        }

        y += 12;
    }

    private void drawTableRow(String[] values,
                              int[] widths, int right,
                              boolean headerRow) {

        int height = headerRow ? 42 : 38;
        int x = right;

        for (int i = 0; i < widths.length; i++) {
            int cellWidth = widths[i];
            x -= cellWidth;

            String value = i < values.length ? values[i] : "";

            drawCell(value, x, y, cellWidth,
                    height, headerRow);
        }

        y += height;
    }

    private List<String[]> groupTableData(List<GroupRow> rows) {
        List<String[]> data = new ArrayList<>();

        for (GroupRow r : rows) {
            data.add(new String[]{
                    r.level,
                    r.group,
                    String.valueOf(r.sessions),
                    String.valueOf(r.present),
                    amount(r.price),
                    amount(r.total)
            });
        }

        if (data.isEmpty()) {
            data.add(new String[]{
                    "لا توجد بيانات", "", "0", "0",
                    amount(0), amount(0)
            });
        }

        return data;
    }

    private List<String[]> individualTableData(
            List<IndividualRow> rows) {

        List<String[]> data = new ArrayList<>();

        for (IndividualRow r : rows) {
            data.add(new String[]{
                    r.student,
                    String.valueOf(r.sessions),
                    amount(r.total)
            });
        }

        if (data.isEmpty()) {
            data.add(new String[]{
                    "لا توجد بيانات", "0", amount(0)
            });
        }

        return data;
    }

    private void drawFinancial(Finance f) {
        sectionTitle("الحصيلة المالية");

        drawFinanceCard("حصيلة الحصص الجماعية",
                f.group, false);

        drawFinanceCard("حصيلة الحصص الفردية",
                f.individual, false);

        drawFinanceCard("مجموع مداخيل المدرسة",
                f.total(), true);
    }

    private void drawFinanceCard(String title,
                                 double value, boolean total) {

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(total ? NAVY : BG);

        canvas.drawRoundRect(
                new RectF(M, y, W - M, y + 72),
                9, 9, bg
        );

        drawText(title, M + 8, y + 8, CW - 16,
                17, total ? WHITE : NAVY, true,
                Layout.Alignment.ALIGN_CENTER);

        drawText(amount(value), M + 8, y + 37, CW - 16,
                23, total ? GOLD : INK, true,
                Layout.Alignment.ALIGN_CENTER);

        y += 80;
    }

    private float calculateScale(int groupCount, int individualCount) {
        int g = Math.max(1, groupCount);
        int i = Math.max(1, individualCount);

        // تقدير ارتفاع التقرير بعد تكبير الخطوط
        float needed = 570 + (g + i) * 38f;
        float available = BOTTOM - 190f;

        return Math.min(1f, available / needed);
    }

    private void drawReport(School school) {
        currentSchool = school;

        List<GroupRow> groups = groupRows(school.id);
        List<IndividualRow> individuals = individualRows(school.id);
        Finance f = finance(school.id);

        float scale = calculateScale(
                groups.size(), individuals.size());

        startPage(scale);

        sectionTitle("الحصص الجماعية");

        drawTable(
                new String[]{
                        "المستوى", "الفوج", "الحصص",
                        "الحضور", "سعر الحصة", "الإجمالي"
                },
                new int[]{85, 105, 55, 65, 105, 124},
                groupTableData(groups)
        );

        sectionTitle("الحصص الفردية");

        drawTable(
                new String[]{"التلميذ", "عدد الحصص", "الإجمالي"},
                new int[]{245, 130, 164},
                individualTableData(individuals)
        );

        drawFinancial(f);

        finishPage();
    }

    private void exportOne(School school) {
        try {
            initPdf();
            drawReport(school);
            savePdf(safeName(school.name) + "_Report.pdf");
        } catch (Exception e) {
            closePdf();
            showError();
        }
    }

    private void exportAll() {
        List<School> schools = getSchools();

        if (schools.isEmpty()) {
            Toast.makeText(context,
                    "لا توجد مؤسسات للتصدير",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            initPdf();

            for (School school : schools) {
                drawReport(school);
            }

            savePdf("UstadhPro_All_Schools.pdf");

        } catch (Exception e) {
            closePdf();
            showError();
        }
    }

    private void initPdf() {
        pdf = new PdfDocument();
        page = null;
        pageNumber = 0;

        try {
            header = BitmapFactory.decodeResource(
                    context.getResources(),
                    R.drawable.ustadhpro_report_header
            );
        } catch (Exception ignored) {
            header = null;
        }
    }

    private String safeName(String name) {
        return safe(name)
                .replaceAll("[\\\\/:*?\"<>|]", "_")
                .replace(" ", "_");
    }

    private void savePdf(String fileName) {
        Uri uri = null;

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                ContentValues values = new ContentValues();
                values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
                values.put(MediaStore.MediaColumns.MIME_TYPE,
                        "application/pdf");
                values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS);

                uri = context.getContentResolver().insert(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        values
                );

                if (uri == null) {
                    throw new IOException("تعذر إنشاء ملف PDF");
                }

               try (OutputStream out =
                             context.getContentResolver().openOutputStream(uri)) {

                    if (out == null) {
                        throw new IOException("تعذر فتح الملف");
                    }

                    pdf.writeTo(out);
                }

            } else {

                File directory = context.getExternalFilesDir(
                        Environment.DIRECTORY_DOWNLOADS);

                if (directory == null) {
                    throw new IOException("مجلد الحفظ غير متاح");
                }

                if (!directory.exists() && !directory.mkdirs()) {
                    throw new IOException("تعذر إنشاء مجلد الحفظ");
                }

                File file = new File(directory, fileName);

                try (OutputStream out = new FileOutputStream(file)) {
                    pdf.writeTo(out);
                }
            }

            closePdf();

            Toast.makeText(context,
                    "تم إنشاء تقرير PDF بنجاح",
                    Toast.LENGTH_LONG).show();

            if (uri != null) {
                sharePdf(uri);
            }

        } catch (Exception e) {
            closePdf();
            showError();
        }
    }

    private void sharePdf(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(Intent.createChooser(
                    intent, "مشاركة تقرير PDF"));

        } catch (Exception ignored) {
            Toast.makeText(context,
                    "تم حفظ التقرير في مجلد التنزيلات",
                    Toast.LENGTH_LONG).show();
        }
    }

    private void closePdf() {
        if (page != null) {
            try {
                pdf.finishPage(page);
            } catch (Exception ignored) {
            }
            page = null;
        }

        if (pdf != null) {
            try {
                pdf.close();
            } catch (Exception ignored) {
            }
            pdf = null;
        }

        if (header != null) {
            header.recycle();
            header = null;
        }

        canvas = null;
    }

    private void showError() {
        Toast.makeText(context,
                "حدث خطأ أثناء إنشاء تقرير PDF",
                Toast.LENGTH_LONG).show();
    }
}
