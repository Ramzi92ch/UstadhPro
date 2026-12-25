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
    private static final int NAVY = Color.rgb(45, 79, 125);
    private static final int BLUE = Color.rgb(91, 139, 190);
    private static final int GOLD = Color.rgb(210, 181, 119);
    private static final int BG = Color.rgb(244, 247, 251);
    private static final int INK = Color.rgb(42, 53, 70);
    private static final int MUTED = Color.rgb(125, 137, 153);
    private static final int WHITE = Color.WHITE;

    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private String startDate, endDate;
    private int exportType;
    private int pageNo = 0;
    private PdfDocument pdf;
    private Canvas canvas;
    private Bitmap header;
    private float y;

    private Typeface titleFont, bodyFont;
    private static final float BOTTOM = 815;

    public ExportHelper(Context context) {
        this.context = context;
        dbHelper = new DatabaseHelper(context);

        DecimalFormatSymbols symbols =
                new DecimalFormatSymbols(Locale.US);
        symbols.setGroupingSeparator(',');
        symbols.setDecimalSeparator('.');

        money = new DecimalFormat("#,##0.00", symbols);
    }

    private void msg(String text) {
        Toast.makeText(context, text, Toast.LENGTH_LONG).show();
    }

    public void showPdfExportDialog() {
        new AlertDialog.Builder(context)
                .setTitle("تصدير التقارير")
                .setItems(new String[]{
                        "تصدير تقرير مؤسسة واحدة",
                        "تصدير جميع المؤسسات في ملف واحد"
                }, (d, which) -> {
                    exportType = which;
                    Calendar c = Calendar.getInstance();
                    startDate = endDate = dateFormat.format(c.getTime());
                    chooseDate();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void chooseDate() {
        new AlertDialog.Builder(context)
                .setTitle("فترة التقرير")
                .setItems(new String[]{
                        "تغيير تاريخ البداية: " + startDate,
                        "تغيير تاريخ النهاية: " + endDate
                }, (d, which) -> pickDate(which == 0))
                .setPositiveButton("متابعة", (d, w) -> {
                    if (startDate.compareTo(endDate) > 0) {
                        msg("تاريخ البداية يجب أن يسبق تاريخ النهاية");
                        chooseDate();
                    } else if (exportType == 0) {
                        chooseSchool();
                    } else {
                        exportAll();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void pickDate(boolean start) {
        Calendar c = Calendar.getInstance();
        try {
            Date date = dateFormat.parse(start ? startDate : endDate);
            if (date != null) c.setTime(date);
        } catch (Exception ignored) {}

        new DatePickerDialog(context, (v, year, month, day) -> {
            c.set(year, month, day);
            String value = dateFormat.format(c.getTime());
            if (start) startDate = value;
            else endDate = value;
            chooseDate();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH),
                c.get(Calendar.DAY_OF_MONTH)).show();
    }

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
        double groupDue, individualDue, groupPaid, individualPaid;
        double due, paid, remaining;
    }

    private String safe(String s) {
        return s == null || s.trim().isEmpty() ? "—" : s.trim();
    }

    private String amount(double n) {
        return money.format(n);
    }

    private List<School> schools() {
        List<School> list = new ArrayList<>();
        Cursor c = null;
        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id,name FROM schools ORDER BY name", null);
            while (c.moveToNext())
                list.add(new School(c.getLong(0), safe(c.getString(1))));
        } catch (Exception e) {
            msg("تعذرت قراءة المؤسسات: " + e.getMessage());
        } finally {
            if (c != null) c.close();
        }
        return list;
    }

    private void chooseSchool() {
        List<School> list = schools();
        if (list.isEmpty()) {
            msg("لا توجد مؤسسات مسجلة");
            return;
        }

        String[] names = new String[list.size()];
        for (int i = 0; i < list.size(); i++)
            names[i] = list.get(i).name;

        new AlertDialog.Builder(context)
                .setTitle("اختر المؤسسة")
                .setItems(names, (d, which) ->
                        exportOne(list.get(which).id))
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private SchoolInfo schoolInfo(long id) {
        Cursor c = null;
        try {
            c = dbHelper.getReadableDatabase().rawQuery(
                    "SELECT id,name,address,phone FROM schools WHERE id=?",
                    new String[]{String.valueOf(id)});
            if (c.moveToFirst()) {
                SchoolInfo s = new SchoolInfo();
                s.id = c.getLong(0);
                s.name = safe(c.getString(1));
                s.address = safe(c.getString(2));
                s.phone = safe(c.getString(3));
                return s;
            }
        } catch (Exception e) {
            msg("تعذرت قراءة المؤسسة: " + e.getMessage());
        } finally {
            if (c != null) c.close();
        }
        return null;
    }

    private List<GroupRow> groupRows(long schoolId) {
        List<GroupRow> rows = new ArrayList<>();
        String sql =
                "SELECT g.level,g.group_name,COUNT(gs.id)," +
                "COALESCE(SUM(gs.present_count),0)," +
                "COALESCE(SUM(gs.present_count*gs.price_per_student),0)," +
                "CASE WHEN COALESCE(SUM(gs.present_count),0)>0 " +
                "THEN COALESCE(SUM(gs.present_count*gs.price_per_student),0)" +
                "/SUM(gs.present_count) ELSE 0 END " +
                "FROM groups_table g LEFT JOIN group_sessions gs " +
                "ON gs.group_id=g.id AND gs.session_date BETWEEN ? AND ? " +
                "WHERE g.school_id=? GROUP BY g.id,g.level,g.group_name " +
                "ORDER BY g.level,g.group_name";

        Cursor c = null;
        try {
            c = dbHelper.getReadableDatabase().rawQuery(sql,
                    new String[]{startDate, endDate, String.valueOf(schoolId)});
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
        } catch (Exception e) {
            msg("خطأ في قراءة الأفواج: " + e.getMessage());
        } finally {
            if (c != null) c.close();
        }
        return rows;
    }

    private List<IndividualRow> individualRows(long schoolId) {
        List<IndividualRow> rows = new ArrayList<>();
        String sql =
                "SELECT s.name,COUNT(i.id),COALESCE(AVG(i.amount),0)," +
                "COALESCE(SUM(i.amount),0) FROM students s " +
                "LEFT JOIN individual_sessions i ON i.student_id=s.id " +
                "AND i.session_date BETWEEN ? AND ? " +
                "WHERE s.school_id=? GROUP BY s.id,s.name ORDER BY s.name";

        Cursor c = null;
        try {
            c = dbHelper.getReadableDatabase().rawQuery(sql,
                    new String[]{startDate, endDate, String.valueOf(schoolId)});
            while (c.moveToNext()) {
                IndividualRow r = new IndividualRow();
                r.name = safe(c.getString(0));
                r.sessions = c.getInt(1);
                r.average = c.getDouble(2);
                r.revenue = c.getDouble(3);
                rows.add(r);
            }
        } catch (Exception e) {
            msg("خطأ في قراءة الحصص الفردية: " + e.getMessage());
        } finally {
            if (c != null) c.close();
        }
        return rows;
    }

    private double scalar(String sql, String[] args) {
        Cursor c = null;
        try {
            c = dbHelper.getReadableDatabase().rawQuery(sql, args);
            return c.moveToFirst() ? c.getDouble(0) : 0;
        } catch (Exception e) {
            msg("خطأ في الحساب المالي: " + e.getMessage());
            return 0;
        } finally {
            if (c != null) c.close();
        }
    }

    private Finance finance(long id) {
        Finance f = new Finance();
        String school = String.valueOf(id);

        f.groupDue = scalar(
                "SELECT COALESCE(SUM(gs.present_count*gs.price_per_student),0) " +
                "FROM group_sessions gs INNER JOIN groups_table g " +
                "ON g.id=gs.group_id WHERE g.school_id=? " +
                "AND gs.session_date BETWEEN ? AND ?",
                new String[]{school, startDate, endDate});

        f.individualDue = scalar(
                "SELECT COALESCE(SUM(i.amount),0) FROM individual_sessions i " +
                "INNER JOIN students s ON s.id=i.student_id " +
                "WHERE s.school_id=? AND i.session_date BETWEEN ? AND ?",
                new String[]{school, startDate, endDate});

        f.groupPaid = scalar(
                "SELECT COALESCE(SUM(p.amount),0) FROM group_payments p " +
                "INNER JOIN groups_table g ON g.id=p.group_id " +
                "WHERE g.school_id=? AND p.payment_date BETWEEN ? AND ?",
                new String[]{school, startDate, endDate});

        f.individualPaid = scalar(
                "SELECT COALESCE(SUM(p.amount),0) FROM individual_payments p " +
                "INNER JOIN students s ON s.id=p.student_id " +
                "WHERE s.school_id=? AND p.payment_date BETWEEN ? AND ?",
                new String[]{school, startDate, endDate});

        f.due = f.groupDue + f.individualDue;
        f.paid = f.groupPaid + f.individualPaid;
        f.remaining = f.due - f.paid;
        return f;
    }
    
private void initPdf() {
    pdf = new PdfDocument();
    pageNo = 0;

    titleFont = Typeface.create("serif", Typeface.BOLD);
    bodyFont = Typeface.create("sans-serif", Typeface.NORMAL);

    try {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inScaled = false;
        header = BitmapFactory.decodeResource(
                context.getResources(),
                R.drawable.ustadhpro_report_header, o);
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

    if (header != null) {
        float h = W * header.getHeight() / (float) header.getWidth();

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG
                | Paint.FILTER_BITMAP_FLAG);

        canvas.drawBitmap(header, null, new RectF(0, 0, W, h), p);
        y = h + 10;
    } else {
        paintBox(0, 0, W, 95, BG, 0);
        text("USTADHPRO", W / 2f, 40, 23, NAVY, true, true);
        text("الحصيلة الإدارية والمالية",
                W / 2f, 68, 14, BLUE, true, true);
        y = 105;
    }

    text("المؤسسة: " + school.name,
            W - M, y + 15, 11, NAVY, true, false);

    text("الفترة: " + startDate + " إلى " + endDate,
            W - M, y + 32, 8, MUTED, false, false);

    y += 43;

    line(M, y, W - M, y, GOLD, 1.5f);
    y += 9;
}

private void paintBox(float l, float t, float r, float b,
                      int color, float radius) {
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(color);
    canvas.drawRoundRect(new RectF(l, t, r, b), radius, radius, p);
}

private void line(float x1, float y1, float x2, float y2,
                  int color, float width) {
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(color);
    p.setStrokeWidth(width);
    canvas.drawLine(x1, y1, x2, y2, p);
}

private void text(String value, float x, float baseline, float size,
                  int color, boolean bold, boolean centered) {
    if (value == null) return;

    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(color);
    p.setTextSize(size);
    p.setTypeface(bold
            ? Typeface.create("sans-serif-medium", Typeface.NORMAL)
            : bodyFont);

    p.setTextAlign(centered ? Paint.Align.CENTER : Paint.Align.RIGHT);

    drawArabicText(value, x, baseline, p, centered);
}

private void textCenter(String value, float x, float baseline,
                        float size, int color, boolean bold) {
    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    p.setColor(color);
    p.setTextSize(size);
    p.setTypeface(bold
            ? Typeface.create("sans-serif-medium", Typeface.NORMAL)
            : bodyFont);
    p.setTextAlign(Paint.Align.CENTER);

    drawArabicText(value == null ? "—" : value,
            x, baseline, p, true);
}

private void drawArabicText(String value, float x, float baseline,
                            Paint paint, boolean centered) {
    if (value == null || value.isEmpty()) return;

    TextPaint tp = new TextPaint(paint);
    tp.setTextAlign(Paint.Align.LEFT);

    StaticLayout layout = StaticLayout.Builder
            .obtain(value, 0, value.length(), tp,
                    Math.max(1, (int) Math.ceil(paint.measureText(value) + 8)))
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setIncludePad(false)
            .build();

    canvas.save();

    float left = centered
            ? x - layout.getWidth() / 2f
            : x - layout.getWidth();

    canvas.translate(left, baseline - layout.getHeight() + paint.getTextSize() * 0.2f);
    layout.draw(canvas);

    canvas.restore();
}

private void section(String title) {
    paintBox(M, y, W - M, y + 25, BG, 5);
    paintBox(W - M - 4, y + 3, W - M, y + 22, GOLD, 2);

    text(title, W - M - 12, y + 17,
            10, NAVY, true, false);

    y += 30;
}

private void table(String title, String[] headers,
                   List<String[]> rows, float[] widths,
                   float rowHeight) {
    section(title);

    float x = W - M;

    paintBox(M, y, W - M, y + 25, BLUE, 4);

    for (int i = 0; i < headers.length; i++) {
        textCenter(headers[i], x - widths[i] / 2,
                y + 16, 7.5f, WHITE, true);
        x -= widths[i];
    }

    y += 25;

    int totalRows = rows.isEmpty() ? 1 : rows.size();

    for (int r = 0; r < totalRows; r++) {
        String[] values = rows.isEmpty()
                ? new String[]{"لا توجد بيانات"}
                : rows.get(r);

        int bg = r % 2 == 0 ? WHITE : BG;
        paintBox(M, y, W - M, y + rowHeight, bg, 2);

        x = W - M;

        for (int c = 0; c < headers.length; c++) {
            String value = c < values.length
                    ? values[c] : "—";

            textCenter(value, x - widths[c] / 2,
                    y + rowHeight / 2 + 3,
                    Math.min(8, Math.max(5.5f, rowHeight * .34f)),
                    INK, false);

            x -= widths[c];
        }

        y += rowHeight;
        line(M, y, W - M, y, BG, .5f);
    }

    y += 7;
}

private void financial(Finance f) {
    section("الحصيلة المالية");

    String[] labels = {
            "المداخيل الجماعية",
            "المداخيل الفردية",
            "إجمالي المستحقات",
            "المبالغ المحصلة"
    };

    double[] values = {
            f.groupDue, f.individualDue, f.due, f.paid
    };

    float gap = 8;
    float cw = (CW - gap) / 2;
    float h = 42;

    for (int i = 0; i < 4; i++) {
        int row = i / 2;
        int col = i % 2;

        float left = M + col * (cw + gap);
        float top = y + row * (h + 6);

        paintBox(left, top, left + cw, top + h, BG, 6);

        text(labels[i], left + cw / 2, top + 16,
                8, MUTED, true, true);

        text(amount(values[i]) + " دج",
                left + cw / 2, top + 33,
                9, NAVY, true, true);
    }

    y += h * 2 + 18;

    paintBox(M + 55, y, W - M - 55, y + 43, NAVY, 7);

    text("المبلغ المتبقي", W / 2f, y + 16,
            9, GOLD, true, true);

    text(amount(f.remaining) + " دج", W / 2f, y + 34,
            11, WHITE, true, true);

    y += 49;
}

private void drawReport(SchoolInfo school) {
    List<GroupRow> groups = groupRows(school.id);
    List<IndividualRow> individuals = individualRows(school.id);
    Finance f = finance(school.id);

    startPage(school);

    int count = groups.size() + individuals.size();

    float available = BOTTOM - y - 305;

    float rowHeight = count == 0 ? 18 :
            Math.min(20, Math.max(7, available / count));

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

    table("الأفواج والحصص الجماعية",
            new String[]{
                    "المستوى", "الفوج", "الحصص",
                    "الحضور", "سعر الحصة", "المداخيل"
            },
            groupData,
            new float[]{65, 105, 55, 60, 90, 170},
            rowHeight);

    List<String[]> individualData = new ArrayList<>();

    for (IndividualRow r : individuals) {
        individualData.add(new String[]{
                r.name,
                String.valueOf(r.sessions),
                amount(r.average),
                amount(r.revenue)
        });
    }

    table("التلاميذ والحصص الفردية",
            new String[]{
                    "اسم التلميذ", "الحصص",
                    "متوسط سعر الحصة", "المداخيل"
            },
            individualData,
            new float[]{190, 85, 130, 140},
            rowHeight);

    financial(f);

    text("USTADHPRO", W / 2f, H - 12,
            8, MUTED, true, true);

    pdf.finishPage(activePage);
    activePage = null;
}

    
private void exportOne(long id) {
    try {
        SchoolInfo school = getSchool(id);

        if (school == null) {
            Toast.makeText(context,
                    "المؤسسة غير موجودة",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        initPdf();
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
        List<SchoolInfo> schools = getSchools();

        if (schools.isEmpty()) {
            Toast.makeText(context,
                    "لا توجد مؤسسات للتصدير",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        initPdf();

        for (SchoolInfo school : schools) {
            drawReport(school);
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
    if (name == null || name.trim().isEmpty()) {
        return "School";
    }

    return name.replaceAll("[\\\\/:*?\"<>|]", "_")
            .trim();
}

private void savePdf(String fileName) throws Exception {
    if (pdf == null) return;

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
        values.put(MediaStore.Downloads.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS);

        Uri uri = context.getContentResolver().insert(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                values);

        if (uri == null) {
            throw new Exception("تعذر إنشاء الملف");
        }

        try (OutputStream out =
                     context.getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                throw new Exception("تعذر فتح الملف");
            }
            pdf.writeTo(out);
        }

        sharePdf(uri);

    } else {
        File folder = Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS);

        if (!folder.exists() && !folder.mkdirs()) {
            throw new Exception("تعذر إنشاء مجلد Downloads");
        }

        File file = new File(folder, fileName);

        try (OutputStream out = new FileOutputStream(file)) {
            pdf.writeTo(out);
        }

        Uri uri = FileProvider.getUriForFile(
                context,
                context.getPackageName() + ".provider",
                file);

        sharePdf(uri);
    }

    Toast.makeText(context,
            "تم حفظ التقرير في Downloads",
            Toast.LENGTH_LONG).show();
}

private void sharePdf(Uri uri) {
    Intent intent = new Intent(Intent.ACTION_SEND);
    intent.setType("application/pdf");
    intent.putExtra(Intent.EXTRA_STREAM, uri);
    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

    Intent chooser = Intent.createChooser(intent, "مشاركة تقرير PDF");
    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

    context.startActivity(chooser);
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
}
}
