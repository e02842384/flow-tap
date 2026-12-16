package com.flowtap;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.os.Bundle;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import org.json.*;

public class Main extends Activity {
    static final int BLACK = 0xFF000000, CARD = 0xFF141414, LINE = 0xFF333333, WHITE = -1, GREY = 0xFF9A9A9A;
    static Consumer<String> onPoint;
    String flow, query = "";
    LinearLayout box;
    static SharedPreferences sp(Context c) { return c.getSharedPreferences("d", 0); }
    static JSONObject load(Context c, String k) { try { return new JSONObject(sp(c).getString(k, "{}")); } catch (Exception e) { return new JSONObject(); } }
    static JSONObject points(Context c) { return load(c, "points"); }
    void save(String k, JSONObject o) { sp(this).edit().putString(k, o.toString()).apply(); }
    static void put(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (JSONException e) { throw new RuntimeException(e); } }
    static List<String> keys(JSONObject o) { List<String> l = new ArrayList<>(); for (Iterator<String> i = o.keys(); i.hasNext(); ) l.add(i.next()); Collections.sort(l); return l; }
    JSONArray steps() { JSONArray a = load(this, "flows").optJSONArray(flow); return a == null ? new JSONArray() : a; }
    void saveSteps(JSONArray a) { JSONObject f = load(this, "flows"); put(f, flow, a); save("flows", f); show(); }

