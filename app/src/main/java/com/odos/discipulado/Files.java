package com.odos.discipulado;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfDocument;
import android.text.StaticLayout;
import android.text.TextPaint;
import org.json.JSONArray;
import org.json.JSONObject;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import androidx.core.content.FileProvider;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Generación de PDF, guardado en Descargas y compartir. */
final class Files {
    static String safe(String s) { return s.replaceAll("[^A-Za-z0-9]+", "_").replaceAll("^_+|_+$", ""); }
    static String dateStr() { return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date()); }
    static String timeStr() { return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date()); }
    static String stampName() { return new SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(new Date()); }

    static String footer(Context c) {
        String n = Store.userName(c), r = Store.userRole(c);
        return "Nombre: " + n + "  ·  Responsabilidad: " + r + "  ·  Fecha: " + dateStr() + "  ·  Hora: " + timeStr();
    }

    // ---- PDF generado desde los datos del formulario (A4) ----
    private static final int PW = 595, PH = 842, PM = 36;

    private static final class Pdf {
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page;
        Canvas cv;
        float y;
        int n = 0;
        final Context ctx;
        final FormModel m;
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final TextPaint tp = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        Pdf(Context c, FormModel m) { this.ctx = c; this.m = m; }

        void newPage() {
            if (page != null) { footer(); doc.finishPage(page); }
            n++;
            page = doc.startPage(new PdfDocument.PageInfo.Builder(PW, PH, n).create());
            cv = page.getCanvas();
            cv.drawColor(0xFFFFFFFF);
            y = n == 1 ? header() : PM;
        }

        float header() {
            p.setStyle(Paint.Style.FILL);
            p.setColor(m.color);
            cv.drawRect(0, 0, PW, 96, p);
            boolean light = Theme.lightColor(m.color);
            int on = light ? 0xFF22305E : 0xFFFFFFFF;
            tp.setColor(on);
            tp.setFakeBoldText(true);
            tp.setTextSize(26);
            cv.drawText(m.title, PM, 44, tp);
            tp.setFakeBoldText(false);
            tp.setTextSize(13);
            cv.drawText(m.subtitle, PM, 66, tp);
            try (InputStream in = ctx.getAssets().open("img/iglesia.png")) {
                Bitmap b = BitmapFactory.decodeStream(in);
                if (b != null) {
                    p.setColor(0xFFFFFFFF);
                    cv.drawRoundRect(new RectF(PW - PM - 62, 12, PW - PM + 2, 88), 10, 10, p);
                    cv.drawBitmap(b, null, new RectF(PW - PM - 54, 16, PW - PM - 6, 84), new Paint(Paint.FILTER_BITMAP_FLAG));
                }
            } catch (Exception ignored) { }
            tp.setColor(0xFF22305E);
            tp.setTextSize(10);
            tp.setFakeBoldText(true);
            cv.drawText("Iglesia Apostólica de la Fe en Cristo Jesús A.R.", PM, 118, tp);
            tp.setFakeBoldText(false);
            float yy = 118;
            String per = m.periodLabel();
            String line = (per.isEmpty() ? "" : (m.period.equals("serie") ? "Serie: " + m.quarter : "Cuatrimestre: " + per.replace(" cuatrimestre", "")))
                    + (m.year > 0 ? (per.isEmpty() ? "" : "     ") + "Año: " + m.year : "");
            if (!line.isEmpty()) { tp.setTextSize(12); tp.setFakeBoldText(true); cv.drawText(line, PM, yy + 20, tp); yy += 20; tp.setFakeBoldText(false); }
            return yy + 22;
        }

        void footer() {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(0.6f);
            p.setColor(0xFFBBBBBB);
            cv.drawLine(PM, PH - 34, PW - PM, PH - 34, p);
            tp.setColor(0xFF444444);
            tp.setFakeBoldText(false);
            float sz = 9;
            String ft = Files.footer(ctx);
            tp.setTextSize(sz);
            while (tp.measureText(ft) > PW - 2 * PM && sz > 5) { sz -= 0.5f; tp.setTextSize(sz); }
            cv.drawText(ft, PM, PH - 20, tp);
        }

        void ensure(float h) { if (y + h > PH - 46) newPage(); }

        void section(String title) {
            ensure(60);
            p.setStyle(Paint.Style.FILL);
            int tc = (0x2E << 24) | (m.color & 0xFFFFFF);
            p.setColor(tc);
            cv.drawRoundRect(new RectF(PM, y, PW - PM, y + 24), 8, 8, p);
            p.setColor(m.color);
            cv.drawRect(PM, y + 3, PM + 4, y + 21, p);
            tp.setColor(0xFF22305E);
            tp.setFakeBoldText(true);
            tp.setTextSize(12.5f);
            cv.drawText(title, PM + 12, y + 16.5f, tp);
            tp.setFakeBoldText(false);
            y += 32;
        }

        StaticLayout layout(String text, float width, float size) {
            tp.setTextSize(size);
            tp.setColor(0xFF0B2A6F);
            tp.setFakeBoldText(false);
            return StaticLayout.Builder.obtain(text, 0, text.length(), tp, (int) width).build();
        }

        void textField(String label, String val, boolean multi) {
            float lw = multi ? PW - 2 * PM : 150;
            float vw = PW - 2 * PM - (multi ? 0 : 156);
            tp.setColor(0xFF55627F);
            tp.setFakeBoldText(true);
            tp.setTextSize(10);
            if (multi) {
                ensure(60);
                cv.drawText(label, PM, y + 10, tp);
                y += 15;
                String v = val.isEmpty() ? " " : val;
                StaticLayout sl = layout(v, vw - 12, 11);
                float h = Math.max(36, sl.getHeight() + 12);
                ensure(h + 8);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.8f);
                p.setColor(0xFFB8C3DC);
                cv.drawRoundRect(new RectF(PM, y, PW - PM, y + h), 6, 6, p);
                cv.save();
                cv.translate(PM + 6, y + 6);
                sl.draw(cv);
                cv.restore();
                y += h + 10;
            } else {
                String v = val.isEmpty() ? " " : val;
                StaticLayout sl = layout(v, vw, 11);
                float h = Math.max(20, sl.getHeight() + 6);
                ensure(h + 6);
                tp.setColor(0xFF55627F);
                tp.setFakeBoldText(true);
                tp.setTextSize(10);
                cv.drawText(label.toUpperCase(Locale.ROOT) + ":", PM, y + 14, tp);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(0.8f);
                p.setColor(0xFF9AA7C4);
                cv.drawLine(PM + 156, y + h, PW - PM, y + h, p);
                cv.save();
                cv.translate(PM + 158, y + 2);
                sl.draw(cv);
                cv.restore();
                y += h + 8;
            }
        }

        void box(float x, float yy, boolean on) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(1.2f);
            p.setColor(0xFF22305E);
            cv.drawRect(x, yy, x + 12, yy + 12, p);
            if (on) {
                p.setStrokeWidth(2f);
                p.setColor(m.color == 0xFFF5B800 ? 0xFF22305E : m.color);
                cv.drawLine(x + 2, yy + 2, x + 10, yy + 10, p);
                cv.drawLine(x + 10, yy + 2, x + 2, yy + 10, p);
            }
        }

        void yesNo(String label, String val) {
            ensure(24);
            tp.setColor(0xFF22305E);
            tp.setFakeBoldText(false);
            tp.setTextSize(11);
            cv.drawText(label, PM, y + 11, tp);
            float x = PW - PM - 120;
            box(x, y, "Sí".equals(val));
            cv.drawText("Sí", x + 18, y + 11, tp);
            box(x + 60, y, "No".equals(val));
            cv.drawText("No", x + 78, y + 11, tp);
            y += 22;
        }

        void checks(java.util.List<String[]> items) {
            float colW = (PW - 2 * PM) / 3f;
            for (int i = 0; i < items.size(); i += 3) {
                ensure(24);
                for (int j = 0; j < 3 && i + j < items.size(); j++) {
                    float x = PM + j * colW;
                    box(x, y, "1".equals(items.get(i + j)[1]));
                    tp.setColor(0xFF22305E);
                    tp.setFakeBoldText(false);
                    tp.setTextSize(11);
                    cv.drawText(items.get(i + j)[0], x + 18, y + 11, tp);
                }
                y += 22;
            }
        }
    }

    static byte[] formPdf(Context c, FormModel m) throws Exception {
        Pdf d = new Pdf(c, m);
        d.newPage();
        for (int i = 0; i < m.sections.length(); i++) {
            JSONObject sec = m.sections.getJSONObject(i);
            d.section(sec.getString("title"));
            JSONArray fl = sec.getJSONArray("fields");
            java.util.ArrayList<String[]> checks = new java.util.ArrayList<>();
            for (int k = 0; k < fl.length(); k++) {
                JSONObject f = fl.getJSONObject(k);
                String type = f.optString("type", "text");
                String val = m.get(f.getString("id"));
                if (type.equals("check")) { checks.add(new String[]{f.getString("label"), val}); continue; }
                if (!checks.isEmpty()) { d.checks(checks); checks.clear(); }
                if (type.equals("yn")) d.yesNo(f.getString("label"), val);
                else d.textField(f.getString("label"), val, type.equals("multi"));
            }
            if (!checks.isEmpty()) d.checks(checks);
            d.y += 6;
        }
        d.footer();
        d.doc.finishPage(d.page);
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        d.doc.writeTo(bo);
        d.doc.close();
        return bo.toByteArray();
    }

    /** Guarda en la carpeta Descargas del teléfono. */
    static Uri saveToDownloads(Context c, String name, String mime, byte[] data) throws Exception {
        ContentValues cvv = new ContentValues();
        cvv.put(MediaStore.Downloads.DISPLAY_NAME, name);
        cvv.put(MediaStore.Downloads.MIME_TYPE, mime);
        cvv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
        Uri u = c.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cvv);
        if (u == null) throw new Exception("No se pudo crear el archivo");
        OutputStream os = c.getContentResolver().openOutputStream(u);
        os.write(data);
        os.close();
        return u;
    }

    static void share(Activity a, String name, String mime, byte[] data, String title) throws Exception {
        File dir = new File(a.getCacheDir(), "share");
        dir.mkdirs();
        File f = new File(dir, name);
        FileOutputStream fo = new FileOutputStream(f);
        fo.write(data);
        fo.close();
        Uri u = FileProvider.getUriForFile(a, "com.odos.discipulado.files", f);
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_STREAM, u);
        i.putExtra(Intent.EXTRA_SUBJECT, title);
        i.putExtra(Intent.EXTRA_TEXT, footer(a));
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        a.startActivity(Intent.createChooser(i, "Compartir"));
    }

    /** Abre el diálogo de impresión del sistema con el PDF. */
    static void print(Activity a, final String name, final byte[] data) {
        try {
            android.print.PrintManager pm = (android.print.PrintManager) a.getSystemService(Context.PRINT_SERVICE);
            pm.print(name, new android.print.PrintDocumentAdapter() {
                @Override public void onLayout(android.print.PrintAttributes o, android.print.PrintAttributes n,
                                               android.os.CancellationSignal c, LayoutResultCallback cb, android.os.Bundle b) {
                    if (c.isCanceled()) { cb.onLayoutCancelled(); return; }
                    cb.onLayoutFinished(new android.print.PrintDocumentInfo.Builder(name)
                            .setContentType(android.print.PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                            .setPageCount(android.print.PrintDocumentInfo.PAGE_COUNT_UNKNOWN).build(), true);
                }
                @Override public void onWrite(android.print.PageRange[] pages, android.os.ParcelFileDescriptor dest,
                                              android.os.CancellationSignal c, WriteResultCallback cb) {
                    try {
                        OutputStream os = new FileOutputStream(dest.getFileDescriptor());
                        os.write(data);
                        os.flush();
                        cb.onWriteFinished(new android.print.PageRange[]{android.print.PageRange.ALL_PAGES});
                    } catch (Exception e) { cb.onWriteFailed(e.getMessage()); }
                }
            }, null);
        } catch (Exception e) {
            android.widget.Toast.makeText(a, "No se pudo abrir la impresión.", android.widget.Toast.LENGTH_LONG).show();
        }
    }
}
