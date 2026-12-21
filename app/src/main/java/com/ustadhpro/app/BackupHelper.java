package com.ustadhpro.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.database.sqlite.SQLiteDatabase;
import android.widget.Toast;

import java.io.File;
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
    private final DatabaseHelper helper;

    public BackupHelper(Activity activity) {
        this.activity = activity;
        this.helper = new DatabaseHelper(activity);
    }

    public void createBackup() {

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(
                Intent.EXTRA_TITLE,
                "UstadhPro_Backup.db"
        );

        activity.startActivityForResult(intent, REQUEST_BACKUP);
    }

    public void restoreBackup() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        activity.startActivityForResult(intent, REQUEST_RESTORE);
    }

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
        } else if (requestCode == REQUEST_RESTORE) {
            restoreDatabase(uri);
        }
    }

    private void writeBackup(Uri uri) {

        File database = activity.getDatabasePath(DATABASE_NAME);

        if (!database.exists()) {
            showMessage("قاعدة البيانات غير موجودة");
            return;
        }

        try {
            helper.close();

            try (
                    FileInputStream input = new FileInputStream(database);
                    OutputStream output =
                            activity.getContentResolver().openOutputStream(uri)
            ) {

                if (output == null) {
                    throw new IOException("تعذر فتح ملف النسخة الاحتياطية");
                }

                copy(input, output);
            }

            showMessage("تم إنشاء النسخة الاحتياطية بنجاح");

        } catch (Exception e) {
            showMessage("فشل إنشاء النسخة: " + e.getMessage());
        }
    }

    private void restoreDatabase(Uri uri) {

        try {
            helper.close();

            File database = activity.getDatabasePath(DATABASE_NAME);

            try (
                    InputStream input =
                            activity.getContentResolver().openInputStream(uri);
                    FileOutputStream output =
                            new FileOutputStream(database)
            ) {

                if (input == null) {
                    throw new IOException("تعذر قراءة ملف النسخة");
                }

                copy(input, output);
            }

            showMessage(
                    "تم استرجاع الملف. أغلق التطبيق وأعد فتحه."
            );

        } catch (Exception e) {
            showMessage("فشل الاسترجاع: " + e.getMessage());
        }
    }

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

    private void showMessage(String message) {

        Toast.makeText(
                activity,
                message,
                Toast.LENGTH_LONG
        ).show();
    }
}