    @Override public void onCreate(Bundle b) { super.onCreate(b); if (b != null) flow = b.getString("f"); }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putString("f", flow); }
    @Override protected void onResume() { super.onResume(); show(); }
    @Override public void onBackPressed() { if (flow != null) { flow = null; show(); } else super.onBackPressed(); }
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        int x = i.getIntExtra("x", -1), y = i.getIntExtra("y", -1);
        Consumer<String> done = onPoint;
        if (x < 0 || done == null) return;
        onPoint = null;
        ask("اسم النقطة", "نقطة " + (points(this).length() + 1), name -> {
            JSONObject p = points(this); put(p, name, new JSONArray().put(x).put(y)); save("points", p); done.accept(name);
        });
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int fill, int stroke) { GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(16)); g.setStroke(dp(1), stroke); return g; }
    TextView text(String s, int size, int color) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        t.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); return t;
    }
    void place(ViewGroup parent, View v) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(0, dp(5), 0, dp(5)); parent.addView(v, p); }
    TextView button(ViewGroup parent, String s, boolean primary, Runnable r) {
        TextView t = text(s, 16, primary ? BLACK : WHITE); t.setTypeface(null, Typeface.BOLD);
        t.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); t.setPadding(dp(16), dp(15), dp(16), dp(15));
        t.setBackground(bg(primary ? WHITE : BLACK, primary ? WHITE : LINE));
        t.setOnClickListener(v -> r.run()); place(parent, t); return t;
    }
    LinearLayout card(ViewGroup parent, String title, String sub, Runnable r) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(1); c.setPadding(dp(18), dp(14), dp(18), dp(14));
        c.setBackground(bg(CARD, LINE)); c.addView(text(title, 17, WHITE));
        if (!sub.isEmpty()) c.addView(text(sub, 13, GREY));
        c.setOnClickListener(v -> r.run()); place(parent, c); return c;
    }
    EditText field(String hint, String value) {
        EditText e = new EditText(this); e.setHint(hint); e.setText(value); e.setSingleLine(); e.setTextColor(WHITE); e.setHintTextColor(GREY);
        e.setPadding(dp(16), dp(13), dp(16), dp(13)); e.setBackground(bg(CARD, LINE)); return e;
    }
    void watch(EditText e, Consumer<String> c) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int d) { c.accept(s.toString().trim()); }
            public void afterTextChanged(Editable s) {}
        });
    }
    static boolean match(String s, String q) { return s.toLowerCase().contains(q.toLowerCase()); }

    void ask(String title, String def, Consumer<String> ok) {
        EditText e = field("", def); e.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("تمام", (d, w) -> {
            String s = e.getText().toString().trim(); if (!s.isEmpty()) ok.accept(s);
        }).setNegativeButton("إلغاء", null).show();
    }
    /** قائمة اختيار، وفيها بحث وأيقونات لو محتاجة */
    void choose(String title, List<String> items, List<Drawable> icons, IntConsumer ok) {
        LinearLayout root = new LinearLayout(this); root.setOrientation(1); root.setPadding(dp(16), dp(8), dp(16), 0);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        EditText search = field("ابحث…", "");
        if (items.size() > 9) root.addView(search);
        ScrollView sv = new ScrollView(this); LinearLayout list = new LinearLayout(this); list.setOrientation(1); sv.addView(list); root.addView(sv);
        AlertDialog d = new AlertDialog.Builder(this).setTitle(title).setView(root).setNegativeButton("إلغاء", null).create();
        Consumer<String> fill = q -> {
            list.removeAllViews();
            for (int i = 0; i < items.size(); i++) {
                if (!match(items.get(i), q)) continue;
                int k = i;
                TextView t = text(items.get(i), 16, WHITE); t.setPadding(dp(8), dp(13), dp(8), dp(13)); t.setGravity(Gravity.CENTER_VERTICAL);
                if (icons != null) { Drawable ic = icons.get(i); ic.setBounds(0, 0, dp(36), dp(36)); t.setCompoundDrawablesRelative(ic, null, null, null); t.setCompoundDrawablePadding(dp(14)); }
                t.setOnClickListener(v -> { d.dismiss(); ok.accept(k); });
                list.addView(t, -1, -2);
            }
            if (list.getChildCount() == 0) list.addView(text("مفيش نتائج", 15, GREY));
        };
        watch(search, fill); fill.accept(""); d.show();
    }
    void choose(String title, List<String> items, IntConsumer ok) { choose(title, items, null, ok); }
    boolean ready() {
        if (Bot.me != null) return true;
        Toast.makeText(this, "فعّل خدمة FlowTap من إمكانية الوصول الأول", Toast.LENGTH_LONG).show();
        startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
        return false;
    }
    void newPoint(Consumer<String> done) {
        if (!ready()) return;
        onPoint = done; Bot.me.pick(); moveTaskToBack(true);
        Toast.makeText(this, "روح للشاشة المطلوبة، حرّك الدايرة واضغط حفظ", Toast.LENGTH_LONG).show();
    }
    void point(boolean optional, Consumer<String> done) {
        List<String> l = new ArrayList<>(); l.add("＋ نقطة جديدة بالدايرة");
        if (optional) l.add("وسط الشاشة");
        l.addAll(keys(points(this)));
        choose("المكان", l, i -> { if (i == 0) newPoint(done); else done.accept(optional && i == 1 ? "" : l.get(i)); });
    }
    void step(String t, String v, String p, String n, String label) {
        JSONObject o = new JSONObject();
        put(o, "t", t); put(o, "v", v); put(o, "p", p); put(o, "n", n); put(o, "l", label);
        saveSteps(steps().put(o));
    }
    void pickApp() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        List<String> names = new ArrayList<>(); List<Drawable> icons = new ArrayList<>();
        for (ResolveInfo a : apps) { names.add(a.loadLabel(pm).toString()); icons.add(a.loadIcon(pm)); }
        choose("اختار تطبيق", names, icons, k -> step("app", apps.get(k).activityInfo.packageName, "", "", "افتح " + names.get(k)));
    }
    void addStep() {
        choose("أضف خطوة", Arrays.asList("▣  افتح تطبيق", "◎  افتح موقع", "●  اضغط", "◉  ضغطة طويلة", "↕  سكرول", "✎  اكتب نص", "◷  استنى", "◀  رجوع", "⌂  الشاشة الرئيسية"), i -> {
            if (i == 0) pickApp();
            else if (i == 1) ask("رابط الموقع", "https://", u -> step("url", u, "", "", "افتح " + u));
            else if (i == 2) point(false, p -> step("tap", "", p, "", "اضغط على " + p));
            else if (i == 3) point(false, p -> step("long", "", p, "", "ضغطة طويلة على " + p));
            else if (i == 4) {
                List<String> d = Arrays.asList("تحت", "فوق", "يمين", "شمال");
                choose("الاتجاه", d, k -> choose("المقدار", Arrays.asList("صغير 25%", "متوسط 50%", "كبير 75%"), m -> {
                    String n = String.valueOf(25 * (m + 1));
                    point(true, p -> step("scroll", d.get(k), p, n, "سكرول " + d.get(k) + " " + n + "%" + (p.isEmpty() ? "" : " من " + p)));
                }));
            } else if (i == 5) ask("النص", "", s -> step("text", s, "", "", "اكتب: " + s));
            else if (i == 6) ask("كام ثانية؟", "2", s -> { if (s.matches("\\d+(\\.\\d+)?")) step("wait", s, "", "", "استنى " + s + " ثانية"); });
            else if (i == 7) step("back", "", "", "", "رجوع");
            else step("home", "", "", "", "الشاشة الرئيسية");
        });
    }
    void edit(int i) {
        choose("الخطوة", Arrays.asList("↑  لفوق", "↓  لتحت", "✕  امسح"), k -> {
            List<Object> l = new ArrayList<>(); JSONArray a = steps();
            for (int j = 0; j < a.length(); j++) l.add(a.opt(j));
            if (k == 2) l.remove(i);
            else { int to = i + (k == 0 ? -1 : 1); if (to >= 0 && to < l.size()) Collections.swap(l, i, to); }
            saveSteps(new JSONArray(l));
        });
    }
    void run(String name) { flow = name; if (ready()) { JSONArray a = steps(); moveTaskToBack(true); Bot.me.run(a); } show(); }
    void rename() {
        ask("احفظ باسم", flow, n -> {
            JSONObject f = load(this, "flows");
            if (!n.equals(flow) && f.has(n)) { Toast.makeText(this, "الاسم ده موجود", Toast.LENGTH_SHORT).show(); return; }
            JSONArray a = steps(); f.remove(flow); put(f, n, a); save("flows", f); flow = null; show();
            Toast.makeText(this, "اتحفظ ✓", Toast.LENGTH_SHORT).show();
        });
    }
    void flowMenu(String n) {
        choose(n, Arrays.asList("✎  تعديل", "❐  نسخة منه", "✕  امسح"), k -> {
            JSONObject f = load(this, "flows");
            if (k == 0) flow = n;
            else if (k == 1) { String c = n + " (نسخة)"; while (f.has(c)) c += " 2"; put(f, c, f.optJSONArray(n)); save("flows", f); }
            else { new AlertDialog.Builder(this).setTitle("تمسح " + n + "؟").setPositiveButton("امسح", (d, w) -> { f.remove(n); save("flows", f); show(); }).setNegativeButton("لا", null).show(); return; }
            show();
        });
    }
    void showPoints() {
        List<String> l = keys(points(this)); l.add(0, "＋ نقطة جديدة");
        choose("النقاط (اضغط للمسح)", l, i -> {
            if (i == 0) newPoint(n -> {});
            else choose("تمسح " + l.get(i) + "؟", Arrays.asList("✕  امسح"), k -> { JSONObject p = points(this); p.remove(l.get(i)); save("points", p); });
        });
    }
    void show() {
        getWindow().setStatusBarColor(BLACK); getWindow().setNavigationBarColor(BLACK);
        LinearLayout page = new LinearLayout(this); page.setOrientation(1); page.setBackgroundColor(BLACK);
        page.setPadding(dp(20), dp(16), dp(20), dp(12)); page.setFitsSystemWindows(true); page.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView title = text(flow == null ? "FlowTap" : flow, 30, WHITE); title.setTypeface(null, Typeface.BOLD); page.addView(title, -1, -2);
        page.addView(text(flow == null ? "الورك فلو بتاعك" : steps().length() + " خطوة · اضغط على أي خطوة لتعديلها", 14, GREY), -1, -2);
        ScrollView sv = new ScrollView(this); box = new LinearLayout(this); box.setOrientation(1); sv.addView(box);
        if (flow == null) {
            if (Bot.me == null) button(page, "⚠ فعّل إمكانية الوصول", false, this::ready);
            EditText search = field("ابحث في الورك فلو…", query); place(page, search);
            watch(search, q -> { query = q; fill(); });
            page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            fill();
            button(page, "📍 النقاط المحفوظة", false, this::showPoints);
            button(page, "＋ ورك فلو جديد", true, () -> ask("اسم الورك فلو", "", n -> { flow = n; query = ""; saveSteps(steps()); }));
        } else {
            page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            JSONArray a = steps();
            for (int i = 0; i < a.length(); i++) { int j = i; card(box, (i + 1) + ".  " + a.optJSONObject(i).optString("l"), "", () -> edit(j)); }
            button(box, "＋ أضف خطوة", false, this::addStep);
            button(page, "▶ شغّل", true, () -> run(flow));
            button(page, "حفظ", false, this::rename);
        }
        setContentView(page);
    }
    void fill() {
        box.removeAllViews();
        JSONObject f = load(this, "flows");
        for (String n : keys(f)) {
            if (!match(n, query)) continue;
            LinearLayout c = card(box, n, f.optJSONArray(n).length() + " خطوة · اضغط للتعديل، ضغطة طويلة للخيارات", () -> { flow = n; show(); });
            c.setOnLongClickListener(v -> { flowMenu(n); return true; });
            button(c, "▶ تشغيل", false, () -> { run(n); flow = null; show(); });
        }
        if (box.getChildCount() == 0) box.addView(text(query.isEmpty() ? "لسه مفيش ورك فلو. ابدأ بواحد جديد." : "مفيش نتائج", 15, GREY));
    }
}
