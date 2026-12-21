package com.ustadhpro.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;

public class BackupHelper {

    private static final int REQUEST_BACKUP = 801;
    private static final int REQUEST_RESTORE = 802;

    private static final String DATABASE_NAME = "UstadhProPro.db";

    private final Activity activity;

    public BackupHelper(Activity activity) {
        this.activity = activity;
    }

    // إنشاء نسخة احتياطية
    public void createBackup() {

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(
                Intent.EXTRA_TITLE,
                "UstadhPro_Backup.db"
        );

        activity.startActivityForResult(
                intent,
                REQUEST_BACKUP
        );
    }

    // اختيار ملف لاسترجاع النسخة الاحتياطية
    public void restoreBackup() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        activity.startActivityForResult(
                intent,
                REQUEST_RESTORE
        );
    }

    // معالجة نتيجة اختيار الملف
    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data) {

        if (resultCode != Activity.RESULT_OK || data == null) {
            return;
        }

        Uri uri = data.getData();

        if (uri == null) {
            return;
        }

        if (requestCode == REQUEST_BACKUP) {
            writeBackup(uri);
        }

        if (requestCode == REQUEST_RESTORE) {
            restoreDatabase(uri);
        }
    }

    // كتابة النسخة الاحتياطية
    private void writeBackup(Uri uri) {

        try {

            activity.getDatabasePath(DATABASE_NAME).getParentFile().mkdirs();

            activity.getDatabaseList();

            FileInputStream input = new FileInputStream(
                    activity.getDatabasePath(DATABASE_NAME)
            );

            OutputStream output =
                    activity.getContentResolver()
                            .openOutputStream(uri);

            if (output == null) {
                input.close();
                throw new IOException("تعذر فتح ملف النسخة الاحتياطية");
            }

            copy(input, output);

            input.close();
            output.close();

            Toast.makeText(
                    activity,
                    "تم إنشاء النسخة الاحتياطية بنجاح",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                    activity,
                    "فشل إنشاء النسخة: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // استرجاع قاعدة البيانات
    private void restoreDatabase(Uri uri) {

        try {

            // إغلاق اتصال قاعدة البيانات قبل الاستبدال
            DatabaseHelper helper =
                    new DatabaseHelper(activity);

            helper.close();

            FileOutputStream output = new FileOutputStream(
                    activity.getDatabasePath(DATABASE_NAME)
            );

            InputStream input =
                    activity.getContentResolver()
                            .openInputStream(uri);

            if (input == null) {
                output.close();
                throw new IOException("تعذر قراءة ملف النسخة");
            }

            copy(input, output);

            input.close();
            output.close();

            Toast.makeText(
                    activity,
                    "تم استرجاع النسخة الاحتياطية. أعد تشغيل التطبيق.",
                    Toast.LENGTH_LONG
            ).show();

        } catch (Exception e) {

            Toast.makeText(
                    activity,
                    "فشل استرجاع النسخة: " + e.getMessage(),
                    Toast.LENGTH_LONG
            ).show();
        }
    }

    // نسخ البيانات
    private void copy(
            InputStream input,
            OutputStream output) throws IOException {

        byte[] buffer = new byte[8192];
        int length;

        while ((length = input.read(buffer)) != -1) {
            output.write(buffer, 0, length);
        }

        output.flush();
    }
}
