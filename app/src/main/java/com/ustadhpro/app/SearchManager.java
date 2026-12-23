Java

package com.ustadhpro.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

// =============================================
// البحث الشامل - UstadhPro
// =============================================

public class SearchManager {

    private final Activity activity;
    private final DatabaseHelper helper;

    private static final int NAVY = Color.rgb(20, 38, 72);
    private static final int BLUE = Color.rgb(35, 91, 170);
    private static final int GOLD = Color.rgb(190, 148, 65);
    private static final int TEXT = Color.rgb(45, 55, 70);
    private static final int LIGHT = Color.rgb(245, 247, 251);

    public SearchManager(Context context) {
        activity = (Activity) context;
        helper = new DatabaseHelper(context);
    }

    // =============================================
    // فتح واجهة البحث
    // =============================================

    public void showSearch() {

        final LinearLayout root = new LinearLayout(activity);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(16), dp(16), dp(12));
        root.setBackgroundColor(Color.WHITE);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView title = new TextView(activity);
        title.setText("البحث الشامل");
        title.setTextSize(21);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(NAVY);
        title.setGravity(Gravity.RIGHT);
        root.addView(title);

        TextView description = new TextView(activity);
        description.setText("ابحث عن المؤسسات والتلاميذ والأفواج والحصص");
        description.setTextSize(13);
        description.setTextColor(Color.GRAY);
        description.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams descParams =
                new LinearLayout.LayoutParams(
                        -1, -2);
        descParams.topMargin = dp(5);
        descParams.bottomMargin = dp(14);
        root.addView(description, descParams);

        final EditText searchInput = new EditText(activity);
        searchInput.setSingleLine(true);
        searchInput.setTextSize(15);
        searchInput.setHint("اكتب كلمة البحث هنا...");
        searchInput.setTextColor(TEXT);
        searchInput.setHintTextColor(Color.GRAY);
        searchInput.setPadding(
                dp(14), dp(12), dp(14), dp(12));
        searchInput.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        searchInput.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        GradientDrawable inputBackground = new GradientDrawable();
        inputBackground.setColor(LIGHT);
        inputBackground.setCornerRadius(dp(12));
        inputBackground.setStroke(dp(1), BLUE);
        searchInput.setBackground(inputBackground);

        root.addView(searchInput,
                new LinearLayout.LayoutParams(-1, dp(52)));

        final ScrollView scrollView = new ScrollView(activity);
        scrollView.setFillViewport(true);

        final LinearLayout resultsContainer =
                new LinearLayout(activity);
        resultsContainer.setOrientation(LinearLayout.VERTICAL);
        resultsContainer.setPadding(0, dp(12), 0, dp(8));
        resultsContainer.setLayoutDirection(
                View.LAYOUT_DIRECTION_RTL);

        scrollView.addView(resultsContainer);

        LinearLayout.LayoutParams scrollParams =
                new LinearLayout.LayoutParams(-1, 0, 1);
        scrollParams.topMargin = dp(5);
        root.addView(scrollView, scrollParams);

        final AlertDialog dialog =
                new AlertDialog.Builder(activity)
                        .setView(root)
                        .setNegativeButton("إغلاق", null)
                        .create();

