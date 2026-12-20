
package com.ustadhpro.app;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.os.Environment;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.channels.FileChannel;

public class BackupHelper {

    private final Context context;
    private static final String DATABASE_NAME = "UstadhProPro.db";

    public BackupHelper(Context context) {
        this.context = context;
    }

    public File createBackup() throws IOException {
        File source = context.getDatabasePath(DATABASE_NAME);

        if (!source.exists()) {
            throw new IOException("قاعدة البيانات غير موجودة");
        }

        File directory = new File(
                context.getExternalFilesDir(
                        Environment.DIRECTORY_DOCUMENTS
                ),
                "UstadhPro/Backups"
        );

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("تعذر إنشاء مجلد النسخ");
        }

        File backup = new File(directory,
                "Backup_" + System.currentTimeMillis() + ".db");

        copyFile(source, backup);
        return backup;
    }

    public void restoreBackup(File backup) throws IOException {
        if (backup == null || !backup.exists()) {
            throw new IOException("النسخة غير موجودة");
        }

        File temporary = new File(
                context.getFilesDir(), "restore_temp.db"
        );

        copyFile(backup, temporary);

        SQLiteDatabase check = SQLiteDatabase.openDatabase(
                temporary.getPath(), null,
                SQLiteDatabase.OPEN_READONLY
        );

        int version;
        try {
            version = check.getVersion();
        } finally {
            check.close();
        }

        if (version != 1) {
            temporary.delete();
            throw new IOException("إصدار النسخة غير متوافق");
        }

        context.deleteDatabase(DATABASE_NAME);

        File destination = context.getDatabasePath(DATABASE_NAME);

        if (!destination.getParentFile().exists()
                && !destination.getParentFile().mkdirs()) {
            temporary.delete();
            throw new IOException("تعذر تجهيز مجلد قاعدة البيانات");
        }

        copyFile(temporary, destination);
        temporary.delete();
    }

    private void copyFile(File source, File destination)
            throws IOException {

        try (FileInputStream input = new FileInputStream(source);
             FileOutputStream output =
                     new FileOutputStream(destination);
             FileChannel in = input.getChannel();
             FileChannel out = output.getChannel()) {

            long position = 0;
            long size = in.size();

            while (position < size) {
                long copied = in.transferTo(
                        position, size - position, out
                );

                if (copied <= 0) {
                    throw new IOException("فشل نسخ الملف");
                }

                position += copied;
            }

            out.force(true);
        }
    }
}
