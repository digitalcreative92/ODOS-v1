package com.odos.discipulado;

import android.content.Context;
import java.io.InputStream;
import org.json.JSONArray;
import org.json.JSONObject;

/** Definición de un formato (secciones y campos) y los datos que el usuario ha escrito. */
final class FormModel {
    String id, title, subtitle, period;
    int color;
    JSONArray sections;
    JSONObject vals = new JSONObject();
    int quarter = 0;   // cuatrimestre (1-3) o serie (1-3)
    int year = 0;

    static String readAsset(Context c, String path) throws Exception {
        InputStream in = c.getAssets().open(path);
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        byte[] b = new byte[8192];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        in.close();
        return bo.toString("UTF-8");
    }

    static JSONArray all(Context c) throws Exception { return new JSONArray(readAsset(c, "formdefs.json")); }

    static FormModel load(Context c, String id) throws Exception {
        JSONArray a = all(c);
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.getJSONObject(i);
            if (!o.getString("id").equals(id)) continue;
            FormModel m = new FormModel();
            m.id = id;
            m.title = o.getString("title");
            m.subtitle = o.optString("subtitle", "");
            m.period = o.optString("period", "cuatri");
            m.color = android.graphics.Color.parseColor(o.optString("color", "#2540C8"));
            m.sections = o.getJSONArray("sections");
            String s = Store.data(c).getString("form_" + id, null);
            if (s != null) {
                try {
                    JSONObject st = new JSONObject(s);
                    m.quarter = st.optInt("q", 0);
                    m.year = st.optInt("y", 0);
                    JSONObject v = st.optJSONObject("v");
                    if (v != null) m.vals = v;
                } catch (Exception ignored) { }
            }
            return m;
        }
        throw new Exception("Formato no encontrado");
    }

    String get(String fid) { return vals.optString(fid, ""); }

    void set(String fid, String v) {
        try {
            if (v == null || v.isEmpty()) vals.remove(fid); else vals.put(fid, v);
        } catch (Exception ignored) { }
    }

    void save(Context c) {
        try {
            JSONObject st = new JSONObject();
            st.put("q", quarter);
            st.put("y", year);
            st.put("v", vals);
            Store.data(c).edit().putString("form_" + id, st.toString()).apply();
        } catch (Exception ignored) { }
    }

    void clear(Context c) {
        vals = new JSONObject();
        quarter = 0;
        year = 0;
        save(c);
    }

    String periodLabel() {
        if (quarter <= 0) return "";
        return period.equals("serie") ? "Serie " + quarter : (quarter == 1 ? "1er" : quarter == 2 ? "2do" : "3er") + " cuatrimestre";
    }
}
