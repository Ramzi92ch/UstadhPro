package com.ustadhpro.app;

import android.app.*;
import android.content.*;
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
import android.text.TextDirectionHeuristics;
import android.text.TextPaint;
import android.widget.*;
import android.widget.Toast;

import java.io.*;
import java.text.*;
import java.util.*;

public class ExportHelper {

    private final Context context;
    private final DatabaseHelper dbHelper;
    private final DecimalFormat money;

    private static final int W = 595, H = 842;
    private static final float M = 25, CW = W - 50;
    private static final int NAVY = Color.rgb(45,79,125);
    private static final int BLUE = Color.rgb(91,139,190);
    private static final int GOLD = Color.rgb(210,181,119);
    private static final int BG = Color.rgb(244,247,251);
    private static final int INK = Color.rgb(42,53,70);
    private static final int MUTED = Color.rgb(125,137,153);
    private static final int WHITE = Color.WHITE;
    private static final float BOTTOM = 815;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private String startDate, endDate;
    private PdfDocument pdf;
    private PdfDocument.Page activePage;
    private Canvas canvas;
    private Bitmap header;
    private float y;
    private int pageNo;

    private static class School {
        long id;
        String name;

        School(long id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    private static class SchoolInfo {
        long id;
        String name, address, phone;
    }

    private static class GroupRow {
        String level, name;
        int sessions, present;
        double price, revenue;
    }

    private static class IndividualRow {
        String name;
        int sessions;
        double average, revenue;
    }

    private static class Finance {
        double groupDue, individualDue;
        double groupPaid, individualPaid;
        double due, paid, remaining;
    }

    public ExportHelper(Context context) {
        this.context = context;
        dbHelper = new DatabaseHelper(context);

        DecimalFormatSymbols symbols =
                new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');
        money = new DecimalFormat("#,##0.00", symbols);
    }

    private String safe(String value) {
        return value == null || value.trim().isEmpty()
                ? "—" : value.trim();
    }

    private String amount(double value) {
        return money.format(value);
    }

    private List<School> schools() {
        List<School> result = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        try (Cursor c = db.rawQuery(
                "SELECT id,name FROM schools ORDER BY name", null)) {
            while (c.moveToNext()) {
                result.add(new School(
                        c.getLong(0), c.getString(1)));
            }
        }
        return result;
    }

    private SchoolInfo schoolInfo(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        SchoolInfo info = new SchoolInfo();

        try (Cursor c = db.rawQuery(
                "SELECT id,name,address,phone FROM schools WHERE id=?",
                new String[]{String.valueOf(id)})) {

            if (c.moveToFirst()) {
                info.id = c.getLong(0);
                info.name = safe(c.getString(1));
                info.address = safe(c.getString(2));
                info.phone = safe(c.getString(3));
            }
        }
        return info;
    }

    public void showPdfExportDialog() {
        String[] options = {
                "تصدير مؤسسة واحدة",
                "تصدير جميع المؤسسات"
        };

        new AlertDialog.Builder(context)
                .setTitle("تصدير تقرير PDF")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) chooseSchool();
                    else chooseDate(0, -1);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void chooseSchool() {
        List<School> list = schools();

        if (list.isEmpty()) {
            Toast.makeText(context, "لا توجد مؤسسات",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++)
            names[i] = list.get(i).name;

        new AlertDialog.Builder(context)
                .setTitle("اختر المؤسسة")
                .setItems(names, (d, which) ->
                        chooseDate(1, list.get(which).id))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void chooseDate(int type, long schoolId) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(35, 20, 35, 10);

        EditText start = new EditText(context);
        start.setHint("تاريخ البداية yyyy-MM-dd");
        start.setSingleLine(true);

        EditText end = new EditText(context);
        end.setHint("تاريخ النهاية yyyy-MM-dd");
        end.setSingleLine(true);

        layout.addView(start);
        layout.addView(end);

        new AlertDialog.Builder(context)
                .setTitle("تحديد فترة التقرير")
                .setView(layout)
                .setPositiveButton("تصدير", (d, w) -> {
                    startDate = start.getText().toString().trim();
                    endDate = end.getText().toString().trim();

                    if (!validDates()) {
                        Toast.makeText(context,
                                "تأكد من صحة التاريخين",
                                Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (type == 0) exportAll();
                    else exportOne(schoolId);
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private boolean validDates() {
        try {
            dateFormat.setLenient(false);
            Date a = dateFormat.parse(startDate);
            Date b = dateFormat.parse(endDate);
            return a != null && b != null && !a.after(b);
        } catch (Exception e) {
            return false;
        }
    }
        private double scalar(String sql, String[] args) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        try (Cursor c = db.rawQuery(sql, args)) {
            return c.moveToFirst() ? c.getDouble(0) : 0;
        }
    }

    private List<GroupRow> groupRows(long id) {
        List<GroupRow> rows = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql =
                "SELECT g.level,g.group_name,COUNT(gs.id)," +
                "COALESCE(SUM(gs.present_count),0)," +
                "COALESCE(SUM(gs.present_count*gs.price_per_student),0)," +
                "CASE WHEN COALESCE(SUM(gs.present_count),0)>0 " +
                "THEN SUM(gs.present_count*gs.price_per_student)/" +
                "SUM(gs.present_count) ELSE 0 END " +
                "FROM groups_table g LEFT JOIN group_sessions gs " +
                "ON gs.group_id=g.id AND gs.session_date BETWEEN ? AND ? " +
                "WHERE g.school_id=? GROUP BY g.id " +
                "ORDER BY g.level,g.group_name";

        try (Cursor c = db.rawQuery(sql, new String[]{
                startDate, endDate, String.valueOf(id)})) {

            while (c.moveToNext()) {
                GroupRow r = new GroupRow();
                r.level = safe(c.getString(0));
                r.name = safe(c.getString(1));
                r.sessions = c.getInt(2);
                r.present = c.getInt(3);
                r.revenue = c.getDouble(4);
                r.price = c.getDouble(5);
                rows.add(r);
            }
        }
        return rows;
    }

    private List<IndividualRow> individualRows(long id) {
        List<IndividualRow> rows = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        String sql =
                "SELECT s.name,COUNT(i.id)," +
                "COALESCE(AVG(i.amount),0)," +
                "COALESCE(SUM(i.amount),0) " +
                "FROM students s LEFT JOIN individual_sessions i " +
                "ON i.student_id=s.id AND i.session_date BETWEEN ? AND ? " +
                "WHERE s.school_id=? GROUP BY s.id ORDER BY s.name";

        try (Cursor c = db.rawQuery(sql, new String[]{
                startDate, endDate, String.valueOf(id)})) {

            while (c.moveToNext()) {
                IndividualRow r = new IndividualRow();
                r.name = safe(c.getString(0));
                r.sessions = c.getInt(1);
                r.average = c.getDouble(2);
                r.revenue = c.getDouble(3);
                rows.add(r);
            }
        }
        return rows;
    }

    private Finance finance(long id) {
        Finance f = new Finance();
        String[] schoolPeriod = {
                String.valueOf(id), startDate, endDate
        };

        f.groupDue = scalar(
                "SELECT COALESCE(SUM(gs.present_count*" +
                "gs.price_per_student),0) " +
                "FROM group_sessions gs INNER JOIN groups_table g " +
                "ON g.id=gs.group_id WHERE g.school_id=? " +
                "AND gs.session_date BETWEEN ? AND ?",
                schoolPeriod);

        f.individualDue = scalar(
                "SELECT COALESCE(SUM(i.amount),0) " +
                "FROM individual_sessions i INNER JOIN students s " +
                "ON s.id=i.student_id WHERE s.school_id=? " +
                "AND i.session_date BETWEEN ? AND ?",
                schoolPeriod);

        f.groupPaid = scalar(
                "SELECT COALESCE(SUM(p.amount),0) " +
                "FROM group_payments p INNER JOIN groups_table g " +
                "ON g.id=p.group_id WHERE g.school_id=? " +
                "AND p.payment_date BETWEEN ? AND ?",
                schoolPeriod);

        f.individualPaid = scalar(
                "SELECT COALESCE(SUM(p.amount),0) " +
                "FROM individual_payments p INNER JOIN students s " +
                "ON s.id=p.student_id WHERE s.school_id=? " +
                "AND p.payment_date BETWEEN ? AND ?",
                schoolPeriod);

        f.due = f.groupDue + f.individualDue;
        f.paid = f.groupPaid + f.individualPaid;
        f.remaining = f.due - f.paid;
        return f;
    }

    private void initPdf() {
        pdf = new PdfDocument();
        pageNo = 0;

        try {
            header = BitmapFactory.decodeResource(
                    context.getResources(),
                    R.drawable.ustadhpro_report_header);
        } catch (Exception ignored) {
            header = null;
        }
    }

    private void startPage(SchoolInfo school) {
        PdfDocument.PageInfo info =
                new PdfDocument.PageInfo.Builder(W, H, ++pageNo).create();

        activePage = pdf.startPage(info);
        canvas = activePage.getCanvas();
        canvas.drawColor(WHITE);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        p.setColor(NAVY);
        canvas.drawRect(0, 0, W, 12, p);

        if (header != null) {
            Rect dst = new Rect(0, 15, W, 170);
            canvas.drawBitmap(header, null, dst, p);
        } else {
            p.setColor(NAVY);
            canvas.drawRect(0, 15, W, 125, p);
            textCenter("USTADHPRO", 27, GOLD, true, 70);
            textCenter("التقرير التعليمي والمالي", 15,
                    WHITE, true, 100);
        }

        y = 185;

        paintBox(M, y, CW, 65, BG, 10);
        text("المؤسسة: " + school.name,
                M + 12, y + 22, 13, NAVY, true);
        text("العنوان: " + school.address,
                M + 12, y + 42, 9, INK, false);
        text("الهاتف: " + school.phone,
                W - M - 12, y + 42, 9, INK, false);

        y += 78;
        textCenter("الفترة: " + startDate + "  إلى  " + endDate,
                10, MUTED, false, y);
        y += 25;
    }

    private void paintBox(float x, float top, float width,
                          float height, int color, float radius) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        canvas.drawRoundRect(x, top, x + width, top + height,
                radius, radius, p);
    }

    private void line(float x1, float y1, float x2, float y2,
                      int color, float stroke) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStrokeWidth(stroke);
        canvas.drawLine(x1, y1, x2, y2, p);
    }

    private void text(String value, float x, float baseline,
                      float size, int color, boolean bold) {
        TextPaint p = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(bold ? Typeface.create(
                "sans-serif", Typeface.BOLD) :
                Typeface.create("sans-serif", Typeface.NORMAL));

        StaticLayout layout = StaticLayout.Builder
                .obtain(value, 0, value.length(), p,
                        Math.max(1, (int) (CW - 10)))
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build();

        canvas.save();
        canvas.translate(x, baseline - size);
        layout.draw(canvas);
        canvas.restore();
    }

    private void textCenter(String value, float size,
                            int color, boolean bold, float baseline) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(Typeface.create(
                "sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        p.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(value, W / 2f, baseline, p);
    }

    private void section(String title) {
        paintBox(M, y, CW, 27, NAVY, 7);
        textCenter(title, 12, WHITE, true, y + 19);
        y += 35;
    }

        private void table(String title, String[] headers,
                       List<String[]> rows, float[] widths) {
        section(title);

        float x = M;
        float h = 25;

        paintBox(M, y, CW, h, BG, 4);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(NAVY);
        p.setTextSize(8);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextAlign(Paint.Align.CENTER);

        for (int i = 0; i < headers.length; i++) {
            canvas.drawText(headers[i],
                    x + widths[i] / 2, y + 16, p);
            x += widths[i];
        }

        y += h;

        if (rows.isEmpty()) {
            rows.add(new String[]{"لا توجد بيانات"});
        }

        for (String[] row : rows) {
            if (y + 20 > BOTTOM) break;

            x = M;
            for (int i = 0; i < headers.length; i++) {
                String value = i < row.length ? row[i] : "—";

                p.setColor(INK);
                p.setTextSize(7);
                p.setTypeface(Typeface.DEFAULT);
                canvas.drawText(value,
                        x + widths[i] / 2, y + 14, p);
                x += widths[i];
            }

            line(M, y + 19, W - M, y + 19, BG, 0.7f);
            y += 21;
        }

        y += 12;
    }

    private void financial(Finance f) {
        section("الحصيلة المالية");

        String[] labels = {
                "مستحق الجماعي", "مستحق الفردي",
                "المبالغ المدفوعة", "المبلغ المتبقي"
        };

        double[] values = {
                f.groupDue, f.individualDue,
                f.paid, f.remaining
        };

        int[] colors = {BLUE, BLUE, NAVY, GOLD};

        float gap = 8;
        float width = (CW - gap * 3) / 4;

        for (int i = 0; i < 4; i++) {
            float x = M + i * (width + gap);

            paintBox(x, y, width, 55, BG, 8);

            textCenter(labels[i], 7, MUTED,
                    true, y + 17);

            textCenter(amount(values[i]), 9,
                    colors[i], true, y + 38);
        }

        y += 70;

        paintBox(M, y, CW, 35, NAVY, 8);
        textCenter("إجمالي المستحق: " + amount(f.due),
                11, WHITE, true, y + 23);

        y += 48;
    }

    private void drawReport(SchoolInfo school) {
        startPage(school);

        List<GroupRow> groups = groupRows(school.id);
        List<IndividualRow> individuals =
                individualRows(school.id);

        List<String[]> groupData = new ArrayList<>();

        for (GroupRow r : groups) {
            groupData.add(new String[]{
                    r.level,
                    r.name,
                    String.valueOf(r.sessions),
                    String.valueOf(r.present),
                    amount(r.price),
                    amount(r.revenue)
            });
        }

        table("الحصص الجماعية",
                new String[]{
                        "المستوى", "الفوج", "الحصص",
                        "الحضور", "سعر الحصة", "الإجمالي"
                },
                groupData,
                new float[]{65,105,55,60,90,170});

        List<String[]> individualData = new ArrayList<>();

        for (IndividualRow r : individuals) {
            individualData.add(new String[]{
                    r.name,
                    String.valueOf(r.sessions),
                    amount(r.average),
                    amount(r.revenue)
            });
        }

        table("الحصص الفردية",
                new String[]{
                        "التلميذ", "الحصص",
                        "متوسط المبلغ", "الإجمالي"
                },
                individualData,
                new float[]{190,85,130,140});

        financial(finance(school.id));

        textCenter("USTADHPRO",
                10, NAVY, true, 805);

        pdf.finishPage(activePage);
        activePage = null;
    }

    private void exportOne(long id) {
        try {
            initPdf();
            SchoolInfo school = schoolInfo(id);

            if (school.name == null) {
                throw new Exception("المؤسسة غير موجودة");
            }

            drawReport(school);
            savePdf("UstadhPro_" + safeName(school.name) + ".pdf");

        } catch (Exception e) {
            Toast.makeText(context,
                    "تعذر إنشاء التقرير: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        } finally {
            closePdf();
        }
    }

    private void exportAll() {
        try {
            List<School> list = schools();

            if (list.isEmpty()) {
                Toast.makeText(context, "لا توجد مؤسسات",
                        Toast.LENGTH_SHORT).show();
                return;
            }

            initPdf();

            for (School s : list) {
                SchoolInfo school = schoolInfo(s.id);
                if (school.name != null) {
                    drawReport(school);
                }
            }

            savePdf("UstadhPro_All_Schools.pdf");

        } catch (Exception e) {
            Toast.makeText(context,
                    "تعذر إنشاء التقرير: " + e.getMessage(),
                    Toast.LENGTH_LONG).show();
        } finally {
            closePdf();
        }
    }

    private String safeName(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    private void savePdf(String fileName) throws Exception {
        Uri uri = null;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, fileName);
            values.put(MediaStore.MediaColumns.MIME_TYPE,
                    "application/pdf");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS);

            uri = context.getContentResolver().insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    values);

            if (uri == null) {
                throw new IOException("تعذر إنشاء ملف PDF");
            }

            try (OutputStream out =
                         context.getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IOException("تعذر حفظ الملف");
                pdf.writeTo(out);
            }

        } else {
            File folder = context.getExternalFilesDir(
                    Environment.DIRECTORY_DOWNLOADS);

            if (folder == null) {
                throw new IOException("مجلد الحفظ غير متاح");
            }

            if (!folder.exists()) folder.mkdirs();

            File file = new File(folder, fileName);

            try (OutputStream out = new FileOutputStream(file)) {
                pdf.writeTo(out);
            }
        }

        Toast.makeText(context,
                "تم حفظ تقرير PDF بنجاح",
                Toast.LENGTH_LONG).show();

        if (uri != null) sharePdf(uri);
    }

    private void sharePdf(Uri uri) {
        try {
            Intent intent = new Intent(Intent.ACTION_SEND);
            intent.setType("application/pdf");
            intent.putExtra(Intent.EXTRA_STREAM, uri);
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(Intent.createChooser(
                    intent, "مشاركة تقرير PDF"));

        } catch (Exception e) {
            Toast.makeText(context,
                    "تم الحفظ، تعذرت المشاركة",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void closePdf() {
        if (activePage != null && pdf != null) {
            try {
                pdf.finishPage(activePage);
            } catch (Exception ignored) {
            }
            activePage = null;
        }

        if (pdf != null) {
            pdf.close();
            pdf = null;
        }

        canvas = null;

        if (header != null) {
            header.recycle();
            header = null;
        }
    }
}

    
