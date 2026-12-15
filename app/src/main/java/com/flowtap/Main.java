package com.flowtap;
import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import org.json.*;

public class Main extends Activity {
    static Consumer<String> onPoint;
    String flow;
    LinearLayout box;
    static SharedPreferences sp(Context c) { return c.getSharedPreferences("d", 0); }
    static JSONObject load(Context c, String k) { try { return new JSONObject(sp(c).getString(k, "{}")); } catch (Exception e) { return new JSONObject(); } }
    static JSONObject points(Context c) { return load(c, "points"); }
    void save(String k, JSONObject o) { sp(this).edit().putString(k, o.toString()).apply(); }
    static void put(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (JSONException e) { throw new RuntimeException(e); } }
    JSONArray steps() { JSONArray a = load(this, "flows").optJSONArray(flow); return a == null ? new JSONArray() : a; }
    void saveSteps(JSONArray a) { JSONObject f = load(this, "flows"); put(f, flow, a); save("flows", f); show(); }

    @Override public void onCreate(Bundle b) { super.onCreate(b); if (b != null) flow = b.getString("f"); show(); }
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

    View add(String text, int color, Runnable r) {
        TextView t = new TextView(this);
        t.setText(text); t.setTextSize(17); t.setTextColor(-1); t.setGravity(Gravity.CENTER); t.setPadding(30, 34, 30, 34);
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(32); t.setBackground(g);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(0, 10, 0, 10);
        box.addView(t, p);
        t.setOnClickListener(v -> r.run());
        return t;
    }
    void ask(String title, String def, Consumer<String> ok) {
        EditText e = new EditText(this); e.setText(def); e.setSelectAllOnFocus(true);
        new AlertDialog.Builder(this).setTitle(title).setView(e).setPositiveButton("تمام", (d, w) -> {
            String s = e.getText().toString().trim(); if (!s.isEmpty()) ok.accept(s);
        }).setNegativeButton("إلغاء", null).show();
    }
    void choose(String title, List<String> items, IntConsumer ok) {
        new AlertDialog.Builder(this).setTitle(title).setItems(items.toArray(new String[0]), (d, i) -> ok.accept(i)).show();
    }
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
        List<String> l = new ArrayList<>(); l.add("➕ نقطة جديدة بالدايرة");
        if (optional) l.add("وسط الشاشة");
        for (Iterator<String> it = points(this).keys(); it.hasNext(); ) l.add(it.next());
        choose("المكان", l, i -> { if (i == 0) newPoint(done); else done.accept(optional && i == 1 ? "" : l.get(i)); });
    }
    void step(String t, String v, String p, String n, String label) {
        JSONObject o = new JSONObject();
        put(o, "t", t); put(o, "v", v); put(o, "p", p); put(o, "n", n); put(o, "l", label);
        saveSteps(steps().put(o));
    }
    void addStep() {
        choose("اختار أمر", Arrays.asList("📱 افتح تطبيق", "🌐 افتح موقع", "👆 اضغط", "✋ ضغطة طويلة", "↕ سكرول", "⌨ اكتب نص", "⏱ استنى", "◀ رجوع", "🏠 الشاشة الرئيسية"), i -> {
            if (i == 0) {
                List<ResolveInfo> apps = getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
                apps.sort(new ResolveInfo.DisplayNameComparator(getPackageManager()));
                List<String> names = new ArrayList<>();
                for (ResolveInfo a : apps) names.add(a.loadLabel(getPackageManager()).toString());
                choose("التطبيقات", names, k -> step("app", apps.get(k).activityInfo.packageName, "", "", "📱 افتح " + names.get(k)));
            } else if (i == 1) ask("رابط الموقع", "https://", u -> step("url", u, "", "", "🌐 " + u));
            else if (i == 2) point(false, p -> step("tap", "", p, "", "👆 اضغط على: " + p));
            else if (i == 3) point(false, p -> step("long", "", p, "", "✋ ضغطة طويلة: " + p));
            else if (i == 4) {
                List<String> d = Arrays.asList("تحت", "فوق", "يمين", "شمال");
                choose("الاتجاه", d, k -> ask("المقدار (% من الشاشة، 10-90)", "50", n -> {
                    if (!n.matches("\\d{1,2}")) { Toast.makeText(this, "اكتب رقم من 10 لـ 90", Toast.LENGTH_SHORT).show(); return; }
                    point(true, p -> step("scroll", d.get(k), p, n, "↕ سكرول " + d.get(k) + " " + n + "%" + (p.isEmpty() ? "" : " من " + p)));
                }));
            } else if (i == 5) ask("النص", "", s -> step("text", s, "", "", "⌨ اكتب: " + s));
            else if (i == 6) ask("كام ثانية؟", "2", s -> {
                if (s.matches("\\d+(\\.\\d+)?")) step("wait", s, "", "", "⏱ استنى " + s + " ث");
            });
            else if (i == 7) step("back", "", "", "", "◀ رجوع");
            else step("home", "", "", "", "🏠 الرئيسية");
        });
    }
    void edit(int i) {
        choose("الخطوة", Arrays.asList("⬆ لفوق", "⬇ لتحت", "🗑 امسح"), k -> {
            List<Object> l = new ArrayList<>(); JSONArray a = steps();
            for (int j = 0; j < a.length(); j++) l.add(a.opt(j));
            if (k == 2) l.remove(i);
            else { int to = i + (k == 0 ? -1 : 1); if (to >= 0 && to < l.size()) Collections.swap(l, i, to); }
            saveSteps(new JSONArray(l));
        });
    }
    void show() {
        box = new LinearLayout(this); box.setOrientation(1); box.setPadding(36, 36, 36, 36);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        ScrollView s = new ScrollView(this); s.addView(box); s.setFitsSystemWindows(true); setContentView(s);
        if (flow == null) {
            add("FlowTap ⚡", 0x00000000, () -> {});
            if (Bot.me == null) add("⚠ فعّل إمكانية الوصول", 0xFFB45309, this::ready);
            add("➕ ورك فلو جديد", 0xFF2563EB, () -> ask("اسم الورك فلو", "", n -> { flow = n; saveSteps(steps()); }));
            for (Iterator<String> it = load(this, "flows").keys(); it.hasNext(); ) {
                String n = it.next();
                add(n, 0xFF374151, () -> { flow = n; show(); }).setOnLongClickListener(v -> {
                    choose("امسح " + n + "؟", Arrays.asList("🗑 امسح"), k -> { JSONObject f = load(this, "flows"); f.remove(n); save("flows", f); show(); });
                    return true;
                });
            }
            add("📍 النقاط المحفوظة", 0xFF4B5563, () -> {
                List<String> l = new ArrayList<>();
                for (Iterator<String> it = points(this).keys(); it.hasNext(); ) l.add(it.next());
                l.add("➕ نقطة جديدة");
                choose("اضغط على نقطة لمسحها", l, i -> {
                    if (i == l.size() - 1) newPoint(n -> {});
                    else choose("امسح " + l.get(i) + "؟", Arrays.asList("🗑 امسح"), k -> { JSONObject p = points(this); p.remove(l.get(i)); save("points", p); });
                });
            });
        } else {
            add(flow, 0x00000000, () -> {});
            JSONArray a = steps();
            for (int i = 0; i < a.length(); i++) {
                int j = i;
                add(a.optJSONObject(i).optString("l"), 0xFF374151, () -> edit(j));
                if (i < a.length() - 1) add("↓", 0x00000000, () -> {}).setPadding(0, 0, 0, 0);
            }
            add("➕ أضف خطوة", 0xFF2563EB, this::addStep);
            add("▶ شغّل", 0xFF15803D, () -> { if (ready()) { moveTaskToBack(true); Bot.me.run(steps()); } });
            add("رجوع", 0xFF4B5563, this::onBackPressed);
        }
    }
}
