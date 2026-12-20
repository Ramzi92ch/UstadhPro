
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
    private int blue = Color.rgb(30, 75, 125);
    private int schoolId;
    private int groupId;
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

    private void showMessage(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private EditText field(String hint) {
        EditText edit = new EditText(this);
        edit.setHint(hint);
        edit.setTextSize(16);
        return edit;
    }

    private String safe(String value) {
        return value == null || value.isEmpty() ? "-" : value;
    }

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

        addButton("الحصص الفردية",
                () -> showMessage("سيتم تفعيل الحصص الفردية لاحقاً"));

        addButton("العودة إلى المدارس", this::showSchools);
    }

    private void showGroups() {
        prepare(schoolName + " - " + levelName);

        addButton("＋ إنشاء فوج جديد", this::createGroup);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,group_name FROM groups_table " +
                "WHERE school_id=? AND level=? ORDER BY id",
                new String[]{
                        String.valueOf(schoolId), levelName
                });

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

        if (empty) {
            addText("لا توجد أفواج بعد. أنشئ فوجاً جديداً.");
        }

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
                        showMessage("أدخل اسم الفوج");
                        return;
                    }

                    ContentValues values = new ContentValues();
                    values.put("school_id", schoolId);
                    values.put("level", levelName);
                    values.put("group_name", name);

                    long result = helper.getWritableDatabase()
                            .insert("groups_table", null, values);

                    if (result != -1) {
                        showGroups();
                    } else {
                        showMessage("تعذر إنشاء الفوج");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String getGroupName() {
        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT group_name FROM groups_table WHERE id=?",
                new String[]{String.valueOf(groupId)});

        String name = "الفوج";

        if (c.moveToFirst()) {
            name = c.getString(0);
        }

        c.close();
        return name;
    }

    private void showGroupDetails() {
        prepare(getGroupName());

        addButton("＋ تسجيل حصة جديدة", this::addSession);
        addButton("إدارة تلاميذ الفوج", this::showStudents);

        addText("سجل الحصص:");

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id,session_date,start_time,end_time," +
                "present_count,price_per_student,notes " +
                "FROM group_sessions WHERE group_id=? ORDER BY id DESC",
                new String[]{String.valueOf(groupId)});

        double total = 0;

        while (c.moveToNext()) {
            int sessionId = c.getInt(0);
            String date = c.getString(1);
            String start = c.getString(2);
            String end = c.getString(3);
            int count = c.getInt(4);
            double price = c.getDouble(5);
            String notes = c.getString(6);

            double income = count * price;
            total += income;

            addText(
                    "التاريخ: " + date +
                    "\nالوقت: " + safe(start) + " - " + safe(end) +
                    "\nعدد الحاضرين: " + count +
                    "\nسعر التلميذ: " + price +
                    "\nمداخيل الحصة: " + income +
                    "\nملاحظات: " + safe(notes)
            );

            addButton("تسجيل حضور وغياب هذه الحصة",
                    () -> recordAttendance(sessionId));

            addButton("حذف هذه الحصة",
                    () -> confirmDelete(sessionId));
        }

        c.close();

        addText("------------------------");
        addText("مجموع مداخيل الفوج: " + total);

        addButton("العودة إلى الأفواج", this::showGroups);
    }

    private void addSession() {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(15, 5, 15, 5);

        EditText date = field("التاريخ");
        date.setText(new SimpleDateFormat(
                "yyyy-MM-dd", Locale.getDefault()).format(new Date()));

        EditText start = field("وقت البداية مثال: 08:00");
        EditText end = field("وقت النهاية مثال: 09:30");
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
                .setPositiveButton("حفظ الحصة", (dialog, which) -> {
                    try {
                        String sessionDate =
                                date.getText().toString().trim();

                        int present = Integer.parseInt(
                                count.getText().toString().trim());

                        double studentPrice = Double.parseDouble(
                                price.getText().toString().trim());

                        if (sessionDate.isEmpty() ||
                                present < 0 || studentPrice < 0) {
                            showMessage("تحقق من البيانات");
                            return;
                        }

                        ContentValues values = new ContentValues();
                        values.put("group_id", groupId);
                        values.put("session_date", sessionDate);
                        values.put("start_time",
                                start.getText().toString().trim());
                        values.put("end_time",
                                end.getText().toString().trim());
                        values.put("present_count", present);
                        values.put("price_per_student", studentPrice);
                        values.put("notes",
                                notes.getText().toString().trim());

                        long result = helper.getWritableDatabase()
                                .insert("group_sessions", null, values);

                        if (result != -1) {
                            showGroupDetails();
                        } else {
                            showMessage("تعذر حفظ الحصة");
                        }

                    } catch (Exception e) {
                        showMessage("أدخل العدد والسعر بشكل صحيح");
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showStudents() {
        prepare("تلاميذ " + getGroupName());

        addButton("＋ إضافة تلميذ جديد", this::addStudent);

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.id,s.name FROM students s " +
                "INNER JOIN group_students gs ON s.id=gs.student_id " +
                "WHERE gs.group_id=? ORDER BY s.name",
                new String[]{String.valueOf(groupId)});

        boolean empty = c.getCount() == 0;

        while (c.moveToNext()) {
            int studentId = c.getInt(0);
            String studentName = c.getString(1);

            addText("التلميذ: " + studentName);

            addButton("إزالة من هذا الفوج",
                    () -> removeStudent(studentId));
        }

        c.close();

        if (empty) {
            addText("لم تتم إضافة تلاميذ لهذا الفوج بعد.");
        }

        addText("ملاحظة: تسجيل الأسماء لمتابعة الانضباط فقط، ولا يغيّر الحساب المالي.");

        addButton("العودة إلى الفوج", this::showGroupDetails);
    }

    private void addStudent() {
        EditText input = field("الاسم الكامل للتلميذ");

        new AlertDialog.Builder(this)
                .setTitle("إضافة تلميذ")
                .setView(input)
                .setPositiveButton("حفظ", (d, w) -> {
                    String name = input.getText().toString().trim();

                    if (name.isEmpty()) {
                        showMessage("أدخل اسم التلميذ");
                        return;
                    }

                    SQLiteDatabase db = helper.getWritableDatabase();
                    db.beginTransaction();

                    try {
                        ContentValues student = new ContentValues();
                        student.put("school_id", schoolId);
                        student.put("name", name);

                        long studentId = db.insert(
                                "students", null, student);

                        if (studentId == -1) {
                            throw new Exception("Student insert failed");
                        }

                        ContentValues link = new ContentValues();
                        link.put("group_id", groupId);
                        link.put("student_id", studentId);

                        long linkId = db.insert(
                                "group_students", null, link);

                        if (linkId == -1) {
                            throw new Exception("Group link failed");
                        }

                        db.setTransactionSuccessful();
                        showStudents();

                    } catch (Exception e) {
                        showMessage("تعذرت إضافة التلميذ");
                    } finally {
                        db.endTransaction();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void removeStudent(int studentId) {
        new AlertDialog.Builder(this)
                .setTitle("إزالة التلميذ")
                .setMessage("هل تريد إزالة التلميذ من هذا الفوج؟")
                .setPositiveButton("إزالة", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "group_students",
                            "group_id=? AND student_id=?",
                            new String[]{
                                    String.valueOf(groupId),
                                    String.valueOf(studentId)
                            });

                    showStudents();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void recordAttendance(int sessionId) {
        ArrayList<Integer> ids = new ArrayList<>();
        ArrayList<String> names = new ArrayList<>();
        ArrayList<Boolean> states = new ArrayList<>();

        Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT s.id,s.name FROM students s " +
                "INNER JOIN group_students gs ON s.id=gs.student_id " +
                "WHERE gs.group_id=? ORDER BY s.name",
                new String[]{String.valueOf(groupId)});

        while (c.moveToNext()) {
            ids.add(c.getInt(0));
            names.add(c.getString(1));
            states.add(false);
        }
        c.close();

        if (names.isEmpty()) {
            showMessage("أضف التلاميذ إلى الفوج أولاً");
            return;
        }

        Cursor attendance = helper.getReadableDatabase().rawQuery(
                "SELECT student_id,status FROM group_attendance " +
                "WHERE session_id=?",
                new String[]{String.valueOf(sessionId)});

        while (attendance.moveToNext()) {
            int studentId = attendance.getInt(0);
            String status = attendance.getString(1);

            int index = ids.indexOf(studentId);

            if (index >= 0) {
                states.set(index, "حاضر".equals(status));
            }
        }
        attendance.close();

        String[] studentNames = names.toArray(new String[0]);
        boolean[] checked = new boolean[states.size()];

        for (int i = 0; i < states.size(); i++) {
            checked[i] = states.get(i);
        }

        new AlertDialog.Builder(this)
                .setTitle("حدد التلاميذ الحاضرين")
                .setMultiChoiceItems(studentNames, checked,
                        (dialog, which, isChecked) -> {
                            checked[which] = isChecked;
                        })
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
                                    "group_attendance",
                                    null,
                                    values,
                                    SQLiteDatabase.CONFLICT_REPLACE);
                        }

                        db.setTransactionSuccessful();
                        showMessage("تم حفظ الحضور والغياب");

                    } catch (Exception e) {
                        showMessage("تعذر حفظ سجل الحضور");
                    } finally {
                        db.endTransaction();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void confirmDelete(int sessionId) {
        new AlertDialog.Builder(this)
                .setTitle("حذف الحصة")
                .setMessage("هل تريد حذف هذه الحصة؟")
                .setPositiveButton("حذف", (d, w) -> {
                    helper.getWritableDatabase().delete(
                            "group_sessions",
                            "id=?",
                            new String[]{String.valueOf(sessionId)});

                    showGroupDetails();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }
}
