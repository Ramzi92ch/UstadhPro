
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
            throw new IOException("تعذر إنشاء مجلد النسخ الاحتياطي");
        }

        File backup = new File(
                directory,
                "UstadhPro_Backup_" +
                System.currentTimeMillis() + ".db"
        );

        copyFile(source, backup);

        return backup;
    }

    public void restoreBackup(File backup) throws IOException {
        if (backup == null || !backup.exists()) {
            throw new IOException("ملف النسخة الاحتياطية غير موجود");
        }

        File source = context.getDatabasePath(DATABASE_NAME);

        SQLiteDatabase existing =
                SQLiteDatabase.openDatabase(
                        source.getPath(),
                        null,
                        SQLiteDatabase.OPEN_READWRITE
                );

        existing.close();

        File temporary = new File(
                context.getFilesDir(),
                "restore_temp.db"
        );

        copyFile(backup, temporary);

        SQLiteDatabase check =
                SQLiteDatabase.openDatabase(
                        temporary.getPath(),
                        null,
                        SQLiteDatabase.OPEN_READONLY
                );

        try {
            if (!check.getVersionEquals(1)) {
                throw new IOException("إصدار قاعدة البيانات غير متوافق");
            }
        } finally {
            check.close();
        }

        File wal = new File(source.getPath() + "-wal");
        File shm = new File(source.getPath() + "-shm");

        if (wal.exists()) wal.delete();
        if (shm.exists()) shm.delete();

        copyFile(temporary, source);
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
