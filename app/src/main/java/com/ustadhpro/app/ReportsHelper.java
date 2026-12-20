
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

        public FinancialReport() {
            totalDue = 0;
            totalPaid = 0;
            remaining = 0;
            sessionsCount = 0;
        }
    }

    // تقرير فوج جماعي خلال فترة محددة
    public FinancialReport getGroupReport(
            int groupId,
            String startDate,
            String endDate) {

        FinancialReport report = new FinancialReport();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT COUNT(*), " +
                "COALESCE(SUM(present_count * price_per_student), 0) " +
                "FROM group_sessions " +
                "WHERE group_id = ? " +
                "AND session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(groupId),
                        startDate,
                        endDate
                });

        if (sessions.moveToFirst()) {
            report.sessionsCount = sessions.getInt(0);
            report.totalDue = sessions.getDouble(1);
        }

        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) " +
                "FROM group_payments " +
                "WHERE group_id = ? " +
                "AND payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(groupId),
                        startDate,
                        endDate
                });

        if (payments.moveToFirst()) {
            report.totalPaid = payments.getDouble(0);
        }

        payments.close();

        report.remaining = report.totalDue - report.totalPaid;

        return report;
    }

    // تقرير جميع الأفواج في مدرسة خلال فترة
    public FinancialReport getSchoolGroupReport(
            int schoolId,
            String startDate,
            String endDate) {

        FinancialReport report = new FinancialReport();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT COUNT(*), " +
                "COALESCE(SUM(gs.present_count * gs.price_per_student), 0) " +
                "FROM group_sessions gs " +
                "INNER JOIN groups_table g ON gs.group_id = g.id " +
                "WHERE g.school_id = ? " +
                "AND gs.session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                });

        if (sessions.moveToFirst()) {
            report.sessionsCount = sessions.getInt(0);
            report.totalDue = sessions.getDouble(1);
        }

        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(p.amount), 0) " +
                "FROM group_payments p " +
                "INNER JOIN groups_table g ON p.group_id = g.id " +
                "WHERE g.school_id = ? " +
                "AND p.payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                });

        if (payments.moveToFirst()) {
            report.totalPaid = payments.getDouble(0);
        }

        payments.close();

        report.remaining = report.totalDue - report.totalPaid;

        return report;
    }

    // تقرير الحصص الفردية لتلميذ خلال فترة
    public FinancialReport getIndividualReport(
            int studentId,
            String startDate,
            String endDate) {

        FinancialReport report = new FinancialReport();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT COUNT(*), COALESCE(SUM(amount), 0) " +
                "FROM individual_sessions " +
                "WHERE student_id = ? " +
                "AND session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(studentId),
                        startDate,
                        endDate
                });

        if (sessions.moveToFirst()) {
            report.sessionsCount = sessions.getInt(0);
            report.totalDue = sessions.getDouble(1);
        }

        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(amount), 0) " +
                "FROM individual_payments " +
                "WHERE student_id = ? " +
                "AND payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(studentId),
                        startDate,
                        endDate
                });

        if (payments.moveToFirst()) {
            report.totalPaid = payments.getDouble(0);
        }

        payments.close();

        report.remaining = report.totalDue - report.totalPaid;

        return report;
    }

    // تقرير جميع التلاميذ الفرديين في مدرسة
    public FinancialReport getSchoolIndividualReport(
            int schoolId,
            String startDate,
            String endDate) {

        FinancialReport report = new FinancialReport();

        SQLiteDatabase db = helper.getReadableDatabase();

        Cursor sessions = db.rawQuery(
                "SELECT COUNT(*), COALESCE(SUM(s.amount), 0) " +
                "FROM individual_sessions s " +
                "INNER JOIN students st ON s.student_id = st.id " +
                "WHERE st.school_id = ? " +
                "AND s.session_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                });

        if (sessions.moveToFirst()) {
            report.sessionsCount = sessions.getInt(0);
            report.totalDue = sessions.getDouble(1);
        }

        sessions.close();

        Cursor payments = db.rawQuery(
                "SELECT COALESCE(SUM(p.amount), 0) " +
                "FROM individual_payments p " +
                "INNER JOIN students st ON p.student_id = st.id " +
                "WHERE st.school_id = ? " +
                "AND p.payment_date BETWEEN ? AND ?",
                new String[]{
                        String.valueOf(schoolId),
                        startDate,
                        endDate
                });

        if (payments.moveToFirst()) {
            report.totalPaid = payments.getDouble(0);
        }

        payments.close();

        report.remaining = report.totalDue - report.totalPaid;

        return report;
    }

    public void close() {
        helper.close();
    }
}
