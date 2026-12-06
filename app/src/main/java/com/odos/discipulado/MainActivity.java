package com.odos.discipulado;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {

    static final String CREATOR = "Oscar Roberto Osorio Garcia";
    static final String EMAIL = "digitalcreative92@gmail.com";
    static final String PHONE = "937-169-4092";
    static final String PHONE_INTL = "529371694092";
    static final String[] ROLES = {"Miembro", "Hijo espiritual", "Padre espiritual", "Asistente", "Líder", "Supervisor", "Ministro", "Pastor"};
    static final String[] ROLE_ICONS = {"person", "sprout", "people2", "clipboard", "flag", "shield", "book", "crown"};
    static final int[] ROLE_COLORS = {0xFFD8B25A, 0xFF4F9B72, 0xFF4C7FC0, 0xFF8466B5, 0xFFC4605A, 0xFF4AA3B8, 0xFF4F9B72, 0xFFC98550};
    static final int REQ_RESTORE = 77;
    static final int ROYAL = 0xFF3F5BA9;
    static final String[] PH_NAMES = {"Ganar", "Consolidar", "Discipular"};
    static final String[] PH_CODES = {"G", "C", "D"};
    static final String[] PH_SUB = {"Acércate y conoce a Jesús", "Afirma tu fe y tu lugar en la iglesia", "Fórmate para guiar a otros"};
    static final int[] PH_COLORS = {0xFFD8B25A, 0xFF5FA67E, 0xFF5A96CC};
    static final String[] PH_ICONS = {"person_plus", "sprout", "people"};

    abstract class Screen {
        abstract View build();
        void onLeave() { }
        boolean tab() { return false; }
    }

    private final ArrayList<Screen> stack = new ArrayList<>();
    private FrameLayout root;
    private JSONObject content;
    private JSONArray manual = new JSONArray();
    private Screen lastShown;
    private boolean forceAnim;
    private final HashMap<String, Bitmap> iconCache = new HashMap<>();

    // ------------------------------------------------------------------ ciclo de vida

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Theme.load(this);
        root = new FrameLayout(this);
        setContentView(root);
        try { content = new JSONObject(FormModel.readAsset(this, "content.json")); } catch (Exception e) { content = new JSONObject(); }
        try { manual = new JSONArray(FormModel.readAsset(this, "manual.json")); } catch (Exception e) { manual = new JSONArray(); }
        push(new Splash());
    }

    @Override public void onBackPressed() {
        Screen top = stack.get(stack.size() - 1);
        if (stack.size() > 1) pop();
        else if (top.tab() && !(top instanceof Menu)) replaceAll(new Menu());
        else finish();
    }

    @Override protected void onPause() {
        super.onPause();
        if (!stack.isEmpty()) stack.get(stack.size() - 1).onLeave();
    }

    void push(Screen s) { stack.add(s); show(); }
    void pop() { if (stack.size() > 1) { stack.remove(stack.size() - 1).onLeave(); show(); } }
    void replaceAll(Screen s) { stack.clear(); stack.add(s); show(); }

    void show() {
        setStatus(Theme.background());
        root.removeAllViews();
        root.setBackgroundColor(Theme.background());
        Screen top = stack.get(stack.size() - 1);
        View v = top.build();
        addPress(v);
        root.addView(v, new FrameLayout.LayoutParams(-1, -1));
        if (top != lastShown || forceAnim) {
            v.setAlpha(0f);
            v.setTranslationY(dp(16));
            v.animate().alpha(1f).translationY(0f).setDuration(230).start();
        }
        lastShown = top;
        forceAnim = false;
    }

    /** Efecto táctil suave en todo lo que se puede tocar. */
    void addPress(View v) {
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) addPress(g.getChildAt(i));
        }
        if (v.hasOnClickListeners() && !(v instanceof EditText)) {
            v.setOnTouchListener((x, e) -> {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) x.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90).start();
                else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(130).start();
                return false;
            });
        }
    }

    void setStatus(int color) {
        getWindow().setStatusBarColor(color);
        int f = getWindow().getDecorView().getSystemUiVisibility();
        if (Theme.lightColor(color)) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR; else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        getWindow().getDecorView().setSystemUiVisibility(f);
    }

    // ------------------------------------------------------------------ utilidades de interfaz

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    TextView tv(String s, float sp, boolean bold, int color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp * Theme.scale());
        t.setTypeface(Theme.typeface(bold));
        t.setTextColor(color);
        return t;
    }

    GradientDrawable rr(int color, int radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    GradientDrawable outline(int fill, int stroke, int radiusDp) {
        GradientDrawable g = rr(fill, radiusDp);
        g.setStroke(dp(2), stroke);
        return g;
    }

    GradientDrawable grad(int c1, int c2, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{c1, c2});
        g.setCornerRadius(dp(radiusDp));
        return g;
    }

    GradientDrawable oval(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        return g;
    }

    ImageView icon(String name, int sizeDp, int tint) {
        Bitmap b = iconCache.get(name);
        if (b == null) { b = asset("icons/" + name + ".png"); iconCache.put(name, b); }
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(b);
        iv.setColorFilter(tint, PorterDuff.Mode.SRC_IN);
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp)));
        return iv;
    }

    /** Círculo o cuadro redondeado de color con un icono dentro. */
    View iconBox(String name, int boxDp, int bg, int tint, boolean circle) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(circle ? oval(bg) : rr(bg, 14));
        ImageView iv = icon(name, boxDp * 55 / 100, tint);
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(boxDp * 55 / 100), dp(boxDp * 55 / 100));
        p.gravity = Gravity.CENTER;
        f.addView(iv, p);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(boxDp), dp(boxDp)));
        return f;
    }

    Button btn(String s, int color, View.OnClickListener l) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(s);
        b.setTextColor(Theme.onColor(color));
        b.setBackground(grad(color, color, 14));
        b.setTypeface(Theme.typeface(true));
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15 * Theme.scale());
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        b.setOnClickListener(l);
        return b;
    }

    /** Botón con icono. filled: relleno de color; si no, contorno. */
    LinearLayout iconBtn(String ic, String text, int color, boolean filled, View.OnClickListener l) {
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(13), dp(14), dp(13));
        int fg = filled ? Theme.onColor(color) : color;
        b.setBackground(filled ? rr(color, 14) : outline(Theme.card(), color, 14));
        b.addView(icon(ic, 22, fg));
        TextView t = tv(text, 15, true, fg);
        t.setPadding(dp(8), 0, 0, 0);
        b.addView(t);
        b.setOnClickListener(l);
        return b;
    }

    TextView chip(String s, boolean sel, View.OnClickListener l) {
        TextView t = tv(s, 14, sel, sel ? Theme.onColor(Theme.accent()) : Theme.fg());
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(12), dp(10), dp(12), dp(10));
        t.setBackground(sel ? rr(Theme.accent(), 20) : outline(Theme.card(), Theme.line(), 20));
        t.setOnClickListener(l);
        return t;
    }

    LinearLayout.LayoutParams lp(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout.LayoutParams wlp(float weight, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, weight);
        p.setMargins(dp(l), dp(t), dp(r), dp(b));
        return p;
    }

    LinearLayout vbox() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout hbox() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }

    LinearLayout card() {
        LinearLayout c = vbox();
        c.setBackground(outline(Theme.card(), Theme.line(), 16));
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        return c;
    }

    /** Barra de progreso redondeada. */
    View bar(float frac, int color) {
        LinearLayout track = hbox();
        track.setBackground(rr(Theme.tint(color, 0.18f), 8));
        View fill = new View(this);
        fill.setBackground(grad(color, Theme.tint(color, 0.75f), 8));
        float f = Math.max(0f, Math.min(1f, frac));
        track.addView(fill, new LinearLayout.LayoutParams(0, -1, f));
        View rest = new View(this);
        track.addView(rest, new LinearLayout.LayoutParams(0, -1, 1f - f));
        track.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(12)));
        return track;
    }

    /** Pantalla secundaria con barra superior de color y contenido desplazable. */
    View page(String title, int color, View body) {
        setStatus(color);
        LinearLayout col = vbox();
        col.setBackgroundColor(Theme.background());
        LinearLayout bar = hbox();
        bar.setBackgroundColor(color);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int on = Theme.onColor(color);
        if (stack.size() > 1) {
            FrameLayout back = new FrameLayout(this);
            ImageView bi = icon("back", 24, on);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(bi, bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
        } else {
            bar.setPadding(dp(16), 0, 0, 0);
        }
        TextView t = tv(title, 19, true, on);
        t.setMaxLines(2);
        bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        col.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        bar.setMinimumHeight(dp(56));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        if (body.getParent() == null) sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        return col;
    }

    /** Pantalla de sección con encabezado grande de color (icono, título y subtítulo). */
    View bigPage(String title, String sub, String ic, int color, View body) {
        setStatus(color);
        int on = Theme.onColor(color);
        LinearLayout col = vbox();
        col.setBackgroundColor(Theme.background());
        LinearLayout head = vbox();
        float r = dp(26);
        GradientDrawable hg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{color, Theme.tint(color, 0.82f) | 0xFF000000});
        hg.setCornerRadii(new float[]{0, 0, 0, 0, r, r, r, r});
        head.setBackground(hg);
        head.setGravity(Gravity.CENTER_HORIZONTAL);
        head.setPadding(dp(8), dp(6), dp(8), dp(18));
        FrameLayout back = new FrameLayout(this);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
        bp.gravity = Gravity.CENTER;
        back.addView(icon("back", 24, on), bp);
        back.setOnClickListener(v -> onBackPressed());
        head.addView(back, new LinearLayout.LayoutParams(dp(48), dp(48)));
        ((LinearLayout.LayoutParams) back.getLayoutParams()).gravity = Gravity.START;
        head.addView(icon(ic, 44, on));
        TextView t = tv(title, 22, true, on);
        t.setGravity(Gravity.CENTER);
        head.addView(t, lp(-2, -2, 12, 8, 12, 0));
        if (sub != null && !sub.isEmpty()) {
            TextView st = tv(sub, 13, false, on);
            st.setGravity(Gravity.CENTER);
            st.setAlpha(0.9f);
            head.addView(st, lp(-2, -2, 16, 4, 16, 0));
        }
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        if (body.getParent() == null) sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        return col;
    }

    LinearLayout padded() {
        LinearLayout l = vbox();
        l.setPadding(dp(16), dp(16), dp(16), dp(24));
        return l;
    }

    void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    Bitmap asset(String path) {
        if (path.startsWith("icons/")) return Pak.get(this, "icons", path.substring(6));
        if (path.startsWith("docs/")) { String[] q = path.split("/"); return Pak.get(this, q[1], q[2]); }
        try (InputStream in = getAssets().open(path)) { return BitmapFactory.decodeStream(in); } catch (Exception | OutOfMemoryError e) { return null; }
    }

    ImageView logo(int heightDp) {
        ImageView iv = new ImageView(this);
        iv.setImageBitmap(asset("img/logo.png"));
        iv.setAdjustViewBounds(true);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        iv.setLayoutParams(new LinearLayout.LayoutParams(-2, dp(heightDp)));
        return iv;
    }

    TextView link(String s, View.OnClickListener l) {
        TextView t = tv(s, 15, true, Theme.accent());
        t.setPaintFlags(t.getPaintFlags() | Paint.UNDERLINE_TEXT_FLAG);
        t.setPadding(0, dp(4), 0, dp(4));
        t.setOnClickListener(l);
        return t;
    }

    /** Pantalla principal con barra de navegación inferior. sel: 0 inicio, 1 avances, 2 donación, 3 ajustes. */
    View tabPage(int sel, View body) {
        setStatus(Theme.background());
        LinearLayout col = vbox();
        col.setBackgroundColor(Theme.background());
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        sv.addView(body);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout nav = hbox();
        nav.setBackgroundColor(Theme.card());
        nav.setElevation(dp(10));
        nav.setPadding(dp(6), dp(6), dp(6), dp(6));
        String[] ic = {"home", "chart", "heart", "gear"};
        String[] lb = {"Inicio", "Mis avances", "Donación", "Ajustes"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            boolean s = i == sel;
            LinearLayout it = vbox();
            it.setGravity(Gravity.CENTER);
            it.setPadding(dp(4), dp(8), dp(4), dp(8));
            if (s) it.setBackground(rr(Theme.tint(Theme.accent(), 0.14f), 18));
            int c = s ? Theme.accent() : Theme.muted();
            ImageView iv = icon(ic[i], 24, c);
            it.addView(iv);
            TextView t = tv(lb[i], 11, s, c);
            t.setGravity(Gravity.CENTER);
            it.addView(t);
            it.setOnClickListener(v -> {
                if (idx == sel) return;
                if (idx == 0) replaceAll(new Menu());
                else if (idx == 1) replaceAll(new Progress());
                else if (idx == 2) replaceAll(new Donation());
                else replaceAll(new SettingsHome());
            });
            nav.addView(it, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        col.addView(nav, new LinearLayout.LayoutParams(-1, -2));
        return col;
    }

    View tabHeader(String ic, String title) {
        LinearLayout h = hbox();
        h.setGravity(Gravity.CENTER_VERTICAL);
        if (!(stack.get(stack.size() - 1) instanceof Menu)) {
            FrameLayout bk = new FrameLayout(this);
            bk.setBackground(oval(Theme.tint(Theme.accent(), 0.14f)));
            FrameLayout.LayoutParams bkp = new FrameLayout.LayoutParams(dp(22), dp(22));
            bkp.gravity = Gravity.CENTER;
            bk.addView(icon("back", 22, Theme.accent()), bkp);
            bk.setOnClickListener(v -> onBackPressed());
            LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(dp(44), dp(44));
            bl.setMargins(0, 0, dp(10), 0);
            h.addView(bk, bl);
        }
        h.addView(iconBox(ic, 46, Theme.accent(), Theme.onColor(Theme.accent()), false));
        TextView t = tv(title, 22, true, Theme.fg());
        t.setPadding(dp(12), 0, 0, 0);
        h.addView(t);
        h.setLayoutParams(lp(-1, -2, 0, 0, 0, 14));
        return h;
    }

    /** Encabezado de sección: cuadro de color con icono, título y subtítulo. */
    View banner(String title, String sub, String ic, int c1) {
        LinearLayout b = hbox();
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setPadding(dp(14), dp(14), dp(14), dp(14));
        b.setBackground(rr(Theme.tint(c1, 0.16f), 18));
        b.addView(iconBox(ic, 62, c1, Theme.onColor(c1), false));
        LinearLayout tx = vbox();
        TextView t = tv(title, 19, true, Theme.fg());
        tx.addView(t);
        TextView s = tv(sub, 13, false, Theme.muted());
        tx.addView(s);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(14), 0, 0, 0);
        b.addView(tx, p);
        b.setLayoutParams(lp(-1, -2, 0, 0, 0, 12));
        return b;
    }

    /** Fila de documento con icono, título, subtítulo y flecha. */
    View row(String ic, int color, String title, String sub, boolean done, View.OnClickListener l) {
        LinearLayout r = hbox();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(12), dp(12), dp(12), dp(12));
        r.setBackground(outline(Theme.card(), Theme.line(), 14));
        r.addView(iconBox(ic, 44, Theme.tint(color, 0.18f), color == 0xFFD8B25A ? 0xFFB88700 : color, false));
        LinearLayout tx = vbox();
        tx.addView(tv(title, 15, true, Theme.fg()));
        if (sub != null) tx.addView(tv(sub, 12, false, Theme.muted()));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(12), 0, dp(8), 0);
        r.addView(tx, p);
        if (done) { ImageView ck = icon("check", 20, 0xFF4F9B72); r.addView(ck); }
        ImageView ch = icon("chevron", 18, Theme.muted());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(18), dp(18));
        cp.setMargins(dp(8), 0, 0, 0);
        r.addView(ch, cp);
        r.setOnClickListener(l);
        r.setLayoutParams(lp(-1, -2, 0, 0, 0, 8));
        return r;
    }

    // ------------------------------------------------------------------ contacto

    void email(String subject, String body) {
        Intent i = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:"));
        i.putExtra(Intent.EXTRA_EMAIL, new String[]{EMAIL});
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.putExtra(Intent.EXTRA_TEXT, body);
        try { startActivity(i); } catch (Exception e) { toast("No se encontró una aplicación de correo."); }
    }

    void whatsapp(String msg) {
        Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + PHONE_INTL + "?text=" + Uri.encode(msg)));
        try { startActivity(i); } catch (Exception e) { toast("No se pudo abrir WhatsApp."); }
    }

    String who() { return "Mi nombre: " + Store.userName(this) + " · Responsabilidad: " + Store.userRole(this); }

    /** Tarjeta con los datos del creador (correo y WhatsApp táctiles). */
    View contactBlock() {
        LinearLayout c = card();
        LinearLayout r1 = hbox();
        r1.setGravity(Gravity.CENTER_VERTICAL);
        r1.addView(iconBox("person", 40, Theme.tint(Theme.accent(), 0.15f), Theme.accent(), true));
        LinearLayout t1 = vbox();
        t1.addView(tv("Creador de la app", 12, false, Theme.muted()));
        t1.addView(tv(CREATOR, 16, true, Theme.fg()));
        r1.addView(t1, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t1.getLayoutParams()).weight = 1f;
        c.addView(r1, lp(-1, -2, 0, 0, 0, 12));
        LinearLayout r2 = hbox();
        r2.setGravity(Gravity.CENTER_VERTICAL);
        r2.addView(iconBox("mail", 40, 0xFF4C7FC0, 0xFFFFFFFF, true));
        LinearLayout t2 = vbox();
        t2.addView(tv("Correo electrónico", 12, false, Theme.muted()));
        t2.addView(link(EMAIL, v -> email("ODOS Discipulado", "")));
        r2.addView(t2, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t2.getLayoutParams()).weight = 1f;
        c.addView(r2, lp(-1, -2, 0, 0, 0, 12));
        LinearLayout r3 = hbox();
        r3.setGravity(Gravity.CENTER_VERTICAL);
        r3.addView(iconBox("phone", 40, 0xFF4F9B72, 0xFFFFFFFF, true));
        LinearLayout t3 = vbox();
        t3.addView(tv("Teléfono y WhatsApp", 12, false, Theme.muted()));
        t3.addView(link(PHONE + "  ·  Escribir por WhatsApp", v -> whatsapp("Hola, quiero comunicarme sobre ODOS Discipulado.")));
        r3.addView(t3, lp(0, -2, 12, 0, 0, 0));
        ((LinearLayout.LayoutParams) t3.getLayoutParams()).weight = 1f;
        c.addView(r3);
        return c;
    }

    // ------------------------------------------------------------------ 1. Inicio

    class Splash extends Screen {
        View build() {
            setStatus(0xFFFFFFFF);
            LinearLayout outer = vbox();
            outer.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0xFFFFFFFF, 0xFFE3EEFB}));
            ScrollView sv = new ScrollView(MainActivity.this);
            LinearLayout col = vbox();
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(dp(22), dp(24), dp(22), dp(10));
            col.addView(logo(190));
            TextView t = tv("Proceso de Discipulado", 22, true, 0xFF22305E);
            t.setGravity(Gravity.CENTER);
            col.addView(t, lp(-2, -2, 0, 6, 0, 0));
            TextView sub = tv("Ganar  •  Consolidar  •  Discipular", 14, false, 0xFF55627F);
            sub.setTypeface(Typeface.create("sans-serif", Typeface.ITALIC));
            sub.setGravity(Gravity.CENTER);
            col.addView(sub, lp(-2, -2, 0, 2, 0, 16));

            LinearLayout a = vbox();
            a.setBackground(outline(0xFFFFFFFF, 0xFFD9E2F2, 18));
            a.setPadding(dp(16), dp(16), dp(16), dp(16));
            if (!Store.isActivated(MainActivity.this)) {
                LinearLayout h = hbox();
                h.setGravity(Gravity.CENTER);
                h.addView(icon("key", 26, ROYAL));
                TextView ht = tv("Activar aplicación", 18, true, 0xFF22305E);
                ht.setPadding(dp(8), 0, 0, 0);
                h.addView(ht);
                a.addView(h);
                LinearLayout f = hbox();
                f.setGravity(Gravity.CENTER_VERTICAL);
                f.setBackground(outline(0xFFF4F7FC, 0xFFC9D4EA, 10));
                f.setPadding(dp(10), 0, dp(10), 0);
                f.addView(icon("lock", 20, 0xFF55627F));
                final EditText code = new EditText(MainActivity.this);
                code.setHint("Código de activación");
                code.setSingleLine(true);
                code.setBackground(null);
                code.setTextColor(0xFF22305E);
                code.setHintTextColor(0xFF8A94AD);
                code.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
                f.addView(code, lp(0, -2, 8, 0, 0, 0));
                ((LinearLayout.LayoutParams) code.getLayoutParams()).weight = 1f;
                a.addView(f, lp(-1, -2, 0, 12, 0, 10));
                a.addView(btn("Activar y continuar", ROYAL, v -> {
                    if (Store.tryActivate(MainActivity.this, code.getText().toString())) { toast("¡Aplicación activada!"); show(); }
                    else toast("Código no válido. Verifícalo o solicítalo al creador.");
                }), lp(-1, -2, 0, 0, 0, 0));
            } else {
                LinearLayout h = hbox();
                h.setGravity(Gravity.CENTER);
                h.addView(icon("check", 24, 0xFF4F9B72));
                TextView ok = tv("Aplicación activada", 17, true, 0xFF4F9B72);
                ok.setPadding(dp(8), 0, 0, 0);
                h.addView(ok);
                a.addView(h, lp(-1, -2, 0, 0, 0, 12));
                a.addView(btn("Entrar", ROYAL, v -> {
                    if (Store.registered(MainActivity.this)) replaceAll(new Menu()); else replaceAll(new Register(true));
                }), lp(-1, dp(52), 0, 0, 0, 0));
            }
            col.addView(a, lp(-1, -2, 0, 0, 0, 14));

            TextView ct = tv("Contactos", 16, true, 0xFF22305E);
            ct.setGravity(Gravity.CENTER);
            col.addView(ct, lp(-1, -2, 0, 0, 0, 8));
            LinearLayout m = hbox();
            m.setGravity(Gravity.CENTER_VERTICAL);
            m.addView(icon("mail", 24, 0xFF4C7FC0));
            TextView mt = tv(EMAIL, 15, false, 0xFF22305E);
            mt.setPadding(dp(10), dp(8), 0, dp(8));
            m.addView(mt);
            m.setOnClickListener(v -> email("ODOS Discipulado", ""));
            col.addView(m, lp(-2, -2, 0, 0, 0, 0));
            LinearLayout w = hbox();
            w.setGravity(Gravity.CENTER_VERTICAL);
            w.addView(iconBox("phone", 26, 0xFF4F9B72, 0xFFFFFFFF, true));
            TextView wt = tv(PHONE, 15, false, 0xFF22305E);
            wt.setPadding(dp(10), dp(8), 0, dp(8));
            w.addView(wt);
            w.setOnClickListener(v -> whatsapp("Hola, quiero comunicarme sobre ODOS Discipulado."));
            col.addView(w, lp(-2, -2, 0, 0, 0, 0));
            sv.addView(col);
            outer.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
            TextView by = tv("App por: " + CREATOR, 14, true, 0xFF22305E);
            by.setTypeface(Typeface.create("sans-serif", Typeface.BOLD_ITALIC));
            by.setGravity(Gravity.CENTER);
            by.setPadding(0, dp(8), 0, dp(14));
            outer.addView(by, new LinearLayout.LayoutParams(-1, -2));
            return outer;
        }
    }

    // ------------------------------------------------------------------ 2. Registro

    class Register extends Screen {
        final boolean first;
        String role = Store.userRole(MainActivity.this);
        String name = Store.userName(MainActivity.this);
        Register(boolean first) { this.first = first; }
        View build() {
            LinearLayout col = padded();
            LinearLayout intro = hbox();
            intro.setGravity(Gravity.CENTER_VERTICAL);
            intro.setBackground(rr(Theme.tint(Theme.accent(), 0.12f), 18));
            intro.setPadding(dp(14), dp(14), dp(14), dp(14));
            intro.addView(iconBox("person", 60, Theme.accent(), Theme.onColor(Theme.accent()), true));
            LinearLayout tx = vbox();
            tx.addView(tv("¿Quién usará la aplicación?", 17, true, Theme.fg()));
            tx.addView(tv("Estos datos se incluirán al descargar o compartir archivos.", 13, false, Theme.muted()));
            intro.addView(tx, lp(0, -2, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) tx.getLayoutParams()).weight = 1f;
            col.addView(intro, lp(-1, -2, 0, 0, 0, 16));

            col.addView(tv("Nombre", 16, true, Theme.fg()));
            LinearLayout f = hbox();
            f.setGravity(Gravity.CENTER_VERTICAL);
            f.setBackground(outline(Theme.card(), Theme.line(), 12));
            f.setPadding(dp(12), dp(2), dp(12), dp(2));
            f.addView(icon("person", 22, Theme.muted()));
            final EditText et = new EditText(MainActivity.this);
            et.setHint("Escribe tu nombre");
            et.setText(name);
            et.setSingleLine(true);
            et.setBackground(null);
            et.setTextColor(Theme.fg());
            et.setHintTextColor(Theme.muted());
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            f.addView(et, lp(0, -2, 10, 0, 0, 0));
            ((LinearLayout.LayoutParams) et.getLayoutParams()).weight = 1f;
            col.addView(f, lp(-1, -2, 0, 6, 0, 16));

            col.addView(tv("Responsabilidad", 16, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 6));
            LinearLayout row = null;
            for (int i = 0; i < ROLES.length; i++) {
                if (i % 2 == 0) { row = hbox(); col.addView(row, lp(-1, -2, 0, 0, 0, 8)); }
                final String r = ROLES[i];
                boolean sel = r.equals(role);
                int c = ROLE_COLORS[i];
                LinearLayout tile = hbox();
                tile.setGravity(Gravity.CENTER_VERTICAL);
                tile.setPadding(dp(10), dp(12), dp(10), dp(12));
                GradientDrawable g = rr(Theme.tint(c, 0.16f), 14);
                if (sel) g.setStroke(dp(3), Theme.accent());
                tile.setBackground(g);
                tile.addView(icon(ROLE_ICONS[i], 26, c == 0xFFD8B25A ? 0xFFB88700 : c));
                TextView lt = tv(r, 14, true, Theme.fg());
                lt.setPadding(dp(10), 0, 0, 0);
                tile.addView(lt);
                tile.setOnClickListener(v -> { name = et.getText().toString(); role = r; show(); });
                row.addView(tile, wlp(1f, i % 2 == 0 ? 0 : 5, 0, i % 2 == 0 ? 5 : 0, 0));
            }
            col.addView(btn(first ? "Guardar y entrar" : "Guardar", Theme.accent(), v -> {
                String n = et.getText().toString().trim();
                if (n.isEmpty()) { toast("Escribe tu nombre."); return; }
                if (role.isEmpty()) { toast("Selecciona tu responsabilidad."); return; }
                Store.data(MainActivity.this).edit().putString("user_name", n).putString("user_role", role).commit();
                if (first) replaceAll(new Menu()); else { toast("Datos guardados."); pop(); }
            }), lp(-1, dp(54), 0, 14, 0, 0));
            return page(first ? "Datos del usuario" : "Mi perfil", Theme.accent(), col);
        }
    }

    // ------------------------------------------------------------------ 3. Menú principal

    // Progreso del manual: una lección = una unidad.
    int lessonsTotal() { return manual.length(); }

    boolean isDone(int i) { return Store.data(this).getBoolean("done_" + i, false); }

    ArrayList<Integer> inPhase(int p) {
        ArrayList<Integer> r = new ArrayList<>();
        for (int i = 0; i < manual.length(); i++) if (PH_CODES[p].equals(manual.optJSONObject(i).optString("ph"))) r.add(i);
        return r;
    }

    int phaseDone(int p) {
        int n = 0;
        for (int i : inPhase(p)) if (isDone(i)) n++;
        return n;
    }

    int lessonsDone() {
        int n = 0;
        for (int i = 0; i < manual.length(); i++) if (isDone(i)) n++;
        return n;
    }

    int nextPending() {
        for (int i = 0; i < manual.length(); i++) if (!isDone(i)) return i;
        return -1;
    }

    int phaseOf(int lessonIdx) {
        String c = manual.optJSONObject(lessonIdx).optString("ph");
        for (int p = 0; p < 3; p++) if (PH_CODES[p].equals(c)) return p;
        return 0;
    }

    int[] style(String key) {
        switch (key) {
            case "manual": return new int[]{0xFFD8B25A, 0xFFE8CF8A};
            case "mep": return new int[]{0xFF4F9B72, 0xFF8CC5A6};
            case "anuario": return new int[]{0xFF8466B5, 0xFFB3A0D4};
            case "padres": return new int[]{0xFF4C7FC0, 0xFF86AEDD};
            case "adn": return new int[]{0xFFC98550, 0xFFE0A877};
            case "pap": return new int[]{0xFF5C7C9E, 0xFF8FB0CC};
            default: return new int[]{0xFFC4605A, 0xFFF2789F};
        }
    }

    String sIcon(String key) {
        switch (key) {
            case "manual": return "book";
            case "mep": return "calendar";
            case "anuario": return "notebook";
            case "padres": return "people";
            case "adn": return "mountain";
            case "pap": return "docedit";
            default: return "heart";
        }
    }

    View progressCard() {
        int done = lessonsDone(), tot = Math.max(1, lessonsTotal());
        int pct = Math.round(done * 100f / tot);
        LinearLayout c = card();
        LinearLayout r = hbox();
        r.addView(tv("Mi Proceso de Discipulado", 16, true, Theme.fg()), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(tv(pct + "%", 17, true, Theme.accent()));
        c.addView(r);
        c.addView(tv(done + " de " + tot + " lecciones completadas", 12, false, Theme.muted()), lp(-2, -2, 0, 2, 0, 8));
        c.addView(bar(done / (float) tot, Theme.accent()));
        c.setOnClickListener(v -> replaceAll(new Progress()));
        return c;
    }

    class Menu extends Screen {
        boolean tab() { return true; }
        View build() {
            LinearLayout col = padded();
            LinearLayout top = hbox();
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(new View(MainActivity.this), new LinearLayout.LayoutParams(dp(40), dp(40)));
            LinearLayout mid = vbox();
            mid.setGravity(Gravity.CENTER_HORIZONTAL);
            mid.addView(logo(92));
            TextView pd = tv("Proceso de Discipulado", 15, true, Theme.fg());
            pd.setTypeface(Typeface.create("sans-serif", Typeface.BOLD_ITALIC));
            mid.addView(pd);
            top.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            FrameLayout gear = new FrameLayout(MainActivity.this);
            ImageView gi = icon("gear", 26, Theme.fg());
            FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(dp(26), dp(26));
            gp.gravity = Gravity.CENTER;
            gear.addView(gi, gp);
            gear.setOnClickListener(v -> replaceAll(new SettingsHome()));
            top.addView(gear, new LinearLayout.LayoutParams(dp(40), dp(40)));
            col.addView(top, lp(-1, -2, 0, 0, 0, 10));

            LinearLayout wc = hbox();
            wc.setGravity(Gravity.CENTER_VERTICAL);
            wc.setBackground(outline(Theme.card(), Theme.line(), 18));
            wc.setPadding(dp(14), dp(12), dp(14), dp(12));
            wc.addView(iconBox("person", 58, Theme.tint(Theme.accent(), 0.15f), Theme.accent(), true));
            LinearLayout tx = vbox();
            tx.addView(tv("¡Bienvenido!", 20, true, Theme.fg()));
            tx.addView(tv(Store.userName(MainActivity.this), 15, false, Theme.fg()));
            LinearLayout chipRow = hbox();
            chipRow.setGravity(Gravity.CENTER_VERTICAL);
            chipRow.setBackground(rr(Theme.tint(Theme.accent(), 0.14f), 14));
            chipRow.setPadding(dp(10), dp(4), dp(12), dp(4));
            chipRow.addView(icon("people2", 16, Theme.accent()));
            TextView rt = tv(Store.userRole(MainActivity.this), 13, true, Theme.accent());
            rt.setPadding(dp(6), 0, 0, 0);
            chipRow.addView(rt);
            tx.addView(chipRow, lp(-2, -2, 0, 4, 0, 0));
            wc.addView(tx, lp(0, -2, 12, 0, 0, 0));
            ((LinearLayout.LayoutParams) tx.getLayoutParams()).weight = 1f;
            ImageView ed = icon("pencil", 22, Theme.muted());
            wc.addView(ed);
            wc.setOnClickListener(v -> push(new Register(false)));
            col.addView(wc, lp(-1, -2, 0, 0, 0, 10));
            col.addView(progressCard(), lp(-1, -2, 0, 0, 0, 12));

            String[] keys = {"manual", "mep", "anuario", "padres", "pap"};
            String[] names = {"Manual de Discipulado", "MEP y Planeación", "Anuario", "Manual del Padre Espiritual", "Papelería y hojas para rellenar"};
            for (int i = 0; i < keys.length; i += 2) {
                LinearLayout row = hbox();
                for (int j = 0; j < 2 && i + j < keys.length; j++) {
                    final String k = keys[i + j];
                    boolean last = i + j == keys.length - 1 && keys.length % 2 == 1;
                    View tl = tile(names[i + j], sIcon(k), style(k), () -> {
                        if (k.equals("pap")) push(new FormsList());
                        else if (k.equals("manual")) push(new ManualHome());
                        else push(new Section(k));
                    });
                    if (last) row.addView(tl, wlp(1f, 0, 0, 0, 0));
                    else row.addView(tl, wlp(1f, j == 0 ? 0 : 5, 0, j == 0 ? 5 : 0, 0));
                }
                col.addView(row, lp(-1, -2, 0, 0, 0, 10));
            }

            LinearLayout q = hbox();
            q.addView(quick("Contacto", "phone", 0xFF4F9B72, () -> push(new Contact())), wlp(1f, 0, 0, 4, 0));
            q.addView(quick("Ayuda y sugerencias", "chat", 0xFF8466B5, () -> push(new Help())), wlp(1f, 4, 0, 4, 0));
            q.addView(quick("Respaldo manual", "database", 0xFF4C7FC0, () -> push(new Backup())), wlp(1f, 4, 0, 0, 0));
            col.addView(q, lp(-1, -2, 0, 2, 0, 10));
            col.addView(tv("Recuerda hacer respaldos periódicos: la app no guarda tu información en internet.", 12, false, Theme.muted()));
            return tabPage(0, col);
        }

        View tile(String title, String ic, int[] st, Runnable r) {
            int fg = Theme.onColor(st[0]);
            LinearLayout t = hbox();
            t.setGravity(Gravity.CENTER_VERTICAL);
            t.setBackground(grad(st[0], st[1], 18));
            t.setPadding(dp(12), dp(14), dp(10), dp(14));
            t.setMinimumHeight(dp(92));
            t.addView(icon(ic, 34, fg));
            TextView tt = tv(title, 14, true, fg);
            tt.setPadding(dp(10), 0, dp(4), 0);
            t.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
            FrameLayout ch = new FrameLayout(MainActivity.this);
            ch.setBackground(oval(Theme.tint(0xFFFFFFFF, 0.85f)));
            ImageView ci = icon("chevron", 14, st[0] == 0xFFD8B25A ? 0xFF9A7200 : st[0]);
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(14), dp(14));
            cp.gravity = Gravity.CENTER;
            ch.addView(ci, cp);
            t.addView(ch, new LinearLayout.LayoutParams(dp(26), dp(26)));
            t.setOnClickListener(v -> r.run());
            return t;
        }

        View quick(String label, String ic, int color, Runnable r) {
            LinearLayout q = vbox();
            q.setGravity(Gravity.CENTER_HORIZONTAL);
            q.setBackground(outline(Theme.card(), Theme.line(), 16));
            q.setPadding(dp(6), dp(12), dp(6), dp(12));
            q.addView(iconBox(ic, 42, color, 0xFFFFFFFF, true));
            TextView t = tv(label, 12, true, Theme.fg());
            t.setGravity(Gravity.CENTER);
            q.addView(t, lp(-2, -2, 0, 6, 0, 0));
            q.setOnClickListener(v -> r.run());
            return q;
        }
    }

    // ------------------------------------------------------------------ 4. Secciones

    JSONObject doc(String key) { return content.optJSONObject(key); }
    int Color_parse(String s) { try { return android.graphics.Color.parseColor(s); } catch (Exception e) { return Theme.accent(); } }

    String subtitle(String key) {
        switch (key) {
            case "manual": return "Guía de estudio y formación para el proceso de discipulado.";
            case "mep": return "Reuniones, planeación y 59 temas para líderes.";
            case "anuario": return "Temas de énfasis pastoral, administrativo y misionológico.";
            case "padres": return "Entrenamiento para padres espirituales en 5 capítulos.";
            default: return "Plenarias del taller para líderes celulares.";
        }
    }

    class Section extends Screen {
        final String key;
        Section(String key) { this.key = key; }
        View build() {
            JSONObject d = doc(key);
            JSONArray groups = d.optJSONArray("groups");
            int[] st = style(key);
            LinearLayout col = padded();
            final ArrayList<JSONObject> flat = new ArrayList<>();
            for (int gx = 0; gx < groups.length(); gx++) {
                JSONArray its = groups.optJSONObject(gx).optJSONArray("items");
                for (int k = 0; k < its.length(); k++) flat.add(its.optJSONObject(k));
            }
            for (int gx = 0; gx < groups.length(); gx++) {
                JSONObject g = groups.optJSONObject(gx);
                int gc = Color_parse(g.optString("color"));
                JSONArray items = g.optJSONArray("items");
                LinearLayout gh = hbox();
                gh.setGravity(Gravity.CENTER_VERTICAL);
                gh.setBackground(rr(Theme.tint(gc, 0.18f), 14));
                gh.setPadding(dp(14), dp(10), dp(14), dp(10));
                View mark = new View(MainActivity.this);
                mark.setBackground(rr(gc, 3));
                gh.addView(mark, new LinearLayout.LayoutParams(dp(5), dp(24)));
                TextView ht = tv(g.optString("title"), 16, true, Theme.fg());
                ht.setPadding(dp(10), 0, 0, 0);
                gh.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
                gh.addView(tv(items.length() + (items.length() == 1 ? " tema" : " temas"), 12, false, Theme.muted()));
                col.addView(gh, lp(-1, -2, 0, gx == 0 ? 0 : 10, 0, 8));
                for (int i = 0; i < items.length(); i++) {
                    final JSONObject it = items.optJSONObject(i);
                    String sub = it.optString("sub", "");
                    String mins = it.optInt("min", 1) + " min de lectura";
                    sub = sub.isEmpty() ? mins : sub + " · " + mins;
                    final int pos = flat.indexOf(it);
                    final int gcol = gc;
                    col.addView(row("book", gc, it.optString("title"), sub, false,
                            v -> push(new Lesson(key, flat, pos, gcol))));
                }
            }
            return bigPage(d.optString("title"), subtitle(key), sIcon(key), st[0], col);
        }
    }

    // ------------------------------------------------------------------ 4b. Manual de Discipulado (Ganar · Consolidar · Discipular)

    String phaseSub(int p) {
        int tot = inPhase(p).size();
        return Math.round(phaseDone(p) * 100f / Math.max(1, tot)) + "% completado";
    }

    class ManualHome extends Screen {
        View build() {
            LinearLayout col = padded();
            int nx = nextPending();
            if (nx >= 0) {
                final int p = phaseOf(nx);
                JSONObject l = manual.optJSONObject(nx);
                int c = PH_COLORS[p];
                int fg = Theme.onColor(c);
                LinearLayout cd = vbox();
                cd.setBackground(grad(c, mix(c, 0xFFFFFFFF, 0.25f), 18));
                cd.setPadding(dp(16), dp(14), dp(16), dp(14));
                cd.addView(tv("Continuar donde vas", 12, false, fg));
                cd.addView(tv(l.optString("ti"), 18, true, fg), lp(-1, -2, 0, 2, 0, 0));
                cd.addView(tv(PH_NAMES[p] + " · Semana " + l.optInt("wk"), 12, false, fg));
                cd.setOnClickListener(v -> push(new ManualLesson(nx)));
                col.addView(cd, lp(-1, -2, 0, 0, 0, 14));
            }
            col.addView(tv("Elige tu fase", 18, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 8));
            for (int p = 0; p < 3; p++) {
                final int ph = p;
                int c = PH_COLORS[p];
                int fg = Theme.onColor(c);
                int tot = inPhase(p).size();
                float frac = phaseDone(p) / (float) Math.max(1, tot);
                LinearLayout cd = vbox();
                cd.setBackground(grad(c, mix(c, 0xFFFFFFFF, 0.25f), 18));
                cd.setPadding(dp(16), dp(14), dp(16), dp(14));
                LinearLayout top = hbox();
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(icon(PH_ICONS[p], 34, fg));
                LinearLayout tx = vbox();
                tx.addView(tv(PH_NAMES[p], 22, true, fg));
                tx.addView(tv(PH_SUB[p], 13, false, fg));
                top.addView(tx, lp(0, -2, 12, 0, 0, 0));
                ((LinearLayout.LayoutParams) tx.getLayoutParams()).weight = 1f;
                cd.addView(top);
                LinearLayout track = hbox();
                track.setBackground(rr(Theme.tint(fg, 0.25f), 8));
                View fill = new View(MainActivity.this);
                fill.setBackground(rr(fg, 8));
                track.addView(fill, new LinearLayout.LayoutParams(0, -1, Math.max(0.0001f, frac)));
                track.addView(new View(MainActivity.this), new LinearLayout.LayoutParams(0, -1, Math.max(0.0001f, 1f - frac)));
                cd.addView(track, lp(-1, dp(9), 0, 10, 0, 0));
                cd.addView(tv(phaseDone(p) + " de " + tot + " lecciones · " + phaseSub(p), 12, false, fg), lp(-2, -2, 0, 6, 0, 0));
                cd.setOnClickListener(v -> push(new PhaseScreen(ph)));
                col.addView(cd, lp(-1, -2, 0, 0, 0, 10));
            }
            return bigPage("Manual de Discipulado", "Lecciones semana a semana, con notas y avance.", "book", style("manual")[0], col);
        }
    }

    View lessonRow(final int idx, int color) {
        JSONObject l = manual.optJSONObject(idx);
        boolean done = isDone(idx);
        LinearLayout r = hbox();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(12), dp(12), dp(12), dp(12));
        r.setBackground(outline(Theme.card(), Theme.line(), 14));
        FrameLayout dot = new FrameLayout(this);
        GradientDrawable g = oval(done ? color : 0x00000000);
        g.setStroke(dp(2), done ? color : Theme.muted());
        dot.setBackground(g);
        if (done) {
            FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(14), dp(14));
            cp.gravity = Gravity.CENTER;
            dot.addView(icon("check", 14, Theme.onColor(color)), cp);
        }
        r.addView(dot, new LinearLayout.LayoutParams(dp(24), dp(24)));
        LinearLayout tx = vbox();
        tx.addView(tv(l.optString("ti"), 15, true, Theme.fg()));
        String me = l.optString("me");
        tx.addView(tv(me.isEmpty() ? "Lección" : me, 12, false, Theme.muted()));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f);
        p.setMargins(dp(12), 0, dp(8), 0);
        r.addView(tx, p);
        r.addView(icon("chevron", 18, Theme.muted()));
        r.setOnClickListener(v -> push(new ManualLesson(idx)));
        r.setLayoutParams(lp(-1, -2, 0, 0, 0, 8));
        return r;
    }

    class PhaseScreen extends Screen {
        final int p;
        PhaseScreen(int p) { this.p = p; }
        View build() {
            int c = PH_COLORS[p];
            LinearLayout col = padded();
            ArrayList<Integer> ids = inPhase(p);
            int lastStage = -1, lastWeek = -1;
            for (int idx : ids) {
                JSONObject l = manual.optJSONObject(idx);
                int sn = l.optInt("sn"), wk = l.optInt("wk");
                if (sn != lastStage) {
                    lastStage = sn;
                    lastWeek = -1;
                    int wmin = 99, wmax = 0;
                    for (int j : ids) {
                        JSONObject o = manual.optJSONObject(j);
                        if (o.optInt("sn") == sn) { wmin = Math.min(wmin, o.optInt("wk")); wmax = Math.max(wmax, o.optInt("wk")); }
                    }
                    LinearLayout sh = vbox();
                    sh.setBackground(rr(Theme.tint(c, 0.20f), 14));
                    sh.setPadding(dp(14), dp(10), dp(14), dp(10));
                    sh.addView(tv("Etapa " + sn + ": " + l.optString("st"), 17, true, Theme.fg()));
                    sh.addView(tv("Semanas " + wmin + " a " + wmax, 12, false, Theme.muted()));
                    col.addView(sh, lp(-1, -2, 0, col.getChildCount() == 0 ? 0 : 10, 0, 6));
                }
                if (wk != lastWeek) {
                    lastWeek = wk;
                    LinearLayout wh = hbox();
                    wh.setGravity(Gravity.CENTER_VERTICAL);
                    View mk = new View(MainActivity.this);
                    mk.setBackground(rr(c, 3));
                    wh.addView(mk, new LinearLayout.LayoutParams(dp(5), dp(18)));
                    TextView wt = tv("Semana " + wk, 15, true, Theme.fg());
                    wt.setPadding(dp(8), 0, 0, 0);
                    wh.addView(wt);
                    col.addView(wh, lp(-1, -2, 2, 6, 0, 6));
                }
                col.addView(lessonRow(idx, c));
            }
            return bigPage(PH_NAMES[p], PH_SUB[p] + " · " + phaseSub(p), PH_ICONS[p], c, col);
        }
    }

    /** Texto con marcas de negrita/cursiva ⟦b⟧ ⟦i⟧ convertido a texto con estilo. */
    CharSequence rich(String s) {
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
        final String B1 = "⟦b⟧", B2 = "⟦/b⟧", I1 = "⟦i⟧", I2 = "⟦/i⟧";
        int bs = -1, is = -1, i = 0;
        while (i < s.length()) {
            if (s.startsWith(B1, i)) { bs = sb.length(); i += B1.length(); }
            else if (s.startsWith(B2, i)) {
                if (bs >= 0 && sb.length() > bs) sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), bs, sb.length(), 0);
                bs = -1; i += B2.length();
            } else if (s.startsWith(I1, i)) { is = sb.length(); i += I1.length(); }
            else if (s.startsWith(I2, i)) {
                if (is >= 0 && sb.length() > is) sb.setSpan(new android.text.style.StyleSpan(Typeface.ITALIC), is, sb.length(), 0);
                is = -1; i += I2.length();
            } else { sb.append(s.charAt(i)); i++; }
        }
        return sb;
    }

    class ManualLesson extends Screen {
        int idx;
        ScrollView sv;
        View progress;
        int savedY = -1;
        ManualLesson(int idx) { this.idx = idx; }
        String skey() { return "mscroll_" + idx; }

        View build() {
            final JSONObject l = manual.optJSONObject(idx);
            final int p = phaseOf(idx);
            final int color = PH_COLORS[p];
            final int tone = deep(color);
            final int on = Theme.onColor(color);
            setStatus(color);
            LinearLayout col = vbox();
            col.setBackgroundColor(Theme.background());
            LinearLayout bar = hbox();
            bar.setBackgroundColor(color);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout back = new FrameLayout(MainActivity.this);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(icon("back", 24, on), bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
            bar.addView(tv(PH_NAMES[p] + " · Semana " + l.optInt("wk"), 17, true, on), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView minus = tv("A−", 16, true, on);
            minus.setGravity(Gravity.CENTER);
            minus.setOnClickListener(v -> resize(-1));
            bar.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(56)));
            TextView plus = tv("A+", 19, true, on);
            plus.setGravity(Gravity.CENTER);
            plus.setOnClickListener(v -> resize(1));
            bar.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(56)));
            col.addView(bar, new LinearLayout.LayoutParams(-1, dp(56)));
            LinearLayout track = hbox();
            track.setBackgroundColor(Theme.tint(color, 0.25f));
            progress = new View(MainActivity.this);
            progress.setBackgroundColor(tone);
            track.addView(progress, new LinearLayout.LayoutParams(0, -1));
            col.addView(track, new LinearLayout.LayoutParams(-1, dp(4)));

            sv = new ScrollView(MainActivity.this);
            sv.setFillViewport(true);
            sv.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
            LinearLayout body = vbox();
            body.setPadding(dp(16), dp(16), dp(16), dp(28));

            LinearLayout head = vbox();
            head.setBackground(grad(color, mix(color, 0xFFFFFFFF, 0.25f), 18));
            head.setPadding(dp(16), dp(14), dp(16), dp(16));
            String meta = "Semana " + l.optInt("wk") + " · " + l.optString("st");
            if (!l.optString("me").isEmpty()) meta += " · " + l.optString("me");
            head.addView(tv(meta, 12, true, on));
            TextView ti = tv(l.optString("ti"), 24, true, on);
            ti.setLineSpacing(dp(2), 1f);
            head.addView(ti, lp(-1, -2, 0, 4, 0, 0));
            if (!l.optString("im").isEmpty()) head.addView(tv("Imparte " + l.optString("im"), 13, false, on), lp(-1, -2, 0, 4, 0, 0));
            body.addView(head, lp(-1, -2, 0, 0, 0, 12));

            String verse = l.optString("v");
            if (!verse.isEmpty()) body.addView(quote(verse, color), lp(-1, -2, 0, 0, 0, 12));

            JSONArray blocks = l.optJSONArray("b");
            boolean first = true;
            for (int i = 0; blocks != null && i < blocks.length(); i++) {
                Object o = blocks.opt(i);
                if (o instanceof JSONObject) {
                    TextView h = tv(((JSONObject) o).optString("t"), 18, true, Theme.fg());
                    h.setLineSpacing(dp(2), 1f);
                    LinearLayout hh = hbox();
                    View mk = new View(MainActivity.this);
                    mk.setBackground(rr(color, 3));
                    hh.addView(mk, new LinearLayout.LayoutParams(dp(5), -1));
                    h.setPadding(dp(10), 0, 0, 0);
                    hh.addView(h, new LinearLayout.LayoutParams(0, -2, 1f));
                    body.addView(hh, lp(-1, -2, 0, first ? 4 : 18, 0, 8));
                } else {
                    String t = String.valueOf(o);
                    if (t.startsWith("•")) {
                        LinearLayout row = hbox();
                        View dot = new View(MainActivity.this);
                        dot.setBackground(oval(tone));
                        row.addView(dot, lp(dp(7), dp(7), 2, 10, 10, 0));
                        row.addView(para(t.replaceFirst("^•\\s*", "")), new LinearLayout.LayoutParams(0, -2, 1f));
                        body.addView(row, lp(-1, -2, 6, 2, 0, 6));
                    } else body.addView(para(t), lp(-1, -2, 0, 0, 0, 12));
                }
                first = false;
            }

            body.addView(tv("Mis notas", 18, true, Theme.fg()), lp(-1, -2, 0, 20, 0, 6));
            final EditText nt = new EditText(MainActivity.this);
            nt.setText(Store.data(MainActivity.this).getString("note_" + idx, ""));
            nt.setHint("Escribe lo que Dios te habló en esta lección…");
            nt.setHintTextColor(Theme.muted());
            nt.setTextColor(Theme.fg());
            nt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * Theme.scale());
            nt.setTypeface(Theme.typeface(false));
            nt.setMinLines(4);
            nt.setGravity(Gravity.TOP);
            nt.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            nt.setBackground(outline(Theme.card(), Theme.line(), 12));
            nt.setPadding(dp(12), dp(10), dp(12), dp(10));
            nt.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence c, int a, int b, int d) { }
                @Override public void onTextChanged(CharSequence c, int a, int b, int d) { }
                @Override public void afterTextChanged(android.text.Editable e) {
                    Store.data(MainActivity.this).edit().putString("note_" + idx, e.toString()).apply();
                }
            });
            body.addView(nt, new LinearLayout.LayoutParams(-1, -2));

            final boolean done = isDone(idx);
            body.addView(iconBtn(done ? "check" : "calendar", done ? "Completada (toca para desmarcar)" : "Marcar como completada",
                    PH_COLORS[p] == 0xFFD8B25A ? 0xFF4F9B72 : tone, done, v -> {
                        Store.data(MainActivity.this).edit().putBoolean("done_" + idx, !done).commit();
                        savedY = sv.getScrollY();
                        show();
                    }), lp(-1, -2, 0, 16, 0, 0));

            ArrayList<Integer> ids = inPhase(p);
            int pos = ids.indexOf(idx);
            LinearLayout nav = hbox();
            if (pos > 0) {
                final int prev = ids.get(pos - 1);
                nav.addView(iconBtn("back", "Anterior", tone, false, v -> go(prev)), wlp(1f, 0, 0, 4, 0));
            }
            if (pos < ids.size() - 1) {
                final int next = ids.get(pos + 1);
                nav.addView(iconBtn("chevron", "Siguiente", tone, true, v -> go(next)), wlp(1f, 4, 0, 0, 0));
            }
            body.addView(nav, lp(-1, -2, 0, 12, 0, 0));
            sv.addView(body);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
            sv.getViewTreeObserver().addOnScrollChangedListener(() -> updateProgress());
            final int target = savedY >= 0 ? savedY : Store.data(MainActivity.this).getInt(skey(), 0);
            savedY = -1;
            sv.post(() -> { sv.scrollTo(0, target); updateProgress(); });
            return col;
        }

        TextView para(String t) {
            TextView p = new TextView(MainActivity.this);
            p.setText(rich(t));
            p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * Theme.scale());
            p.setTypeface(Theme.typeface(false));
            p.setTextColor(Theme.fg());
            p.setLineSpacing(dp(4), 1f);
            p.setTextIsSelectable(true);
            return p;
        }

        View quote(String t, int color) {
            LinearLayout box = hbox();
            box.setBackground(rr(Theme.tint(color, 0.16f), 12));
            View bar = new View(MainActivity.this);
            bar.setBackground(rr(color, 3));
            box.addView(bar, new LinearLayout.LayoutParams(dp(5), -1));
            TextView q = para(t);
            q.setTypeface(Typeface.create(Theme.typeface(false), Typeface.ITALIC));
            q.setPadding(dp(12), dp(10), dp(12), dp(10));
            box.addView(q, new LinearLayout.LayoutParams(0, -2, 1f));
            return box;
        }

        void updateProgress() {
            if (sv == null || sv.getChildCount() == 0 || progress == null) return;
            int range = sv.getChildAt(0).getHeight() - sv.getHeight();
            float f = range <= 0 ? 1f : Math.min(1f, Math.max(0f, sv.getScrollY() / (float) range));
            LinearLayout.LayoutParams lpp = (LinearLayout.LayoutParams) progress.getLayoutParams();
            lpp.width = Math.round(f * getResources().getDisplayMetrics().widthPixels);
            progress.setLayoutParams(lpp);
        }

        void resize(int d) {
            int n = Math.max(0, Math.min(Theme.SIZE_SCALE.length - 1, Theme.size + d));
            if (n == Theme.size) return;
            Theme.size = n;
            Theme.save(MainActivity.this);
            savedY = sv != null ? sv.getScrollY() : -1;
            show();
        }

        void go(int n) {
            save();
            idx = n;
            savedY = -1;
            Store.data(MainActivity.this).edit().putInt(skey(), 0).commit();
            forceAnim = true;
            show();
        }

        void save() { if (sv != null) Store.data(MainActivity.this).edit().putInt(skey(), sv.getScrollY()).commit(); }
        @Override void onLeave() { save(); }
    }

    // ------------------------------------------------------------------ 5. Lecciones (texto nativo)

    private final HashMap<String, JSONObject> lessonCache = new HashMap<>();

    JSONArray lessonBlocks(String doc, int start, int end) {
        try {
            JSONObject o = lessonCache.get(doc);
            if (o == null) { o = new JSONObject(FormModel.readAsset(this, "lessons/" + doc + ".json")); lessonCache.put(doc, o); }
            JSONArray a = o.optJSONArray(start + "-" + end);
            return a != null ? a : new JSONArray();
        } catch (Exception e) { return new JSONArray(); }
    }

    /** Color de texto legible a partir de un color de sección (oscurece los claros). */
    int deep(int c) { if (Theme.dark()) return mix(c, 0xFFFFFFFF, 0.35f); return Theme.lightColor(c) ? mix(c, 0xFF000000, 0.55f) : c; }

    int mix(int a, int b, float t) {
        int r = Math.round(android.graphics.Color.red(a) * (1 - t) + android.graphics.Color.red(b) * t);
        int g = Math.round(android.graphics.Color.green(a) * (1 - t) + android.graphics.Color.green(b) * t);
        int bl = Math.round(android.graphics.Color.blue(a) * (1 - t) + android.graphics.Color.blue(b) * t);
        return android.graphics.Color.rgb(r, g, bl);
    }

    class Lesson extends Screen {
        final String doc;
        final ArrayList<JSONObject> all;
        int idx;
        final int color;
        ScrollView sv;
        View progress;
        int savedY = -1;
        Lesson(String doc, ArrayList<JSONObject> all, int idx, int color) {
            this.doc = doc; this.all = all; this.idx = idx; this.color = color;
        }
        JSONObject it() { return all.get(idx); }
        String skey() { return "scroll_" + doc + "_" + it().optInt("start") + "_" + it().optInt("end"); }

        View build() {
            final JSONObject item = it();
            final int tone = deep(color);
            setStatus(color);
            LinearLayout col = vbox();
            col.setBackgroundColor(Theme.background());
            LinearLayout bar = hbox();
            bar.setBackgroundColor(color);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            int on = Theme.onColor(color);
            FrameLayout back = new FrameLayout(MainActivity.this);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(icon("back", 24, on), bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
            TextView t = tv(item.optString("title"), 17, true, on);
            t.setSingleLine(true);
            t.setEllipsize(android.text.TextUtils.TruncateAt.END);
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView minus = tv("A−", 16, true, on);
            minus.setGravity(Gravity.CENTER);
            minus.setOnClickListener(v -> resize(-1));
            bar.addView(minus, new LinearLayout.LayoutParams(dp(44), dp(56)));
            TextView plus = tv("A+", 19, true, on);
            plus.setGravity(Gravity.CENTER);
            plus.setOnClickListener(v -> resize(1));
            bar.addView(plus, new LinearLayout.LayoutParams(dp(44), dp(56)));
            col.addView(bar, new LinearLayout.LayoutParams(-1, dp(56)));

            LinearLayout track = hbox();
            track.setBackgroundColor(Theme.tint(color, 0.25f));
            progress = new View(MainActivity.this);
            progress.setBackgroundColor(tone);
            track.addView(progress, new LinearLayout.LayoutParams(0, -1));
            col.addView(track, new LinearLayout.LayoutParams(-1, dp(4)));

            sv = new ScrollView(MainActivity.this);
            sv.setFillViewport(true);
            LinearLayout body = vbox();
            body.setPadding(dp(18), dp(18), dp(18), dp(28));

            LinearLayout head = vbox();
            head.setBackground(rr(Theme.tint(color, 0.16f), 18));
            head.setPadding(dp(16), dp(14), dp(16), dp(14));
            head.addView(tv(item.optString("title"), 12, true, tone));
            String sub = item.optString("sub", "");
            if (!sub.isEmpty()) head.addView(tv(sub, 20, true, Theme.fg()), lp(-2, -2, 0, 2, 0, 0));
            LinearLayout meta = hbox();
            meta.setGravity(Gravity.CENTER_VERTICAL);
            meta.addView(icon("book", 16, Theme.muted()));
            TextView mt = tv("Lectura de " + item.optInt("min", 1) + " min", 12, false, Theme.muted());
            mt.setPadding(dp(6), 0, 0, 0);
            meta.addView(mt);
            head.addView(meta, lp(-2, -2, 0, 6, 0, 0));
            body.addView(head, lp(-1, -2, 0, 0, 0, 6));

            JSONArray blocks = lessonBlocks(it().optString("doc", doc), item.optInt("start"), item.optInt("end"));
            for (int i = 0; i < blocks.length(); i++) {
                JSONObject b = blocks.optJSONObject(i);
                if (b != null) addBlock(body, b, tone);
            }
            if (blocks.length() == 0) body.addView(tv("Esta lección no tiene texto disponible.", 16, false, Theme.muted()));

            LinearLayout nav = hbox();
            if (idx > 0) nav.addView(iconBtn("back", "Anterior", tone, false, v -> go(idx - 1)), wlp(1f, 0, 0, 4, 0));
            if (idx < all.size() - 1) nav.addView(iconBtn("chevron", "Siguiente", tone, true, v -> go(idx + 1)), wlp(1f, 4, 0, 0, 0));
            body.addView(nav, lp(-1, -2, 0, 12, 0, 0));
            sv.addView(body);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

            sv.getViewTreeObserver().addOnScrollChangedListener(() -> updateProgress());
            final int target = savedY >= 0 ? savedY : Store.data(MainActivity.this).getInt(skey(), 0);
            savedY = -1;
            sv.post(() -> { sv.scrollTo(0, target); updateProgress(); });
            return col;
        }

        void updateProgress() {
            if (sv == null || sv.getChildCount() == 0 || progress == null) return;
            int range = sv.getChildAt(0).getHeight() - sv.getHeight();
            float f = range <= 0 ? 1f : Math.min(1f, Math.max(0f, sv.getScrollY() / (float) range));
            LinearLayout.LayoutParams p = (LinearLayout.LayoutParams) progress.getLayoutParams();
            p.width = Math.round(f * getResources().getDisplayMetrics().widthPixels);
            progress.setLayoutParams(p);
        }

        void resize(int d) {
            int n = Math.max(0, Math.min(Theme.SIZE_SCALE.length - 1, Theme.size + d));
            if (n == Theme.size) return;
            Theme.size = n;
            Theme.save(MainActivity.this);
            savedY = sv != null ? Math.round(sv.getScrollY() * 1f) : -1;
            show();
        }

        void go(int n) {
            save();
            idx = n;
            savedY = -1;
            Store.data(MainActivity.this).edit().putInt(skey(), 0).commit();
            show();
        }

        void save() { if (sv != null) Store.data(MainActivity.this).edit().putInt(skey(), sv.getScrollY()).commit(); }
        @Override void onLeave() { save(); }

        void addBlock(LinearLayout body, JSONObject b, int tone) {
            String type = b.optString("t");
            String x = b.optString("x");
            String lead = b.optString("b", "");
            switch (type) {
                case "h": {
                    boolean big = b.optInt("l", 2) == 1;
                    TextView h = tv(x, big ? 21 : 17, true, big ? Theme.fg() : tone);
                    h.setLineSpacing(dp(2), 1f);
                    body.addView(h, lp(-1, -2, 0, big ? 22 : 16, 0, 6));
                    if (big) {
                        View ln = new View(MainActivity.this);
                        ln.setBackground(rr(color, 3));
                        body.addView(ln, lp(dp(46), dp(4), 0, 0, 0, 8));
                    }
                    break;
                }
                case "q": {
                    LinearLayout box = hbox();
                    box.setBackground(rr(Theme.tint(color, 0.13f), 12));
                    View bar = new View(MainActivity.this);
                    bar.setBackground(rr(color, 3));
                    box.addView(bar, new LinearLayout.LayoutParams(dp(5), -1));
                    TextView q = tv(x, 16, false, Theme.fg());
                    q.setTypeface(Typeface.create(Theme.typeface(false), Typeface.ITALIC));
                    q.setLineSpacing(dp(3), 1f);
                    q.setTextIsSelectable(true);
                    q.setPadding(dp(12), dp(10), dp(12), dp(10));
                    box.addView(q, new LinearLayout.LayoutParams(0, -2, 1f));
                    body.addView(box, lp(-1, -2, 0, 10, 0, 6));
                    break;
                }
                case "sub": {
                    TextView s = tv(x, 13, false, Theme.muted());
                    s.setTypeface(Typeface.create(Theme.typeface(false), Typeface.ITALIC));
                    body.addView(s, lp(-2, -2, 0, 0, 0, 6));
                    break;
                }
                case "li": {
                    LinearLayout row = hbox();
                    boolean numbered = x.matches("^\\(?[0-9a-zA-Z]{1,3}[\\.\\)\\-].*") || (!lead.isEmpty() && lead.matches("^\\(?[0-9a-zA-Z]{1,3}[\\.\\)\\-].*"));
                    if (!numbered) {
                        View dot = new View(MainActivity.this);
                        dot.setBackground(oval(tone));
                        row.addView(dot, lp(dp(7), dp(7), 2, 9, 10, 0));
                    }
                    TextView p = body(x, lead);
                    row.addView(p, new LinearLayout.LayoutParams(0, -2, 1f));
                    body.addView(row, lp(-1, -2, numbered ? 0 : 6, 4, 0, 4));
                    break;
                }
                default: {
                    body.addView(body(x, lead), lp(-1, -2, 0, 0, 0, 10));
                }
            }
        }

        TextView body(String x, String lead) {
            TextView p = new TextView(MainActivity.this);
            android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder();
            if (!lead.isEmpty()) {
                sb.append(lead);
                sb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), 0, sb.length(), 0);
                sb.append(' ');
            }
            sb.append(x);
            p.setText(sb);
            p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * Theme.scale());
            p.setTypeface(Theme.typeface(false));
            p.setTextColor(Theme.fg());
            p.setLineSpacing(dp(4), 1f);
            p.setTextIsSelectable(true);
            return p;
        }
    }

    // ------------------------------------------------------------------ 6. Mis avances

    class Progress extends Screen {
        boolean tab() { return true; }
        View build() {
            LinearLayout col = padded();
            col.addView(tabHeader("chart", "Mis avances"));
            col.addView(progressCard(), lp(-1, -2, 0, 0, 0, 12));
            col.addView(tv("Toca una fase para ver tus lecciones.", 13, false, Theme.muted()), lp(-1, -2, 0, 0, 0, 8));
            for (int p = 0; p < 3; p++) {
                final int ph = p;
                int c = PH_COLORS[p];
                int tot = inPhase(p).size();
                LinearLayout r = vbox();
                r.setBackground(outline(Theme.card(), Theme.line(), 14));
                r.setPadding(dp(14), dp(12), dp(14), dp(12));
                LinearLayout top = hbox();
                top.setGravity(Gravity.CENTER_VERTICAL);
                top.addView(iconBox(PH_ICONS[p], 40, c, Theme.onColor(c), false));
                LinearLayout tx = vbox();
                tx.addView(tv(PH_NAMES[p], 16, true, Theme.fg()));
                tx.addView(tv(phaseDone(p) + " de " + tot + " lecciones", 12, false, Theme.muted()));
                top.addView(tx, lp(0, -2, 12, 0, 0, 0));
                ((LinearLayout.LayoutParams) tx.getLayoutParams()).weight = 1f;
                top.addView(tv(Math.round(phaseDone(p) * 100f / Math.max(1, tot)) + "%", 16, true, deep(c)));
                r.addView(top);
                r.addView(bar(phaseDone(p) / (float) Math.max(1, tot), c), lp(-1, dp(12), 0, 8, 0, 0));
                r.setOnClickListener(v -> push(new PhaseScreen(ph)));
                col.addView(r, lp(-1, -2, 0, 0, 0, 8));
            }
            col.addView(iconBtn("trash", "Reiniciar progreso", 0xFFB3261E, false, v ->
                    new AlertDialog.Builder(MainActivity.this).setTitle("Reiniciar progreso")
                            .setMessage("¿Desmarcar todas las lecciones? Tus notas se conservan.")
                            .setPositiveButton("Reiniciar", (d, which) -> {
                                android.content.SharedPreferences.Editor ed = Store.data(MainActivity.this).edit();
                                for (int k = 0; k < manual.length(); k++) ed.remove("done_" + k);
                                ed.commit();
                                show();
                            }).setNegativeButton("Cancelar", null).show()), lp(-1, -2, 0, 14, 0, 0));
            return tabPage(1, col);
        }
    }

    // ------------------------------------------------------------------ 7. Papelería

    boolean hasData(String id) {
        String st = Store.data(this).getString("form_" + id, null);
        if (st == null) return false;
        try { JSONObject o = new JSONObject(st); JSONObject v = o.optJSONObject("v"); return v != null && v.length() > 0; } catch (Exception e) { return false; }
    }

    class FormsList extends Screen {
        View build() {
            int[] st = style("pap");
            LinearLayout col = padded();
            LinearLayout head = hbox();
            head.setGravity(Gravity.CENTER_VERTICAL);
            Bitmap ig = asset("img/iglesia.png");
            if (ig != null) {
                ImageView iv = new ImageView(MainActivity.this);
                iv.setImageBitmap(ig);
                head.addView(iv, new LinearLayout.LayoutParams(dp(44), dp(60)));
            }
            TextView n = tv("Iglesia Apostólica de la Fe en Cristo Jesús A.R.", 13, true, Theme.fg());
            head.addView(n, lp(0, -2, 10, 0, 0, 0));
            ((LinearLayout.LayoutParams) n.getLayoutParams()).weight = 1f;
            col.addView(head, lp(-1, -2, 0, 0, 0, 12));

            LinearLayout sel = card();
            sel.addView(tv("Cuatrimestre", 15, true, Theme.fg()));
            LinearLayout qr = hbox();
            String[] qn = {"1er", "2do", "3er"};
            int pq = Store.data(MainActivity.this).getInt("pref_q", 0);
            for (int i = 0; i < 3; i++) {
                final int q = i + 1;
                TextView c = chip(qn[i], pq == q, v -> {
                    int cur = Store.data(MainActivity.this).getInt("pref_q", 0);
                    Store.data(MainActivity.this).edit().putInt("pref_q", cur == q ? 0 : q).commit();
                    show();
                });
                qr.addView(c, wlp(1f, i == 0 ? 0 : 4, 0, i == 2 ? 0 : 4, 0));
            }
            sel.addView(qr, lp(-1, -2, 0, 6, 0, 10));
            sel.addView(tv("Año", 15, true, Theme.fg()));
            int py = Store.data(MainActivity.this).getInt("pref_y", 0);
            sel.addView(chip(py > 0 ? String.valueOf(py) + "   ▾" : "Elegir año   ▾", py > 0, v -> {
                final String[] ys = new String[16];
                ys[0] = "Sin año (dejar en blanco)";
                for (int k = 0; k < 15; k++) ys[k + 1] = String.valueOf(2026 + k);
                new AlertDialog.Builder(MainActivity.this).setTitle("Selecciona el año").setItems(ys, (d, which) -> {
                    Store.data(MainActivity.this).edit().putInt("pref_y", which == 0 ? 0 : 2025 + which).commit();
                    show();
                }).show();
            }), lp(-1, -2, 0, 6, 0, 0));
            col.addView(sel, lp(-1, -2, 0, 0, 0, 14));

            col.addView(tv("Formatos disponibles", 16, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 8));
            try {
                JSONArray all = FormModel.all(MainActivity.this);
                for (int i = 0; i < all.length(); i++) {
                    final JSONObject f = all.getJSONObject(i);
                    final String id = f.getString("id");
                    int fc = Color_parse(f.optString("color", "#5C7C9E"));
                    col.addView(row("docedit", fc, f.getString("title"), f.optString("subtitle", ""), hasData(id), v -> push(new FormScreen(id))));
                }
            } catch (Exception e) { col.addView(tv("No se pudieron cargar los formatos.", 15, false, Theme.fg())); }
            return bigPage("Papelería y hojas para rellenar", "Formularios para llenar, descargar en PDF y compartir.", "docedit", st[0], col);
        }
    }

    class FormScreen extends Screen {
        final String id;
        FormModel model;
        TextView yearBtn;
        TextView[] qBtns = new TextView[3];
        FormScreen(String id) { this.id = id; }

        View build() {
            int pc = style("pap")[0];
            try {
                if (model == null) {
                    model = FormModel.load(MainActivity.this, id);
                    if (model.quarter == 0 && model.year == 0) {
                        model.quarter = Store.data(MainActivity.this).getInt("pref_q", 0);
                        model.year = Store.data(MainActivity.this).getInt("pref_y", 0);
                        if (model.quarter > 0 || model.year > 0) model.save(MainActivity.this);
                    }
                }
            } catch (Exception e) { return page("Formato", pc, tv("No se pudo abrir el formato.", 16, false, Theme.fg())); }
            pc = model.color;
            final int tone = deep(pc);
            setStatus(pc);
            LinearLayout col = vbox();
            col.setBackgroundColor(Theme.background());
            LinearLayout bar = hbox();
            bar.setBackgroundColor(pc);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            int on = Theme.onColor(pc);
            FrameLayout back = new FrameLayout(MainActivity.this);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(icon("back", 24, on), bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
            TextView t = tv(model.title, 18, true, on);
            t.setMaxLines(2);
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            bar.setMinimumHeight(dp(56));
            col.addView(bar, new LinearLayout.LayoutParams(-1, -2));

            ScrollView sv = new ScrollView(MainActivity.this);
            sv.setFillViewport(true);
            sv.setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
            LinearLayout body = padded();
            body.addView(banner(model.title, model.subtitle, "docedit", pc));

            LinearLayout per = card();
            boolean serie = model.period.equals("serie");
            per.addView(tv(serie ? "Serie" : "Cuatrimestre", 14, true, Theme.fg()));
            LinearLayout qr = hbox();
            String[] qn = serie ? new String[]{"Serie 1", "Serie 2", "Serie 3"} : new String[]{"1er", "2do", "3er"};
            for (int i = 0; i < 3; i++) {
                final int q = i + 1;
                qBtns[i] = chip(qn[i], model.quarter == q, v -> setQuarter(model.quarter == q ? 0 : q));
                qr.addView(qBtns[i], wlp(1f, i == 0 ? 0 : 4, 0, i == 2 ? 0 : 4, 0));
            }
            per.addView(qr, lp(-1, -2, 0, 6, 0, 10));
            per.addView(tv("Año", 14, true, Theme.fg()));
            yearBtn = chip(model.year > 0 ? String.valueOf(model.year) + "   ▾" : "Elegir año   ▾", model.year > 0, v -> pickYear());
            per.addView(yearBtn, lp(-1, -2, 0, 6, 0, 0));
            body.addView(per, lp(-1, -2, 0, 0, 0, 12));

            try {
                for (int i = 0; i < model.sections.length(); i++) {
                    JSONObject sec = model.sections.getJSONObject(i);
                    LinearLayout c = card();
                    LinearLayout hh = hbox();
                    hh.setGravity(Gravity.CENTER_VERTICAL);
                    View mark = new View(MainActivity.this);
                    mark.setBackground(rr(pc, 3));
                    hh.addView(mark, new LinearLayout.LayoutParams(dp(5), dp(22)));
                    TextView st = tv(sec.getString("title"), 17, true, Theme.fg());
                    st.setPadding(dp(10), 0, 0, 0);
                    hh.addView(st);
                    c.addView(hh, lp(-1, -2, 0, 0, 0, 10));
                    JSONArray fl = sec.getJSONArray("fields");
                    LinearLayout checkRow = null;
                    int checkN = 0;
                    for (int k = 0; k < fl.length(); k++) {
                        JSONObject f = fl.getJSONObject(k);
                        String type = f.optString("type", "text");
                        final String fid = f.getString("id");
                        String label = f.getString("label");
                        if (type.equals("check")) {
                            if (checkN % 2 == 0) { checkRow = hbox(); c.addView(checkRow, lp(-1, -2, 0, 0, 0, 8)); }
                            checkRow.addView(checkTile(label, fid, tone), wlp(1f, checkN % 2 == 0 ? 0 : 4, 0, checkN % 2 == 0 ? 4 : 0, 0));
                            checkN++;
                        } else if (type.equals("yn")) {
                            c.addView(yesNo(label, fid, tone), lp(-1, -2, 0, 0, 0, 12));
                        } else {
                            c.addView(field(label, fid, type), lp(-1, -2, 0, 0, 0, 10));
                        }
                    }
                    body.addView(c, lp(-1, -2, 0, 0, 0, 12));
                }
            } catch (Exception e) { body.addView(tv("No se pudo cargar el formato.", 15, false, Theme.fg())); }
            body.addView(tv("Lo que escribes se guarda automáticamente en tu teléfono.", 12, false, Theme.muted()));
            sv.addView(body);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

            LinearLayout act = hbox();
            act.setBackgroundColor(Theme.card());
            act.setPadding(dp(8), dp(8), dp(8), dp(10));
            act.addView(iconBtn("eye", "Vista previa", ROYAL, true, v -> openPreview()), wlp(1.5f, 0, 0, 3, 0));
            act.addView(iconBtn("trash", "Limpiar", 0xFFB3261E, false, v -> clearAsk()), wlp(1f, 3, 0, 0, 0));
            col.addView(act, new LinearLayout.LayoutParams(-1, -2));
            return col;
        }

        View field(String label, final String fid, String type) {
            LinearLayout w = vbox();
            w.addView(tv(label, 12, true, Theme.muted()), lp(-2, -2, 2, 0, 0, 4));
            final EditText et = new EditText(MainActivity.this);
            et.setText(model.get(fid));
            et.setTextColor(Theme.fg());
            et.setHintTextColor(Theme.muted());
            et.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16 * Theme.scale());
            et.setTypeface(Theme.typeface(false));
            et.setBackground(outline(Theme.card(), Theme.line(), 12));
            et.setPadding(dp(12), dp(10), dp(12), dp(10));
            if (type.equals("multi")) {
                et.setMinLines(3);
                et.setGravity(Gravity.TOP);
                et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            } else if (type.equals("tel")) {
                et.setSingleLine(true);
                et.setInputType(InputType.TYPE_CLASS_PHONE);
            } else if (type.equals("num")) {
                et.setSingleLine(true);
                et.setInputType(InputType.TYPE_CLASS_NUMBER);
            } else {
                et.setSingleLine(true);
                et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
            }
            et.addTextChangedListener(new android.text.TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(android.text.Editable e) { model.set(fid, e.toString()); model.save(MainActivity.this); }
            });
            w.addView(et, new LinearLayout.LayoutParams(-1, -2));
            return w;
        }

        View yesNo(String label, final String fid, final int tone) {
            LinearLayout w = vbox();
            w.addView(tv(label, 14, true, Theme.fg()), lp(-2, -2, 2, 0, 0, 6));
            LinearLayout r = hbox();
            final TextView[] b = new TextView[2];
            final String[] vals = {"Sí", "No"};
            for (int i = 0; i < 2; i++) {
                final int ix = i;
                b[i] = chip(vals[i], vals[i].equals(model.get(fid)), null);
                b[i].setOnClickListener(v -> {
                    String cur = model.get(fid);
                    String nv = vals[ix].equals(cur) ? "" : vals[ix];
                    model.set(fid, nv);
                    model.save(MainActivity.this);
                    for (int j = 0; j < 2; j++) paint(b[j], vals[j].equals(nv));
                });
                r.addView(b[i], wlp(1f, i == 0 ? 0 : 4, 0, i == 0 ? 4 : 0, 0));
            }
            w.addView(r);
            return w;
        }

        void paint(TextView t, boolean sel) {
            t.setBackground(sel ? rr(Theme.accent(), 20) : outline(Theme.card(), Theme.line(), 20));
            t.setTextColor(sel ? Theme.onColor(Theme.accent()) : Theme.fg());
            t.setTypeface(Theme.typeface(sel));
        }

        View checkTile(String label, final String fid, final int tone) {
            final LinearLayout tile = hbox();
            tile.setGravity(Gravity.CENTER_VERTICAL);
            tile.setPadding(dp(10), dp(12), dp(10), dp(12));
            final ImageView ck = icon("check", 20, 0xFFFFFFFF);
            final TextView tx = tv(label, 14, true, Theme.fg());
            tx.setPadding(dp(8), 0, 0, 0);
            tile.addView(ck);
            tile.addView(tx);
            final Runnable apply = () -> {
                boolean on = "1".equals(model.get(fid));
                tile.setBackground(on ? rr(tone, 12) : outline(Theme.card(), Theme.line(), 12));
                ck.setVisibility(on ? View.VISIBLE : View.INVISIBLE);
                tx.setTextColor(on ? Theme.onColor(tone) : Theme.fg());
                ck.setColorFilter(Theme.onColor(tone), PorterDuff.Mode.SRC_IN);
            };
            apply.run();
            tile.setOnClickListener(v -> {
                model.set(fid, "1".equals(model.get(fid)) ? "" : "1");
                model.save(MainActivity.this);
                apply.run();
            });
            return tile;
        }

        void setQuarter(int q) {
            model.quarter = q;
            model.save(MainActivity.this);
            for (int i = 0; i < 3; i++) paint(qBtns[i], q == i + 1);
        }

        void pickYear() {
            final String[] ys = new String[16];
            ys[0] = "Sin año (dejar en blanco)";
            for (int i = 0; i < 15; i++) ys[i + 1] = String.valueOf(2026 + i);
            new AlertDialog.Builder(MainActivity.this).setTitle("Selecciona el año").setItems(ys, (d, which) -> {
                model.year = which == 0 ? 0 : 2025 + which;
                model.save(MainActivity.this);
                yearBtn.setText(model.year > 0 ? model.year + "   ▾" : "Elegir año   ▾");
                paint(yearBtn, model.year > 0);
            }).show();
        }

        void openPreview() {
            try {
                model.save(MainActivity.this);
                push(new Preview(model.title, model.color, fileName(), Files.formPdf(MainActivity.this, model)));
            } catch (Exception e) { toast("No se pudo preparar la vista previa."); }
        }

        String fileName() { return "ODOS_" + Files.safe(model.title) + "_" + Files.stampName() + ".pdf"; }

        void download() {
            try {
                model.save(MainActivity.this);
                String n = fileName();
                Files.saveToDownloads(MainActivity.this, n, "application/pdf", Files.formPdf(MainActivity.this, model));
                toast("PDF guardado en Descargas: " + n);
            } catch (Exception e) { toast("No se pudo guardar el PDF."); }
        }

        void shareIt() {
            try {
                model.save(MainActivity.this);
                Files.share(MainActivity.this, fileName(), "application/pdf", Files.formPdf(MainActivity.this, model), model.title);
            } catch (Exception e) { toast("No se pudo compartir el PDF."); }
        }

        void clearAsk() {
            new AlertDialog.Builder(MainActivity.this).setTitle("Limpiar formato")
                    .setMessage("Se borrarán los datos de este formato. ¿Continuar?")
                    .setPositiveButton("Limpiar", (d, w) -> { model.clear(MainActivity.this); model = null; show(); })
                    .setNegativeButton("Cancelar", null).show();
        }

        @Override void onLeave() { if (model != null) model.save(MainActivity.this); }
    }

    // ------------------------------------------------------------------ 7b. Vista previa antes de imprimir o descargar

    class Preview extends Screen {
        final String title, name;
        final int color;
        final byte[] pdf;
        final ArrayList<Bitmap> pages = new ArrayList<>();
        Preview(String title, int color, String name, byte[] pdf) { this.title = title; this.color = color; this.name = name; this.pdf = pdf; }

        void render() {
            if (!pages.isEmpty()) return;
            try {
                java.io.File f = new java.io.File(getCacheDir(), "preview.pdf");
                java.io.FileOutputStream fo = new java.io.FileOutputStream(f);
                fo.write(pdf);
                fo.close();
                android.os.ParcelFileDescriptor fd = android.os.ParcelFileDescriptor.open(f, android.os.ParcelFileDescriptor.MODE_READ_ONLY);
                android.graphics.pdf.PdfRenderer r = new android.graphics.pdf.PdfRenderer(fd);
                int w = getResources().getDisplayMetrics().widthPixels - dp(32);
                for (int i = 0; i < r.getPageCount(); i++) {
                    android.graphics.pdf.PdfRenderer.Page pg = r.openPage(i);
                    int h = Math.round(w * (pg.getHeight() / (float) pg.getWidth()));
                    Bitmap bm = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    bm.eraseColor(0xFFFFFFFF);
                    pg.render(bm, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    pg.close();
                    pages.add(bm);
                }
                r.close();
                fd.close();
            } catch (Exception | OutOfMemoryError e) { /* se muestra aviso */ }
        }

        View build() {
            setStatus(color);
            render();
            int on = Theme.onColor(color);
            LinearLayout col = vbox();
            col.setBackgroundColor(Theme.dark() ? 0xFF0E1426 : 0xFFE4E8F0);
            LinearLayout bar = hbox();
            bar.setBackgroundColor(color);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            FrameLayout back = new FrameLayout(MainActivity.this);
            FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(dp(24), dp(24));
            bp.gravity = Gravity.CENTER;
            back.addView(icon("back", 24, on), bp);
            back.setOnClickListener(v -> onBackPressed());
            bar.addView(back, new LinearLayout.LayoutParams(dp(56), dp(56)));
            LinearLayout tt = vbox();
            tt.addView(tv("Vista previa", 17, true, on));
            tt.addView(tv(title + (pages.size() > 0 ? " · " + pages.size() + (pages.size() == 1 ? " página" : " páginas") : ""), 12, false, on));
            bar.addView(tt, new LinearLayout.LayoutParams(0, -2, 1f));
            bar.setMinimumHeight(dp(56));
            col.addView(bar, new LinearLayout.LayoutParams(-1, -2));

            ScrollView sv = new ScrollView(MainActivity.this);
            LinearLayout list = vbox();
            list.setPadding(dp(16), dp(14), dp(16), dp(14));
            if (pages.isEmpty()) list.addView(tv("No se pudo mostrar la vista previa en este teléfono. Aun así puedes descargar o compartir el PDF.", 15, false, Theme.fg()));
            for (Bitmap b : pages) {
                ImageView iv = new ImageView(MainActivity.this);
                iv.setImageBitmap(b);
                iv.setAdjustViewBounds(true);
                iv.setElevation(dp(3));
                iv.setBackgroundColor(0xFFFFFFFF);
                list.addView(iv, lp(-1, -2, 0, 0, 0, 14));
            }
            sv.addView(list);
            col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

            LinearLayout act = hbox();
            act.setBackgroundColor(Theme.card());
            act.setPadding(dp(8), dp(8), dp(8), dp(10));
            act.addView(iconBtn("download", "Descargar", ROYAL, true, v -> {
                try {
                    Files.saveToDownloads(MainActivity.this, name, "application/pdf", pdf);
                    toast("PDF guardado en Descargas: " + name);
                } catch (Exception e) { toast("No se pudo guardar el PDF."); }
            }), wlp(1.2f, 0, 0, 3, 0));
            act.addView(iconBtn("share", "Compartir", ROYAL, false, v -> {
                try { Files.share(MainActivity.this, name, "application/pdf", pdf, title); }
                catch (Exception e) { toast("No se pudo compartir el PDF."); }
            }), wlp(1.2f, 3, 0, 3, 0));
            act.addView(iconBtn("print", "Imprimir", ROYAL, false, v -> Files.print(MainActivity.this, name, pdf)), wlp(1f, 3, 0, 0, 0));
            col.addView(act, new LinearLayout.LayoutParams(-1, -2));
            return col;
        }

    }

    // ------------------------------------------------------------------ 8. Ajustes y sus pantallas

    class SettingsHome extends Screen {
        boolean tab() { return true; }
        View build() {
            LinearLayout col = padded();
            col.addView(tabHeader("gear", "Ajustes"));
            col.addView(row("person_circle", Theme.accent(), "Mi perfil", "Nombre y responsabilidad", false, v -> push(new Register(false))));
            col.addView(row("palette", 0xFF8466B5, "Personalizar la app", "Tipografía, tamaño, colores y fondos", false, v -> push(new Personalize())));
            col.addView(row("database", 0xFF4C7FC0, "Respaldo manual", "Crear, compartir y restaurar", false, v -> push(new Backup())));
            col.addView(row("phone", 0xFF4F9B72, "Contacto", "Datos del creador", false, v -> push(new Contact())));
            col.addView(row("chat_q", 0xFFC98550, "Sugerencias y ayuda", "Escribe al creador o pide un código", false, v -> push(new Help())));
            return tabPage(3, col);
        }
    }

    View swatch(int color, boolean sel, Runnable r) {
        FrameLayout f = new FrameLayout(this);
        GradientDrawable g = oval(color);
        g.setStroke(dp(sel ? 4 : 2), sel ? Theme.fg() : Theme.line());
        f.setBackground(g);
        if (sel) {
            ImageView ck = icon("check", 22, Theme.onColor(color));
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(dp(22), dp(22));
            p.gravity = Gravity.CENTER;
            f.addView(ck, p);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(46), dp(46));
        lp.setMargins(0, 0, dp(10), 0);
        f.setLayoutParams(lp);
        f.setOnClickListener(v -> r.run());
        return f;
    }

    /** Reparte vistas en filas de n columnas (sin desplazamiento lateral). */
    LinearLayout grid(ArrayList<View> items, int cols) {
        LinearLayout g = vbox();
        for (int i = 0; i < items.size(); i += cols) {
            LinearLayout r = hbox();
            for (int j = 0; j < cols; j++) {
                if (i + j < items.size()) r.addView(items.get(i + j), wlp(1f, j == 0 ? 0 : 4, 0, j == cols - 1 ? 0 : 4, 0));
                else r.addView(new View(this), wlp(1f, 4, 0, 0, 0));
            }
            g.addView(r, lp(-1, -2, 0, 0, 0, 8));
        }
        return g;
    }

    class Personalize extends Screen {
        View build() {
            LinearLayout col = padded();
            col.addView(tv("Estilos predeterminados", 17, true, Theme.fg()), lp(-2, -2, 0, 0, 0, 2));
            col.addView(tv("Toca uno para cambiar letra, color y fondo de una vez.", 12, false, Theme.muted()), lp(-2, -2, 0, 0, 0, 8));
            ArrayList<View> ps = new ArrayList<>();
            for (int i = 0; i < Theme.PRESET_NAMES.length; i++) {
                final int idx = i;
                boolean sel = Theme.font == Theme.PRESET_FONT[i] && Theme.color == Theme.PRESET_COLOR[i] && Theme.bg == Theme.PRESET_BG[i];
                LinearLayout c = hbox();
                c.setGravity(Gravity.CENTER_VERTICAL);
                c.setPadding(dp(10), dp(10), dp(10), dp(10));
                c.setBackground(sel ? outline(Theme.tint(Theme.accent(), 0.12f), Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                FrameLayout sw = new FrameLayout(MainActivity.this);
                GradientDrawable g = oval(Theme.COLORS[Theme.PRESET_COLOR[i]]);
                g.setStroke(dp(3), Theme.BGS[Theme.PRESET_BG[i]]);
                sw.setBackground(g);
                c.addView(sw, new LinearLayout.LayoutParams(dp(26), dp(26)));
                TextView t = tv(Theme.PRESET_NAMES[i], 14, sel, Theme.fg());
                t.setTypeface(Typeface.create(Theme.FONT_FAMILY[Theme.PRESET_FONT[i]], sel ? Typeface.BOLD : Typeface.NORMAL));
                c.addView(t, lp(0, -2, 8, 0, 0, 0));
                ((LinearLayout.LayoutParams) t.getLayoutParams()).weight = 1f;
                c.setOnClickListener(v -> {
                    Theme.font = Theme.PRESET_FONT[idx];
                    Theme.color = Theme.PRESET_COLOR[idx];
                    Theme.bg = Theme.PRESET_BG[idx];
                    Theme.save(MainActivity.this);
                    show();
                });
                ps.add(c);
            }
            col.addView(grid(ps, 2));

            col.addView(tv("Tipo de letra", 17, true, Theme.fg()), lp(-2, -2, 0, 12, 0, 6));
            ArrayList<View> fs = new ArrayList<>();
            for (int i = 0; i < Theme.FONT_NAMES.length; i++) {
                final int idx = i;
                boolean sel = i == Theme.font;
                TextView c = tv("Aa  " + Theme.FONT_NAMES[i], 14, false, sel ? Theme.onColor(Theme.accent()) : Theme.fg());
                c.setTypeface(Typeface.create(Theme.FONT_FAMILY[i], Typeface.NORMAL));
                c.setPadding(dp(12), dp(11), dp(12), dp(11));
                c.setBackground(sel ? rr(Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                c.setOnClickListener(v -> { Theme.font = idx; Theme.save(MainActivity.this); show(); });
                fs.add(c);
            }
            col.addView(grid(fs, 2));

            col.addView(tv("Tamaño de letra", 17, true, Theme.fg()), lp(-2, -2, 0, 12, 0, 6));
            LinearLayout sr = hbox();
            for (int i = 0; i < Theme.SIZE_NAMES.length; i++) {
                final int idx = i;
                boolean sel = i == Theme.size;
                TextView c = new TextView(MainActivity.this);
                c.setText("A");
                c.setGravity(Gravity.CENTER);
                c.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12 + i * 4);
                c.setTypeface(Theme.typeface(true));
                c.setTextColor(sel ? Theme.onColor(Theme.accent()) : Theme.fg());
                c.setBackground(sel ? rr(Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                c.setOnClickListener(v -> { Theme.size = idx; Theme.save(MainActivity.this); show(); });
                sr.addView(c, new LinearLayout.LayoutParams(0, dp(52), 1f));
                ((LinearLayout.LayoutParams) c.getLayoutParams()).setMargins(dp(i == 0 ? 0 : 3), 0, dp(i == 4 ? 0 : 3), 0);
            }
            col.addView(sr);
            col.addView(tv(Theme.SIZE_NAMES[Theme.size], 12, false, Theme.muted()), lp(-2, -2, 0, 4, 0, 0));

            col.addView(tv("Color principal", 17, true, Theme.fg()), lp(-2, -2, 0, 14, 0, 8));
            LinearLayout cr = hbox();
            for (int i = 0; i < Theme.COLORS.length; i++) {
                final int idx = i;
                cr.addView(swatch(Theme.COLORS[i], i == Theme.color, () -> { Theme.color = idx; Theme.save(MainActivity.this); show(); }));
            }
            col.addView(cr);
            col.addView(tv(Theme.COLOR_NAMES[Theme.color], 12, false, Theme.muted()), lp(-2, -2, 0, 4, 0, 0));

            col.addView(tv("Fondo", 17, true, Theme.fg()), lp(-2, -2, 0, 14, 0, 8));
            LinearLayout br = hbox();
            for (int i = 0; i < Theme.BGS.length; i++) {
                final int idx = i;
                br.addView(swatch(Theme.BGS[i], i == Theme.bg, () -> { Theme.bg = idx; Theme.save(MainActivity.this); show(); }));
            }
            col.addView(br);
            col.addView(tv(Theme.BG_NAMES[Theme.bg], 12, false, Theme.muted()), lp(-2, -2, 0, 4, 0, 0));

            LinearLayout demo = card();
            demo.addView(tv("Así se verá tu texto", 15, true, Theme.fg()));
            demo.addView(tv("El texto se ajusta al tamaño que elijas y se acomoda en la pantalla sin cortarse.", 14, false, Theme.fg()), lp(-1, -2, 0, 4, 0, 0));
            col.addView(demo, lp(-1, -2, 0, 16, 0, 0));
            col.addView(tv("Los cambios se guardan automáticamente.", 13, false, Theme.muted()), lp(-2, -2, 0, 10, 0, 0));
            return page("Personalizar la app", Theme.accent(), col);
        }
    }

    class Backup extends Screen {
        View build() {
            LinearLayout col = padded();
            LinearLayout info = card();
            LinearLayout ih = hbox();
            ih.setGravity(Gravity.CENTER_VERTICAL);
            ih.addView(iconBox("database", 44, Theme.accent(), Theme.onColor(Theme.accent()), true));
            TextView it = tv("Copia de seguridad manual", 17, true, Theme.fg());
            it.setPadding(dp(12), 0, 0, 0);
            ih.addView(it);
            info.addView(ih, lp(-1, -2, 0, 0, 0, 8));
            info.addView(tv("ODOS Discipulado no usa servidores ni internet: todo se guarda en tu teléfono. Haz respaldos periódicos para no perder tu información.", 14, false, Theme.muted()));
            info.addView(tv("Incluye tus datos, progreso, preferencias y formatos rellenados. La activación se conserva por separado.", 14, false, Theme.muted()), lp(-1, -2, 0, 8, 0, 0));
            col.addView(info, lp(-1, -2, 0, 0, 0, 14));
            col.addView(iconBtn("download", "Crear respaldo en el dispositivo", Theme.accent(), true, v -> {
                try {
                    String n = "ODOS_respaldo_" + Files.stampName() + ".json";
                    Files.saveToDownloads(MainActivity.this, n, "application/json", Store.exportBackup(MainActivity.this).getBytes("UTF-8"));
                    toast("Respaldo guardado en Descargas: " + n);
                } catch (Exception e) { toast("No se pudo crear el respaldo."); }
            }), lp(-1, -2, 0, 0, 0, 10));
            col.addView(iconBtn("share", "Compartir / exportar respaldo", Theme.accent(), false, v -> {
                try {
                    Files.share(MainActivity.this, "ODOS_respaldo_" + Files.stampName() + ".json", "application/json",
                            Store.exportBackup(MainActivity.this).getBytes("UTF-8"), "Respaldo ODOS Discipulado");
                } catch (Exception e) { toast("No se pudo compartir el respaldo."); }
            }), lp(-1, -2, 0, 0, 0, 10));
            col.addView(iconBtn("upload", "Restaurar desde un respaldo", Theme.accent(), false, v ->
                    new AlertDialog.Builder(MainActivity.this).setTitle("Restaurar respaldo")
                            .setMessage("Se reemplazarán tus datos actuales por los del respaldo. La activación no se modifica.")
                            .setPositiveButton("Elegir archivo", (d, w) -> {
                                Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                                i.addCategory(Intent.CATEGORY_OPENABLE);
                                i.setType("*/*");
                                startActivityForResult(i, REQ_RESTORE);
                            }).setNegativeButton("Cancelar", null).show()), lp(-1, -2, 0, 0, 0, 14));
            LinearLayout warn = hbox();
            warn.setGravity(Gravity.CENTER_VERTICAL);
            warn.setBackground(rr(0xFFFFF3CD, 14));
            warn.setPadding(dp(14), dp(12), dp(14), dp(12));
            warn.addView(icon("info", 24, 0xFF9A7200));
            TextView wt = tv("Guarda tus respaldos en un lugar seguro (memoria del celular, computadora o USB).", 13, false, 0xFF5C4600);
            wt.setPadding(dp(10), 0, 0, 0);
            warn.addView(wt);
            col.addView(warn);
            return page("Respaldo manual", Theme.accent(), col);
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_RESTORE && res == RESULT_OK && data != null && data.getData() != null) {
            try (InputStream in = getContentResolver().openInputStream(data.getData())) {
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] b = new byte[8192];
                int n;
                while ((n = in.read(b)) > 0) bo.write(b, 0, n);
                Store.importBackup(this, bo.toString("UTF-8"));
                Theme.load(this);
                toast("Respaldo restaurado correctamente.");
                if (Store.registered(this)) replaceAll(new Menu()); else replaceAll(new Register(true));
            } catch (Exception e) { toast("No se pudo restaurar: el archivo no es un respaldo válido."); }
        }
    }

    // ------------------------------------------------------------------ 9. Contacto, ayuda y donación

    class Contact extends Screen {
        View build() {
            LinearLayout col = padded();
            col.addView(contactBlock(), lp(-1, -2, 0, 0, 0, 12));
            col.addView(tv("Toca el correo para escribir desde tu aplicación de correo, o el teléfono para abrir WhatsApp.", 14, false, Theme.muted()));
            return page("Contacto", Theme.accent(), col);
        }
    }

    class Help extends Screen {
        int type = 0;
        String text = "";
        View build() {
            LinearLayout col = padded();
            String[] types = {"Sugerencia", "Solicitar ayuda", "Mensaje al creador", "Solicitar código de activación"};
            String[] tic = {"star", "chat_q", "mail", "key"};
            col.addView(tv("Envíanos tus sugerencias, dudas o solicita tu código de activación.", 14, false, Theme.muted()), lp(-1, -2, 0, 0, 0, 10));
            for (int i = 0; i < types.length; i++) {
                final int ti = i;
                boolean sel = i == type;
                LinearLayout r = hbox();
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(dp(14), dp(12), dp(14), dp(12));
                r.setBackground(sel ? rr(Theme.accent(), 14) : outline(Theme.card(), Theme.line(), 14));
                int fg = sel ? Theme.onColor(Theme.accent()) : Theme.fg();
                r.addView(icon(tic[i], 22, sel ? fg : Theme.accent()));
                TextView tt = tv(types[i], 15, true, fg);
                tt.setPadding(dp(12), 0, 0, 0);
                r.addView(tt);
                r.setOnClickListener(v -> { type = ti; text = ((EditText) root.findViewWithTag("msg")).getText().toString(); show(); });
                col.addView(r, lp(-1, -2, 0, 0, 0, 6));
            }
            col.addView(tv("Mensaje", 16, true, Theme.fg()), lp(-2, -2, 0, 12, 0, 4));
            final EditText et = new EditText(MainActivity.this);
            et.setTag("msg");
            et.setMinLines(5);
            et.setGravity(Gravity.TOP);
            et.setText(text);
            et.setHint("Escribe aquí tu mensaje…");
            et.setTextColor(Theme.fg());
            et.setHintTextColor(Theme.muted());
            et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            et.setBackground(outline(Theme.card(), Theme.line(), 14));
            et.setPadding(dp(12), dp(10), dp(12), dp(10));
            col.addView(et, lp(-1, -2, 0, 0, 0, 10));
            col.addView(iconBtn("mail", "Enviar por correo", Theme.accent(), true, v -> email("ODOS Discipulado: " + types[type], compose(types[type], et.getText().toString()))), lp(-1, -2, 0, 0, 0, 8));
            col.addView(iconBtn("phone", "Enviar por WhatsApp", 0xFF4F9B72, true, v -> whatsapp(compose(types[type], et.getText().toString()))), lp(-1, -2, 0, 0, 0, 14));
            col.addView(contactBlock());
            return page("Sugerencias y ayuda", Theme.accent(), col);
        }
        String compose(String type, String msg) { return type + "\n\n" + msg + "\n\n" + who(); }
    }

    class Donation extends Screen {
        boolean tab() { return true; }
        View build() {
            int[] st = style("don");
            LinearLayout col = padded();
            col.addView(tabHeader("heart", "Donación"));
            LinearLayout c = vbox();
            c.setBackground(grad(st[0], st[1], 20));
            c.setPadding(dp(18), dp(18), dp(18), dp(18));
            c.addView(icon("heart", 36, 0xFFFFFFFF));
            c.addView(tv("¡Gracias por tu apoyo!", 22, true, 0xFFFFFFFF), lp(-2, -2, 0, 8, 0, 0));
            c.addView(tv("ODOS Discipulado se desarrolla con mucho cariño para bendecir el proceso de discipulado. Tu apoyo ayuda a mantener la app y a crear futuras mejoras.", 14, false, 0xFFFFFFFF), lp(-1, -2, 0, 6, 0, 0));
            col.addView(c, lp(-1, -2, 0, 0, 0, 12));
            LinearLayout v = card();
            v.addView(tv("Las donaciones son totalmente voluntarias. La aplicación funciona completa sin necesidad de donar.", 14, false, Theme.fg()));
            col.addView(v, lp(-1, -2, 0, 0, 0, 12));
            col.addView(contactBlock(), lp(-1, -2, 0, 0, 0, 12));
            String msg = "Hola, me gustaría apoyar el desarrollo de ODOS Discipulado. ¿Cómo puedo realizar una donación?\n\n" + who();
            col.addView(iconBtn("phone", "Pedir información por WhatsApp", 0xFF4F9B72, true, x -> whatsapp(msg)), lp(-1, -2, 0, 0, 0, 8));
            col.addView(iconBtn("mail", "Pedir información por correo", st[0], true, x -> email("Donación ODOS Discipulado", msg)), lp(-1, -2, 0, 0, 0, 0));
            return tabPage(2, col);
        }
    }
}
