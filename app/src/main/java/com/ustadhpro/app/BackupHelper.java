
package com.ustadhpro.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Environment;
import android.widget.Toast;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class BackupHelper {

    private static final int REQUEST_BACKUP = 801;
    private static final int REQUEST_RESTORE = 802;

    private static final String DATABASE_NAME = "UstadhProPro.db";

    private final Activity activity;
    private final Context context;
    private final DatabaseHelper databaseHelper;

    public BackupHelper(Context context) {
        this.context = context;
        this.activity = (Activity) context;
        this.databaseHelper = new DatabaseHelper(context);
    }

    public void createBackup() {

        try {
            databaseHelper.close();

            File databaseFile =
                    context.getDatabasePath(DATABASE_NAME);

            if (!databaseFile.exists()) {
                showMessage("قاعدة البيانات غير موجودة");
                return;
            }

            Intent intent = new Intent(
                    Intent.ACTION_CREATE_DOCUMENT
            );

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

        } catch (Exception e) {
            showError(e);
        }
    }

    public void restoreBackup() {

        Intent intent = new Intent(
                Intent.ACTION_OPEN_DOCUMENT
        );

        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");

        activity.startActivityForResult(
                intent,
                REQUEST_RESTORE
        );
    }

    public void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        if (resultCode != Activity.RESULT_OK ||
                data == null ||
                data.getData() == null) {
            return;
        }

        Uri uri = data.getData();

        if (requestCode == REQUEST_BACKUP) {
            saveBackup(uri);
        } else if (requestCode == REQUEST_RESTORE) {
            restoreDatabase(uri);
        }
    }

    private void saveBackup(Uri destination) {

        try {
            databaseHelper.close();

            File databaseFile =
                    context.getDatabasePath(DATABASE_NAME);

            if (!databaseFile.exists()) {
                throw new Exception(
                        "قاعدة البيانات غير موجودة"
                );
            }

            try (
                    InputStream input =
                            new FileInputStream(databaseFile);

                    OutputStream output =
                            context.getContentResolver()
                                    .openOutputStream(destination)
            ) {

                if (output == null) {
                    throw new Exception(
                            "تعذر فتح ملف النسخة الاحتياطية"
                    );
                }

                copyStream(input, output);
                output.flush();
            }

            showMessage(
                    "تم إنشاء النسخة الاحتياطية بنجاح"
            );

        } catch (Exception e) {
            showError(e);
        }
    }

    private void restoreDatabase(Uri source) {

        File temporaryFile = null;
        File databaseFile =
                context.getDatabasePath(DATABASE_NAME);

        File oldFile = new File(
                databaseFile.getParentFile(),
                DATABASE_NAME + ".old"
        );

        try {

            temporaryFile = new File(
                    databaseFile.getParentFile(),
                    DATABASE_NAME + ".restore"
            );

            try (
                    InputStream input =
                            context.getContentResolver()
                                    .openInputStream(source);

                    OutputStream output =
                            new FileOutputStream(temporaryFile)
            ) {

                if (input == null) {
                    throw new Exception(
                            "تعذر قراءة ملف النسخة الاحتياطية"
                    );
                }

                copyStream(input, output);
                output.flush();
            }

            if (!isValidDatabase(temporaryFile)) {
                throw new Exception(
                        "ملف النسخة الاحتياطية غير صالح أو غير متوافق"
                );
            }

            databaseHelper.close();

            if (oldFile.exists() && !oldFile.delete()) {
                throw new Exception(
                        "تعذر حذف النسخة القديمة المؤقتة"
                );
            }

            if (databaseFile.exists() &&
                    !databaseFile.renameTo(oldFile)) {
                throw new Exception(
                        "تعذر حفظ قاعدة البيانات الحالية"
                );
            }

            if (!temporaryFile.renameTo(databaseFile)) {

                if (oldFile.exists()) {
                    oldFile.renameTo(databaseFile);
                }

                throw new Exception(
                        "تعذر تثبيت النسخة الاحتياطية"
                );
            }

            if (!isValidDatabase(databaseFile)) {

                databaseFile.delete();

                if (oldFile.exists()) {
                    oldFile.renameTo(databaseFile);
                }

                throw new Exception(
                        "فشل التحقق من قاعدة البيانات بعد الاستعادة"
                );
            }

            if (oldFile.exists()) {
                oldFile.delete();
            }

            showMessage(
                    "تمت استعادة النسخة الاحتياطية بنجاح"
            );

        } catch (Exception e) {

            if (temporaryFile != null &&
                    temporaryFile.exists()) {
                temporaryFile.delete();
            }

            showError(e);
        }
    }

    private boolean isValidDatabase(File file) {

        if (file == null || !file.exists() ||
                file.length() == 0) {
            return false;
        }

        SQLiteDatabase db = null;

        try {

            db = SQLiteDatabase.openDatabase(
                    file.getAbsolutePath(),
                    null,
                    SQLiteDatabase.OPEN_READONLY
            );

            if (db.getVersion() != 1) {
                return false;
            }

            android.database.Cursor cursor =
                    db.rawQuery(
                            "PRAGMA integrity_check",
                            null
                    );

            try {
                if (!cursor.moveToFirst()) {
                    return false;
                }

                return "ok".equalsIgnoreCase(
                        cursor.getString(0)
                );

            } finally {
                cursor.close();
            }

        } catch (Exception e) {
            return false;

        } finally {
            if (db != null && db.isOpen()) {
                db.close();
            }
        }
    }

    private void copyStream(
            InputStream input,
            OutputStream output
    ) throws Exception {

        byte[] buffer = new byte[8192];
        int length;

        while ((length = input.read(buffer)) != -1) {
            output.write(buffer, 0, length);
        }
    }

    private void showMessage(String message) {

        Toast.makeText(
                context,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void showError(Exception e) {

        showMessage(
                "حدث خطأ: " + e.getMessage()
        );
    }
}
