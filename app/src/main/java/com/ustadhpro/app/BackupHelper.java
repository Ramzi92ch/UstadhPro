
package com.ustadhpro.app;

import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;

public class BackupHelper {

    private final Context context;

    public BackupHelper(Context context) {
        this.context = context.getApplicationContext();
    }

    // الحصول على ملف قاعدة البيانات
    private File getDatabaseFile() {
        return context.getDatabasePath("UstadhPro.db");
    }

    // إنشاء نسخة احتياطية
    public File createBackup(File destination) throws IOException {

        File source = getDatabaseFile();

        if (!source.exists()) {
            throw new IOException("قاعدة البيانات غير موجودة");
        }

        File parent = destination.getParentFile();

        if (parent != null && !parent.exists()) {
            if (!parent.mkdirs()) {
                throw new IOException("تعذر إنشاء مجلد النسخة الاحتياطية");
            }
        }

        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(destination)) {

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) > 0) {
                output.write(buffer, 0, length);
            }

            output.flush();
        }

        return destination;
    }

    // استرجاع نسخة احتياطية من URI يختاره المستخدم
    public void restoreBackup(Uri backupUri) throws IOException {

        File databaseFile = getDatabaseFile();

        File temporaryFile = new File(
                context.getCacheDir(),
                "UstadhPro_restore.tmp"
        );

        // نسخ الملف إلى ملف مؤقت أولاً
        try (InputStream input =
                     context.getContentResolver().openInputStream(backupUri);
             OutputStream output =
                     new FileOutputStream(temporaryFile)) {

            if (input == null) {
                throw new IOException("تعذر فتح ملف النسخة الاحتياطية");
            }

            byte[] buffer = new byte[8192];
            int length;

            while ((length = input.read(buffer)) > 0) {
                output.write(buffer, 0, length);
            }

            output.flush();
        }

        // التحقق من أن الملف قاعدة SQLite سليمة
        if (!isValidDatabase(temporaryFile)) {
            temporaryFile.delete();
            throw new IOException("ملف النسخة الاحتياطية غير صالح");
        }

        // لا تستبدل قاعدة البيانات قبل نجاح التحقق
        File parent = databaseFile.getParentFile();

        if (parent == null || !parent.exists()) {
            temporaryFile.delete();
            throw new IOException("مجلد قاعدة البيانات غير موجود");
        }

        // إغلاق اتصال قاعدة البيانات قبل استبدال الملف
        DatabaseHelper helper = new DatabaseHelper(context);
        helper.close();

        File oldFile = new File(
                parent,
                "UstadhPro_before_restore.db"
        );

        if (oldFile.exists() && !oldFile.delete()) {
            temporaryFile.delete();
            throw new IOException("تعذر حفظ النسخة القديمة");
        }

        if (databaseFile.exists() && !databaseFile.renameTo(oldFile)) {
            temporaryFile.delete();
            throw new IOException("تعذر حفظ قاعدة البيانات الحالية");
        }

        if (!temporaryFile.renameTo(databaseFile)) {
            if (oldFile.exists()) {
                oldFile.renameTo(databaseFile);
            }

            temporaryFile.delete();
            throw new IOException("فشل استرجاع النسخة الاحتياطية");
        }

        // التحقق من قاعدة البيانات بعد الاسترجاع
        if (!isValidDatabase(databaseFile)) {

            databaseFile.delete();

            if (oldFile.exists()) {
                oldFile.renameTo(databaseFile);
            }

            throw new IOException("فشل التحقق بعد الاسترجاع، تمت محاولة إعادة النسخة القديمة");
        }

        oldFile.delete();
    }

    private boolean isValidDatabase(File file) {

        if (!file.exists() || file.length() < 100) {
            return false;
        }

        SQLiteDatabase db = null;

        try {
            db = SQLiteDatabase.openDatabase(
                    file.getAbsolutePath(),
                    null,
                    SQLiteDatabase.OPEN_READONLY
            );

            Cursor cursor = db.rawQuery(
                    "PRAGMA integrity_check",
                    null
            );

            boolean valid = false;

            if (cursor.moveToFirst()) {
                valid = "ok".equalsIgnoreCase(cursor.getString(0));
            }

            cursor.close();

            return valid;

        } catch (Exception e) {
            return false;

        } finally {
            if (db != null) {
                db.close();
            }
        }
    }
}
