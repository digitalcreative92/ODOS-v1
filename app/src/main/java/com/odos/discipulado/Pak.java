package com.odos.discipulado;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.FileInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.HashMap;

/** Lee imágenes empaquetadas: assets/packs/NOMBRE.pak (varias imágenes en un solo archivo). */
final class Pak {
    private static final HashMap<String, HashMap<String, long[]>> INDEX = new HashMap<>();

    private static synchronized HashMap<String, long[]> index(Context c, String pak) throws Exception {
        HashMap<String, long[]> m = INDEX.get(pak);
        if (m != null) return m;
        m = new HashMap<>();
        try (InputStream raw = c.getAssets().open("packs/" + pak + ".pak"); DataInputStream in = new DataInputStream(new java.io.BufferedInputStream(raw))) {
            int n = in.readInt();
            String[] names = new String[n];
            long[] lens = new long[n];
            long head = 4;
            for (int i = 0; i < n; i++) {
                int l = in.readUnsignedShort();
                byte[] nb = new byte[l];
                in.readFully(nb);
                names[i] = new String(nb, "UTF-8");
                lens[i] = in.readInt() & 0xFFFFFFFFL;
                head += 2 + l + 4;
            }
            long off = head;
            for (int i = 0; i < n; i++) { m.put(names[i], new long[]{off, lens[i]}); off += lens[i]; }
        }
        INDEX.put(pak, m);
        return m;
    }

    static Bitmap get(Context c, String pak, String entry) {
        for (int i = 1; i <= 12; i++) {
            String part = i == 1 ? pak : pak + "_" + i;
            try { c.getAssets().openFd("packs/" + part + ".pak").close(); } catch (Exception e) { break; }
            Bitmap b = getFrom(c, part, entry);
            if (b != null) return b;
        }
        return null;
    }

    private static Bitmap getFrom(Context c, String pak, String entry) {
        try {
            long[] e = index(c, pak).get(entry);
            if (e == null) return null;
            try (AssetFileDescriptor afd = c.getAssets().openFd("packs/" + pak + ".pak"); FileInputStream fis = afd.createInputStream()) {
                fis.getChannel().position(afd.getStartOffset() + e[0]);
                byte[] buf = new byte[(int) e[1]];
                int r = 0;
                while (r < buf.length) { int k = fis.read(buf, r, buf.length - r); if (k < 0) break; r += k; }
                return BitmapFactory.decodeByteArray(buf, 0, r);
            }
        } catch (Exception | OutOfMemoryError ex) { return null; }
    }
}
