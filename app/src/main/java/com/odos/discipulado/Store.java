package com.odos.discipulado;

import android.content.Context;
import android.content.SharedPreferences;
import java.io.File;
import java.security.MessageDigest;
import java.util.Map;
import org.json.JSONObject;

/** Almacenamiento local. La activación vive aparte y no entra en los respaldos. */
final class Store {
    static SharedPreferences act(Context c) { return c.getApplicationContext().getSharedPreferences("odos_activation", Context.MODE_PRIVATE); }
    static SharedPreferences data(Context c) { return c.getApplicationContext().getSharedPreferences("odos_data", Context.MODE_PRIVATE); }
    static SharedPreferences ui(Context c) { return c.getApplicationContext().getSharedPreferences("odos_ui", Context.MODE_PRIVATE); }

    private static File actFile(Context c) { return new File(c.getFilesDir(), ".odos_activated"); }

    static boolean isActivated(Context c) {
        return act(c).getBoolean("activated", false) || actFile(c).exists();
    }

    static boolean tryActivate(Context c, String code) {
        if (code == null) return false;
        String norm = code.trim().toUpperCase().replace(" ", "");
        if (norm.isEmpty()) return false;
        String h = sha(Codes.SALT + norm);
        for (String x : Codes.HASHES) {
            if (x.equals(h)) {
                act(c).edit().putBoolean("activated", true).commit();
                try { actFile(c).createNewFile(); } catch (Exception ignored) { }
                return true;
            }
        }
        return false;
    }

    static String sha(String s) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return ""; }
    }

    static String userName(Context c) { return data(c).getString("user_name", ""); }
    static String userRole(Context c) { return data(c).getString("user_role", ""); }
    static boolean registered(Context c) { return !userName(c).trim().isEmpty() && !userRole(c).isEmpty(); }

    /** Respaldo: datos del usuario, progreso, preferencias y formatos. Nunca la activación. */
    static String exportBackup(Context c) throws Exception {
        JSONObject root = new JSONObject();
        root.put("app", "ODOS Discipulado");
        root.put("version", 1);
        root.put("data", dump(data(c)));
        root.put("ui", dump(ui(c)));
        return root.toString();
    }

    private static JSONObject dump(SharedPreferences p) throws Exception {
        JSONObject o = new JSONObject();
        for (Map.Entry<String, ?> e : p.getAll().entrySet()) {
            Object v = e.getValue();
            JSONObject t = new JSONObject();
            if (v instanceof Boolean) { t.put("t", "b"); t.put("v", v); }
            else if (v instanceof Integer) { t.put("t", "i"); t.put("v", v); }
            else { t.put("t", "s"); t.put("v", String.valueOf(v)); }
            o.put(e.getKey(), t);
        }
        return o;
    }

    static void importBackup(Context c, String json) throws Exception {
        JSONObject root = new JSONObject(json);
        if (!"ODOS Discipulado".equals(root.optString("app"))) throw new Exception("Archivo no válido");
        load(data(c), root.getJSONObject("data"));
        load(ui(c), root.getJSONObject("ui"));
    }

    private static void load(SharedPreferences p, JSONObject o) throws Exception {
        SharedPreferences.Editor ed = p.edit();
        ed.clear();
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            String k = it.next();
            JSONObject t = o.getJSONObject(k);
            String ty = t.getString("t");
            if (ty.equals("b")) ed.putBoolean(k, t.getBoolean("v"));
            else if (ty.equals("i")) ed.putInt(k, t.getInt("v"));
            else ed.putString(k, t.getString("v"));
        }
        ed.commit();
    }
}
