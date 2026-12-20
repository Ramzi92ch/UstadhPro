
package com.ustadhpro.app;

import android.content.Context;
import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

public class ExportHelper {

    private final Context context;

    public ExportHelper(Context context) {
        this.context = context.getApplicationContext();
    }

    // إنشاء مجلد خاص بالتقارير
    private File getExportDirectory() throws IOException {

        File directory = new File(
                context.getExternalFilesDir(
                        Environment.DIRECTORY_DOCUMENTS
                ),
                "UstadhPro"
        );

        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("تعذر إنشاء مجلد التقارير");
        }

        return directory;
    }

    // تصدير تقرير مالي إلى CSV لفتحه في Excel
    public File exportCSV(
            String title,
            String[] headers,
            String[][] rows) throws IOException {

        File file = new File(
                getExportDirectory(),
                "UstadhPro_Report_" + System.currentTimeMillis() + ".csv"
        );

        try (OutputStreamWriter writer =
                     new OutputStreamWriter(
                             new FileOutputStream(file),
                             StandardCharsets.UTF_8);
             BufferedWriter buffered = new BufferedWriter(writer)) {

            // BOM لدعم العربية في Excel
            buffered.write('\uFEFF');

            buffered.write(escape(title));
            buffered.newLine();
            buffered.newLine();

            writeRow(buffered, headers);

            if (rows != null) {
                for (String[] row : rows) {
                    writeRow(buffered, row);
                }
            }
        }

        return file;
    }

    private void writeRow(
            BufferedWriter writer,
            String[] values) throws IOException {

        if (values == null) {
            writer.newLine();
            return;
        }

        for (int i = 0; i < values.length; i++) {

            if (i > 0) {
                writer.write(",");
            }

            writer.write(escape(values[i]));
        }

        writer.newLine();
    }

    private String escape(String value) {

        if (value == null) {
            return "\"\"";
        }

        String safe = value.replace("\"", "\"\"");

        return "\"" + safe + "\"";
    }

    // إنشاء تقرير PDF
    public File exportPDF(
            String title,
            String[] headers,
            String[][] rows) throws IOException {

        android.graphics.pdf.PdfDocument document =
                new android.graphics.pdf.PdfDocument();

        android.graphics.Paint paint =
                new android.graphics.Paint(
                        android.graphics.Paint.ANTI_ALIAS_FLAG
                );

        paint.setTextSize(14);
        paint.setColor(android.graphics.Color.BLACK);

        int pageNumber = 1;
        int y = 60;

        android.graphics.pdf.PdfDocument.PageInfo pageInfo =
                new android.graphics.pdf.PdfDocument.PageInfo.Builder(
                        595, 842, pageNumber
                ).create();

        android.graphics.pdf.PdfDocument.Page page =
                document.startPage(pageInfo);

        android.graphics.Canvas canvas = page.getCanvas();

        paint.setTextSize(18);
        canvas.drawText("Ustadh Pro", 40, y, paint);

        y += 35;

        paint.setTextSize(14);
        canvas.drawText(title, 40, y, paint);

        y += 35;

        paint.setTextSize(10);

        if (headers != null) {
            for (String header : headers) {
                canvas.drawText(
                        header == null ? "" : header,
                        40, y, paint
                );
                y += 20;
            }
        }

        if (rows != null) {
            for (String[] row : rows) {

                if (y > 790) {
                    document.finishPage(page);

                    pageNumber++;

                    pageInfo =
                            new android.graphics.pdf.PdfDocument.PageInfo.Builder(
                                    595, 842, pageNumber
                            ).create();

                    page = document.startPage(pageInfo);
                    canvas = page.getCanvas();
                    y = 50;
                }

                if (row != null) {
                    StringBuilder line = new StringBuilder();

                    for (String cell : row) {
                        if (line.length() > 0) {
                            line.append(" | ");
                        }

                        line.append(cell == null ? "" : cell);
                    }

                    canvas.drawText(
                            line.toString(),
                            40, y, paint
                    );
                }

                y += 20;
            }
        }

        document.finishPage(page);

        File file = new File(
                getExportDirectory(),
                "UstadhPro_Report_" + System.currentTimeMillis() + ".pdf"
        );

        try (FileOutputStream output =
                     new FileOutputStream(file)) {

            document.writeTo(output);
        } finally {
            document.close();
        }

        return file;
    }
}