        searchInput.addTextChangedListener(new TextWatcher() {

            @Override
            public void beforeTextChanged(
                    CharSequence s, int start,
                    int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence s, int start,
                    int before, int count) {

                performSearch(
                        s.toString().trim(),
                        resultsContainer
                );
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        dialog.setOnShowListener(d -> {
            searchInput.requestFocus();
        });

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(
                    -1,
                    (int) (activity.getResources()
                            .getDisplayMetrics().heightPixels * 0.82)
            );
        }

        showMessage(
                resultsContainer,
                "ابدأ بكتابة اسم المؤسسة أو التلميذ أو الفوج أو الحصة"
        );
    }

    // =============================================
    // تنفيذ البحث في جميع الأقسام
    // =============================================

    private void performSearch(
            String keyword,
            LinearLayout container) {

        container.removeAllViews();

        if (keyword.length() < 2) {
            showMessage(
                    container,
                    "اكتب حرفين على الأقل لبدء البحث"
            );
            return;
        }

        List<SearchResult> results = new ArrayList<>();

        searchSchools(keyword, results);
        searchLevels(keyword, results);
        searchGroups(keyword, results);
        searchStudents(keyword, results);
        searchGroupSessions(keyword, results);
        searchIndividualSessions(keyword, results);

        if (results.isEmpty()) {
            showMessage(
                    container,
                    "لم يتم العثور على نتائج مطابقة"
            );
            return;
        }

        TextView count = new TextView(activity);
        count.setText("عدد النتائج: " + results.size());
        count.setTextColor(BLUE);
        count.setTextSize(13);
        count.setTypeface(null, Typeface.BOLD);
        count.setGravity(Gravity.RIGHT);

        LinearLayout.LayoutParams countParams =
                new LinearLayout.LayoutParams(-1, -2);
        countParams.bottomMargin = dp(10);

        container.addView(count, countParams);

        for (SearchResult result : results) {
            addResult(container, result);
        }
    }

    // =============================================
    // البحث عن المؤسسات
    // =============================================

    private void searchSchools(
            String keyword,
            List<SearchResult> results) {

        Cursor c = null;

        try {
            String like = "%" + keyword + "%";

            c = helper.getReadableDatabase().rawQuery(
                    "SELECT id,name,address,phone " +
                    "FROM schools " +
                    "WHERE name LIKE ? OR address LIKE ? " +
                    "OR phone LIKE ? " +
                    "ORDER BY name LIMIT 50",
                    new String[]{like, like, like}
            );

            while (c.moveToNext()) {

                final long schoolId = c.getLong(0);
                String name = c.getString(1);
                String address = c.getString(2);
                String phone = c.getString(3);

                String details = "مؤسسة تعليمية";

                if (address != null && !address.isEmpty()) {
                    details += " • " + address;
                }

                if (phone != null && !phone.isEmpty()) {
                    details += " • " + phone;
                }

                results.add(new SearchResult(
                        "🏫 " + name,
                        details,
                        "مؤسسة",
                        () -> new SchoolManager(activity)
                                .openSearchSchool(schoolId)
                ));
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "SearchManager",
                    "School search error", e
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // =============================================
    // البحث عن المستويات
    // =============================================

    private void searchLevels(
            String keyword,
            List<SearchResult> results) {

        Cursor c = null;

        try {
            String like = "%" + keyword + "%";

            c = helper.getReadableDatabase().rawQuery(
                    "SELECT l.school_id,l.name,s.name " +
                    "FROM school_levels l " +
                    "JOIN schools s ON s.id=l.school_id " +
                    "WHERE l.name LIKE ? " +
                    "ORDER BY s.name LIMIT 50",
                    new String[]{like}
            );

            while (c.moveToNext()) {

                final long schoolId = c.getLong(0);
                final String level = c.getString(1);
                String schoolName = c.getString(2);

                results.add(new SearchResult(
                        "📚 " + level,
                        "المؤسسة: " + schoolName,
                        "مستوى",
                        () -> new SchoolManager(activity)
                                .openSearchLevel(schoolId, level)
                ));
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "SearchManager",
                    "Level search error", e
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // =============================================
    // البحث عن الأفواج
    // =============================================

    private void searchGroups(
            String keyword,
            List<SearchResult> results) {

        Cursor c = null;

        try {
            String like = "%" + keyword + "%";

            c = helper.getReadableDatabase().rawQuery(
                    "SELECT g.id,g.school_id,g.level," +
                    "g.group_name,s.name " +
                    "FROM groups_table g " +
                    "JOIN schools s ON s.id=g.school_id " +
                    "WHERE g.level LIKE ? OR g.group_name LIKE ? " +
                    "ORDER BY s.name LIMIT 50",
                    new String[]{like, like}
            );

            while (c.moveToNext()) {

                final long groupId = c.getLong(0);
                final long schoolId = c.getLong(1);
                String level = c.getString(2);
                String groupName = c.getString(3);
                String schoolName = c.getString(4);

                results.add(new SearchResult(
                        "👥 " + groupName,
                        "المستوى: " + level +
                                " • المؤسسة: " + schoolName,
                        "فوج",
                        () -> new SchoolManager(activity)
                                .openSearchGroup(schoolId, groupId)
                ));
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "SearchManager",
                    "Group search error", e
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // =============================================
    // البحث عن التلاميذ
    // =============================================

    private void searchStudents(
            String keyword,
            List<SearchResult> results) {

        Cursor c = null;

        try {
            String like = "%" + keyword + "%";

            c = helper.getReadableDatabase().rawQuery(
                    "SELECT st.id,st.school_id,st.name," +
                    "st.phone,st.guardian_phone,st.level,s.name " +
                    "FROM students st " +
                    "JOIN schools s ON s.id=st.school_id " +
                    "WHERE st.name LIKE ? " +
                    "OR st.phone LIKE ? " +
                    "OR st.guardian_phone LIKE ? " +
                    "OR st.level LIKE ? " +
                    "ORDER BY st.name LIMIT 100",
                    new String[]{
                            like, like, like, like
                    }
            );

            while (c.moveToNext()) {

                final long studentId = c.getLong(0);
                final long schoolId = c.getLong(1);
                String studentName = c.getString(2);
                String phone = c.getString(3);
                String guardianPhone = c.getString(4);
                String level = c.getString(5);
                String schoolName = c.getString(6);

                String details = "المستوى: " + level +
                        " • المؤسسة: " + schoolName;

                if (phone != null && !phone.isEmpty()) {
                    details += " • الهاتف: " + phone;
                }

                if (guardianPhone != null &&
                        !guardianPhone.isEmpty()) {
                    details += " • هاتف الولي: " + guardianPhone;
                }

                results.add(new SearchResult(
                        "👨‍🎓 " + studentName,
                        details,
                        "تلميذ",
                        () -> new SchoolManager(activity)
                                .openSearchStudent(
                                        schoolId,
                                        studentId
                                )
                ));
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "SearchManager",
                    "Student search error", e
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // =============================================
    // البحث عن الحصص الجماعية
    // =============================================

    private void searchGroupSessions(
            String keyword,
            List<SearchResult> results) {

        Cursor c = null;

        try {
            String like = "%" + keyword + "%";

            c = helper.getReadableDatabase().rawQuery(
                    "SELECT gs.id,gs.group_id,g.school_id," +
                    "gs.session_number,gs.session_date," +
                    "gs.start_time,gs.end_time," +
                    "g.group_name,g.level,s.name " +
                    "FROM group_sessions gs " +
                    "JOIN groups_table g ON g.id=gs.group_id " +
                    "JOIN schools s ON s.id=g.school_id " +
                    "WHERE CAST(gs.session_number AS TEXT) LIKE ? " +
                    "OR gs.session_date LIKE ? " +
                    "OR COALESCE(gs.start_time,'') LIKE ? " +
                    "OR COALESCE(gs.end_time,'') LIKE ? " +
                    "OR COALESCE(gs.notes,'') LIKE ? " +
                    "OR g.group_name LIKE ? " +
                    "ORDER BY gs.session_date DESC LIMIT 100",
                    new String[]{
                            like, like, like, like,
                            like, like
                    }
            );

            while (c.moveToNext()) {

                final long sessionId = c.getLong(0);
                final long groupId = c.getLong(1);
                final long schoolId = c.getLong(2);

                String number = c.getString(3);
                String date = c.getString(4);
                String start = c.getString(5);
                String end = c.getString(6);
                String groupName = c.getString(7);
                String level = c.getString(8);
                String schoolName = c.getString(9);

                String details = "الفوج: " + groupName +
                        " • " + level +
                        " • " + schoolName +
                        "\nالتاريخ: " + date;

                if (start != null && !start.isEmpty()) {
                    details += " • " + start;
                }

                if (end != null && !end.isEmpty()) {
                    details += " - " + end;
                }

                results.add(new SearchResult(
                        "📅 الحصة الجماعية رقم " + number,
                        details,
                        "حصة جماعية",
                        () -> new SchoolManager(activity)
                                .openSearchGroupSession(
                                        schoolId,
                                        groupId,
                                        sessionId
                                )
                ));
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "SearchManager",
                    "Group session search error", e
            );
        } finally {
            if (c != null) c.close();
        }
    }

    // =============================================
    // البحث عن الحصص الفردية
    // =============================================

    private void searchIndividualSessions(
            String keyword,
            List<SearchResult> results) {

        Cursor c = null;

        try {
            String like = "%" + keyword + "%";

            c = helper.getReadableDatabase().rawQuery(
                    "SELECT ins.id,ins.student_id,st.school_id," +
                    "st.name,ins.session_number," +
                    "ins.session_date,ins.start_time,ins.end_time," +
                    "s.name " +
                    "FROM individual_sessions ins " +
                    "JOIN students st ON st.id=ins.student_id " +
                    "JOIN schools s ON s.id=st.school_id " +
                    "WHERE CAST(ins.session_number AS TEXT) LIKE ? " +
                    "OR ins.session_date LIKE ? " +
                    "OR COALESCE(ins.start_time,'') LIKE ? " +
                    "OR COALESCE(ins.end_time,'') LIKE ? " +
                    "OR st.name LIKE ? " +
                    "ORDER BY ins.session_date DESC LIMIT 100",
                    new String[]{
                            like, like, like, like, like
                    }
            );

            while (c.moveToNext()) {

                final long sessionId = c.getLong(0);
                final long studentId = c.getLong(1);
                final long schoolId = c.getLong(2);

                final String studentName = c.getString(3);
                String number = c.getString(4);
                String date = c.getString(5);
                String start = c.getString(6);
                String end = c.getString(7);
                String schoolName = c.getString(8);

                String details = "التلميذ: " + studentName +
                        " • المؤسسة: " + schoolName +
                        "\nالتاريخ: " + date;

                if (start != null && !start.isEmpty()) {
                    details += " • " + start;
                }

                if (end != null && !end.isEmpty()) {
                    details += " - " + end;
                }

                results.add(new SearchResult(
                        "📖 الحصة الفردية رقم " + number,
                        details,
                        "حصة فردية",
                        () -> new SchoolManager(activity)
                                .openSearchIndividualSession(
                                        schoolId,
                                        studentId,
                                        studentName,
                                        sessionId
                                )
                ));
            }

        } catch (Exception e) {
            android.util.Log.e(
                    "SearchManager",
                    "Individual session search error", e
            );
        } finally {
            if (c != null) c.close();
        }
    }
  // =============================================
    // عرض نتيجة واحدة
    // =============================================

    private void addResult(
            LinearLayout container,
            final SearchResult result) {

        LinearLayout card = new LinearLayout(activity);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(
                dp(13), dp(11), dp(13), dp(11)
        );
        card.setGravity(Gravity.RIGHT);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.WHITE);
        background.setCornerRadius(dp(12));
        background.setStroke(dp(1), Color.rgb(225, 230, 238));
        card.setBackground(background);

        TextView type = new TextView(activity);
        type.setText(result.type);
        type.setTextSize(11);
        type.setTextColor(GOLD);
        type.setTypeface(null, Typeface.BOLD);
        type.setGravity(Gravity.RIGHT);

        card.addView(type);

        TextView name = new TextView(activity);
        name.setText(result.title);
        name.setTextSize(15);
        name.setTextColor(NAVY);
        name.setTypeface(null, Typeface.BOLD);
        name.setGravity(Gravity.RIGHT);
        name.setPadding(0, dp(4), 0, dp(4));

        card.addView(name);

        TextView details = new TextView(activity);
        details.setText(result.details);
        details.setTextSize(12);
        details.setTextColor(TEXT);
        details.setGravity(Gravity.RIGHT);
        details.setLineSpacing(dp(2), 1f);

        card.addView(details);

        card.setClickable(true);
        card.setFocusable(true);

        card.setOnClickListener(v -> {
            try {
                result.action.run();
            } catch (Exception e) {
                Toast.makeText(
                        activity,
                        "تعذر فتح النتيجة",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(9);

        container.addView(card, params);
    }

    // =============================================
    // رسالة البحث
    // =============================================

    private void showMessage(
            LinearLayout container,
            String message) {

        TextView text = new TextView(activity);
        text.setText(message);
        text.setTextSize(14);
        text.setTextColor(Color.GRAY);
        text.setGravity(Gravity.CENTER);
        text.setPadding(
                dp(12), dp(25), dp(12), dp(25)
        );

        container.addView(
                text,
                new LinearLayout.LayoutParams(-1, -2)
        );
    }

    // =============================================
    // نموذج نتيجة البحث
    // =============================================

    private static class SearchResult {

        final String title;
        final String details;
        final String type;
        final Runnable action;

        SearchResult(
                String title,
                String details,
                String type,
                Runnable action) {

            this.title = title;
            this.details = details;
            this.type = type;
            this.action = action;
        }
    }

    // =============================================
    // تحويل وحدات القياس
    // =============================================

    private int dp(float value) {
        return (int) (value * activity.getResources()
                .getDisplayMetrics().density + 0.5f);
    }
}
