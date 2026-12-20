

package com.ustadhpro.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

public class ReportsHelper {

    private final DatabaseHelper helper;

    public ReportsHelper(Context context) {
        helper = new DatabaseHelper(context);
    }

    public double getGroupIncome(long groupId,
                                 String startDate,
                                 String endDate) {
        return sum(
                "SELECT COALESCE(SUM(present_count * price_per_student),0) " +
                "FROM group_sessions WHERE group_id=? AND session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(groupId), startDate, endDate
                }
        );
    }

    public double getGroupPayments(long groupId,
                                   String startDate,
                                   String endDate) {
        return sum(
                "SELECT COALESCE(SUM(amount),0) FROM group_payments " +
                "WHERE group_id=? AND payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(groupId), startDate, endDate
                }
        );
    }

    public double getIndividualIncome(long studentId,
                                      String startDate,
                                      String endDate) {
        return sum(
                "SELECT COALESCE(SUM(amount),0) FROM individual_sessions " +
                "WHERE student_id=? AND session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(studentId), startDate, endDate
                }
        );
    }

    public double getIndividualPayments(long studentId,
                                        String startDate,
                                        String endDate) {
        return sum(
                "SELECT COALESCE(SUM(amount),0) FROM individual_payments " +
                "WHERE student_id=? AND payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(studentId), startDate, endDate
                }
        );
    }

    public double getSchoolGroupIncome(long schoolId,
                                       String startDate,
                                       String endDate) {
        return sum(
                "SELECT COALESCE(SUM(gs.present_count * gs.price_per_student),0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON g.id=gs.group_id " +
                "WHERE g.school_id=? AND gs.session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), startDate, endDate
                }
        );
    }

    public double getSchoolIndividualIncome(long schoolId,
                                            String startDate,
                                            String endDate) {
        return sum(
                "SELECT COALESCE(SUM(s.amount),0) " +
                "FROM individual_sessions s " +
                "INNER JOIN students st ON st.id=s.student_id " +
                "WHERE st.school_id=? AND s.session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), startDate, endDate
                }
        );
    }

    public double getSchoolGroupPayments(long schoolId,
                                         String startDate,
                                         String endDate) {
        return sum(
                "SELECT COALESCE(SUM(p.amount),0) " +
                "FROM group_payments p " +
                "INNER JOIN groups_table g ON g.id=p.group_id " +
                "WHERE g.school_id=? AND p.payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), startDate, endDate
                }
        );
    }

    public double getSchoolIndividualPayments(long schoolId,
                                              String startDate,
                                              String endDate) {
        return sum(
                "SELECT COALESCE(SUM(p.amount),0) " +
                "FROM individual_payments p " +
                "INNER JOIN students st ON st.id=p.student_id " +
                "WHERE st.school_id=? AND p.payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId), startDate, endDate
                }
        );
    }

    public double getSchoolTotalIncome(long schoolId,
                                       String startDate,
                                       String endDate) {
        return getSchoolGroupIncome(schoolId, startDate, endDate)
                + getSchoolIndividualIncome(schoolId, startDate, endDate);
    }

    public double getSchoolTotalPayments(long schoolId,
                                         String startDate,
                                         String endDate) {
        return getSchoolGroupPayments(schoolId, startDate, endDate)
                + getSchoolIndividualPayments(schoolId, startDate, endDate);
    }

    public double getSchoolBalance(long schoolId,
                                   String startDate,
                                   String endDate) {
        return getSchoolTotalIncome(schoolId, startDate, endDate)
                - getSchoolTotalPayments(schoolId, startDate, endDate);
    }

    public double getDailyIncome(long schoolId, String date) {
        return getSchoolTotalIncome(schoolId, date, date);
    }

    public double getMonthlyIncome(long schoolId,
                                   int year, int month) {
        String start = String.format(
                java.util.Locale.US, "%04d-%02d-01", year, month
        );

        String end = String.format(
                java.util.Locale.US, "%04d-%02d-31", year, month
        );

        return getSchoolTotalIncome(schoolId, start, end);
    }

    public double getYearlyIncome(long schoolId, int year) {
        return getSchoolTotalIncome(
                schoolId,
                String.format(java.util.Locale.US, "%04d-01-01", year),
                String.format(java.util.Locale.US, "%04d-12-31", year)
        );
    }

    private double sum(String sql, String[] args) {
        SQLiteDatabase db = helper.getReadableDatabase();
        Cursor c = db.rawQuery(sql, args);

        double result = 0;

        if (c.moveToFirst()) {
            result = c.getDouble(0);
        }

        c.close();
        return result;
    }
}
