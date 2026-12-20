
package com.ustadhpro.app;

import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.content.ContentValues;

import androidx.appcompat.app.AppCompatActivity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private DatabaseHelper helper;
    private LinearLayout layout;
    private final int blue = Color.rgb(30, 75, 125);

    private int schoolId;
    private int groupId;
    private int studentId;
    private String schoolName;
    private String levelName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        helper = new DatabaseHelper(this);
        showSchools();
    }

    private void prepare(String titleText) {
        ScrollView scroll = new ScrollView(this);
        layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(25, 30, 25, 30);
        layout.setBackgroundColor(Color.rgb(245, 247, 250));
        scroll.addView(layout);

        TextView title = new TextView(this);
        title.setText(titleText);
        title.setTextSize(24);
        title.setTextColor(blue);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 15, 0, 25);
        layout.addView(title);

        setContentView(scroll);
    }

    private void addButton(String text, Runnable action) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(16);
        button.setAllCaps(false);
        button.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(blue));
        button.setTextColor(Color.WHITE);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 7, 0, 7);
        layout.addView(button, params);
        button.setOnClickListener(v -> action.run());
    }

    private void addText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(16);
        view.setTextColor(Color.DKGRAY);
        view.setPadding(8, 10, 8, 10);
        layout.addView(view);
    }

    private EditText field(String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setTextSize(16);
        return edit;
    }

    private void message(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }

    private String today() {
        return new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    private String safe(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

    // ================= المدارس =================

    private void showSchools() {
        prepare("Ustadh Pro");
        addText("الأستاذ شرفاوي رمزي للرياضيات");

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,name FROM schools ORDER BY id", null);

        while (c.moveToNext()) {
            int id = c.getInt(0);
            String name = c.getString(1);

            addButton(name, () -> {
                schoolId = id;
                schoolName = name;
                showLevels();
            });
        }
        c.close();
    }

    // ================= الأقسام =================

    private void showLevels() {
        prepare(schoolName);

        addButton("ثانية متوسط", () -> {
            levelName = "ثانية متوسط";
            showGroups();
        });

        addButton("ثالثة متوسط", () -> {
            levelName = "ثالثة متوسط";
            showGroups();
        });

        addButton("رابعة متوسط", () -> {
            levelName = "رابعة متوسط";
            showGroups();
        });

        addButton("الحصص الفردية", this::showIndividualStudents);
        addButton("العودة إلى المدارس", this::showSchools);
    }

    // ================= الأفواج الجماعية =================

    private void showGroups() {
        prepare(schoolName + " - " + levelName);
        addButton("＋ إنشاء فوج جديد", this::createGroup);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id",
                new String[]{String.valueOf(schoolId), levelName});

        boolean empty = c.getCount() == 0;

        while (c.moveToNext()) {
            int id = c.getInt(0);
            String name = c.getString(1);

            addButton(name, () -> {
                groupId = id;
                showGroupDetails();
            });
        }
        c.close();

        if (empty) addText("لا توجد أفواج بعد.");

        addButton("العودة", this::showLevels);
    }

    private void createGroup() {
        EditText input = field("اسم الفوج");

        new AlertDialog.Builder(this)
                .setTitle("إنشاء فوج جديد")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        message("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", levelName);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase().insert(
                            "groups_table", null, values);

                    if (result != -1) showGroups();
                    else message("تعذر إنشاء الفوج");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String getGroupName() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT group_name FROM groups_table WHERE id=?",
                new String[]{String.valueOf(groupId)});

        String name = "الفوج";
        if (c.moveToFirst()) name = c.getString(0);
        c.close();
        return name;
    }

    private void showGroupDetails() {
        prepare(getGroupName());

        addButton("＋ تسجيل حصة جديدة", this::addGroupSession);
        addButton("إدارة تلاميذ الفوج", this::showGroupStudents);
        addText("سجل الحصص:");

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,session_date,start_time,end_time," +
                "present_count,price_per_student,notes " +
                "FROM group_sessions WHERE group_id=? ORDER BY id DESC",
                new String[]{String.valueOf(groupId)});

        double total = 0;

        while (c.moveToNext()) {
            int session = c.getInt(0);
            String date = c.getString(1);
            String start = c.getString(2);
            String end = c.getString(3);
            int count = c.getInt(4);
            double price = c.getDouble(5);
            String notes = c.getString(6);

            double income = count * price;
            total += income;

            addText("التاريخ: " + date +
                    "\nالوقت: " + safe(start) + " - " + safe(end) +
                    "\nالحاضرون: " + count +
                    "\nسعر التلميذ: " + price +
                    "\nمداخيل الحصة: " + income + " دج" +
                    "\nملاحظات: " + safe(notes));

            addButton("تسجيل حضور وغياب هذه الحصة",
                    () -> recordAttendance(session));

            addButton("حذف هذه الحصة",
                    () -> confirmDeleteSession(session));
        }
        c.close();

        addText("------------------------");
        addText("مجموع مداخيل الفوج: " + total + " دج");
        addButton("العودة إلى الأفواج", this::showGroups);
    }

    private void addGroupSession() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);

        EditText date = field("التاريخ yyyy-MM-dd");
        date.setText(today());

        EditText start = field("وقت البداية مثال 08:00");
        EditText end = field("وقت النهاية مثال 09:30");
        EditText count = field("عدد الحاضرين");
        count.setInputType(2);

        EditText price = field("سعر التلميذ");
        price.setInputType(8194);

        EditText notes = field("ملاحظات اختيارية");

        form.addView(date);
        form.addView(start);
        form.addView(end);
        form.addView(count);
        form.addView(price);
        form.addView(notes);

        new AlertDialog.Builder(this)
                .setTitle("تسجيل حصة جماعية")
                .setView(form)
                .setPositiveButton("حفظ الحصة", (d, w) -> {
                    try {
                        String day = date.getText().toString().trim();
                        int present = Integer.parseInt(
                                count.getText().toString().trim());
                        double amount = Double.parseDouble(
                                price.getText().toString().trim());

                        if (day.isEmpty() || present < 0 || amount < 0) {
                            message("تحقق من البيانات");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("session_date", day);
                        values.put("start_time",
                                start.getText().toString().trim());
                        values.put("end_time",
                                end.getText().toString().trim());
                        values.put("present_count", present);
                        values.put("price_per_student", amount);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase().insert(
                                "group_sessions", null, values);

                        if (result != -1) showGroupDetails();
                        else message("تعذر حفظ الحصة");

                    } catch (Exception e) {
                        message("أدخل العدد والسعر بشكل صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ================= تلاميذ الأفواج =================

    private void showGroupStudents() {
        prepare("تلاميذ " + getGroupName());
        addButton("＋ إضافة تلميذ جديد", this::addGroupStudent);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.id,s.name FROM students s " +
                "INNER JOIN group_students gs ON s.id=gs.student_id " +
                "WHERE gs.group_id=? ORDER BY s.name",
                new String[]{String.valueOf(groupId)});

        boolean empty = c.getCount() == 0;

        while (c.moveToNext()) {
            int id = c.getInt(0);
            String name = c.getString(1);

            addText("التلميذ: " + name);
            addButton("إزالة من هذا الفوج",
                    () -> removeGroupStudent(id));
        }
        c.close();

        if (empty) addText("لم تتم إضافة تلاميذ لهذا الفوج بعد.");

        addText("الأسماء لمتابعة الانضباط فقط ولا تؤثر على الحساب المالي.");
        addButton("العودة إلى الفوج", this::showGroupDetails);
    }

    private void addGroupStudent() {
        EditText input = field("الاسم الكامل للتلميذ");

        new AlertDialog.Builder(this)
                .setTitle("إضافة تلميذ")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        message("أدخل اسم التلميذ");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.beginTransaction();

                    try {
                        ContentValues student = new ContentValues();
                        student.put("school_id", schoolId);
                        student.put("name", name);

                        long sid = db.insert("students", null, student);
                        if (sid == -1) throw new Exception();

                        ContentValues link = new ContentValues();
                        link.put("group_id", groupId);
                        link.put("student_id", sid);

                        long linked = db.insert("group_students", null, link);
                        if (linked == -1) throw new Exception();

                        db.setTransactionSuccessful();
                        showGroupStudents();

                    } catch (Exception e) {
                        message("تعذرت إضافة التلميذ");
                    } finally {
                        db.endTransaction();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void removeGroupStudent(int id) {
        new AlertDialog.Builder(this)
                .setTitle("إزالة التلميذ")
                .setMessage("هل تريد إزالة التلميذ من هذا الفوج؟")
                .setPositiveButton("إزالة", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "group_students",
                            "group_id=? AND student_id=?",
                            new String[]{
                                    String.valueOf(groupId), String.valueOf(id)
                            });
                    showGroupStudents();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ================= الحضور والغياب =================

    private void recordAttendance(int sessionId) {
        ArrayList<Integer> ids = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.id,s.name FROM students s " +
                "INNER JOIN group_students gs ON s.id=gs.student_id " +
                "WHERE gs.group_id=? ORDER BY s.name",
                new String[]{String.valueOf(groupId)});

        while (c.moveToNext()) {
            ids.add(c.getInt(0));
            names.add(c.getString(1));
        }
        c.close();

        if (names.isEmpty()) {
            message("أضف التلاميذ إلى الفوج أولاً");
            return;
        }

        boolean[] checked = new boolean[ids.size()];

        Cursor a = helper.getReadableDatabase().rawQuery(
                "SELECT student_id,status FROM group_attendance WHERE session_id=?",
                new String[]{String.valueOf(sessionId)});

        while (a.moveToNext()) {
            int index = ids.indexOf(a.getInt(0));
            if (index >= 0) {
                checked[index] = "حاضر".equals(a.getString(1));
            }
        }
        a.close();

        String[] items = names.toArray(new String[0]);

        new AlertDialog.Builder(this)
                .setTitle("حدد التلاميذ الحاضرين")
                .setMultiChoiceItems(items, checked,
                        (dialog, which, selected) -> checked[which] = selected)
                .setPositiveButton("حفظ الحضور", (dialog, which) -> {
                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.beginTransaction();

                    try {
                        for (int i = 0; i < ids.size(); i++) {
                            ContentValues values = new ContentValues();
                            values.put("session_id", sessionId);
                            values.put("student_id", ids.get(i));
                            values.put("status",
                                    checked[i] ? "حاضر" : "غائب");

                            db.insertWithOnConflict(
                                    "group_attendance", null, values,
                                    SQLiteDatabase.CONFLICT_REPLACE);
                        }

                        db.setTransactionSuccessful();
                        message("تم حفظ الحضور والغياب");

                    } catch (Exception e) {
                        message("تعذر حفظ سجل الحضور");
                    } finally {
                        db.endTransaction();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDeleteSession(int id) {
        new AlertDialog.Builder(this)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة؟")
                .setPositiveButton("حذف", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "group_sessions", "id=?",
                            new String[]{String.valueOf(id)});
                    showGroupDetails();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ================= الحصص الفردية =================

    private void showIndividualStudents() {
        prepare("الحصص الفردية - " + schoolName);

        addButton("＋ إضافة تلميذ جديد", this::addIndividualStudent);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,name FROM students WHERE school_id=? " +
                "AND id NOT IN (SELECT student_id FROM group_students) " +
                "ORDER BY name",
                new String[]{String.valueOf(schoolId)});

        boolean empty = c.getCount() == 0;

        while (c.moveToNext()) {
            int id = c.getInt(0);
            String name = c.getString(1);

            addButton(name, () -> {
                studentId = id;
                showIndividualDetails();
            });
        }
        c.close();

        if (empty) addText("لا يوجد تلاميذ مسجلون للحصص الفردية بعد.");

        addButton("العودة", this::showLevels);
    }

    private void addIndividualStudent() {
        EditText input = field("الاسم الكامل للتلميذ");

        new AlertDialog.Builder(this)
                .setTitle("إضافة تلميذ للحصص الفردية")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        message("أدخل اسم التلميذ");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("name", name);

                    long result = helper.getWritableDatabase().insert(
                            "students", null, values);

                    if (result != -1) showIndividualStudents();
                    else message("تعذرت إضافة التلميذ");
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String getStudentName() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT name FROM students WHERE id=?",
                new String[]{String.valueOf(studentId)});

        String name = "التلميذ";
        if (c.moveToFirst()) name = c.getString(0);
        c.close();
        return name;
    }

    private double getStudentTotal(String table) {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM " + table +
                " WHERE student_id=?",
             
