
package com.ustadhpro.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

public class ReportsHelper {

    private final DatabaseHelper helper;

    public ReportsHelper(Context context) {
        helper = new DatabaseHelper(context);
    }

    public static class FinancialReport {
        public double totalDue;
        public double totalPaid;
        public double remaining;
        public int sessionsCount;

        public FinancialReport(double due, double paid, int count) {
            totalDue = due;
            totalPaid = paid;
            remaining = due - paid;
            sessionsCount = count;
        }

        @Override
        public String toString() {
            return "المستحق: " + totalDue +
                    "\nالمدفوع: " + totalPaid +
                    "\nالمتبقي: " + remaining +
                    "\nعدد الحصص: " + sessionsCount;
        }
    }

    private boolean validDates(String from, String to) {
        return from != null && to != null &&
                !from.trim().isEmpty() &&
                !to.trim().isEmpty() &&
                from.compareTo(to) <= 0;
    }

    public FinancialReport getGroupReport(
            long groupId, String from, String to) {

        if (!validDates(from, to))
            return new FinancialReport(0, 0, 0);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor s = db.rawQuery(
                "SELECT IFNULL(SUM(present_count * price_per_student),0), COUNT(*) " +
                "FROM group_sessions WHERE group_id=? " +
                "AND session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(groupId), from, to
                });

        double due = 0;
        int count = 0;

        if (s.moveToFirst()) {
            due = s.getDouble(0);
            count = s.getInt(1);
        }
        s.close();

        Cursor p = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM group_payments " +
                "WHERE group_id=? AND payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(groupId), from, to
                });

        double paid = 0;
        if (p.moveToFirst())
            paid = p.getDouble(0);

        p.close();

        return new FinancialReport(due, paid, count);
    }

    public FinancialReport getSchoolGroupReport(
            long schoolId, String from, String to) {

        if (!validDates(from, to))
            return new FinancialReport(0, 0, 0);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor s = db.rawQuery(
                "SELECT IFNULL(SUM(s.present_count * s.price_per_student),0), COUNT(*) " +
                "FROM group_sessions s INNER JOIN groups_table g " +
                "ON g.id=s.group_id WHERE g.school_id=? " +
                "AND s.session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), from, to
                });

        double due = 0;
        int count = 0;

        if (s.moveToFirst()) {
            due = s.getDouble(0);
            count = s.getInt(1);
        }
        s.close();

        Cursor p = db.rawQuery(
                "SELECT IFNULL(SUM(p.amount),0) FROM group_payments p " +
                "INNER JOIN groups_table g ON g.id=p.group_id " +
                "WHERE g.school_id=? AND p.payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), from, to
                });

        double paid = 0;
        if (p.moveToFirst())
            paid = p.getDouble(0);

        p.close();

        return new FinancialReport(due, paid, count);
    }

    public FinancialReport getIndividualReport(
            long studentId, String from, String to) {

        if (!validDates(from, to))
            return new FinancialReport(0, 0, 0);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor s = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0), COUNT(*) " +
                "FROM individual_sessions WHERE student_id=? " +
                "AND session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(studentId), from, to
                });

        double due = 0;
        int count = 0;

        if (s.moveToFirst()) {
            due = s.getDouble(0);
            count = s.getInt(1);
        }
        s.close();

        Cursor p = db.rawQuery(
                "SELECT IFNULL(SUM(amount),0) FROM individual_payments " +
                "WHERE student_id=? AND payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(studentId), from, to
                });

        double paid = 0;
        if (p.moveToFirst())
            paid = p.getDouble(0);

        p.close();

        return new FinancialReport(due, paid, count);
    }

    public FinancialReport getSchoolIndividualReport(
            long schoolId, String from, String to) {

        if (!validDates(from, to))
            return new FinancialReport(0, 0, 0);

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor s = db.rawQuery(
                "SELECT IFNULL(SUM(s.amount),0), COUNT(*) " +
                "FROM individual_sessions s " +
                "INNER JOIN students st ON st.id=s.student_id " +
                "WHERE st.school_id=? AND s.session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), from, to
                });

        double due = 0;
        int count = 0;

        if (s.moveToFirst()) {
            due = s.getDouble(0);
            count = s.getInt(1);
        }
        s.close();

        Cursor p = db.rawQuery(
                "SELECT IFNULL(SUM(p.amount),0) " +
                "FROM individual_payments p " +
                "INNER JOIN students st ON st.id=p.student_id " +
                "WHERE st.school_id=? AND p.payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), from, to
                });

        double paid = 0;
        if (p.moveToFirst())
            paid = p.getDouble(0);

        p.close();

        return new FinancialReport(due, paid, count);
    }
}
