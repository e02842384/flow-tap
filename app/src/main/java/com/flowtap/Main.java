package com.flowtap;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.*;
import org.json.*;

public class Main extends Activity {
    static final int BLACK = 0xFF000000, SHEET = 0xFF111111, CARD = 0xFF181818, LINE = 0xFF303030, WHITE = -1, GREY = 0xFF9A9A9A;
    static final String[] DIRS = {"تحت", "فوق", "يمين", "شمال"}, DIRS_EN = {"down", "up", "right", "left"};
    static Consumer<String> onPoint;
    String flow, query = "";
    LinearLayout box;
    static SharedPreferences sp(Context c) { return c.getSharedPreferences("d", 0); }
    static boolean arabic(Context c) { return sp(c).getString("lang", Locale.getDefault().getLanguage()).equals("ar"); }
    static String T(Context c, String ar, String en) { return arabic(c) ? ar : en; }
    String t(String ar, String en) { return T(this, ar, en); }
    static JSONObject load(Context c, String k) { try { return new JSONObject(sp(c).getString(k, "{}")); } catch (Exception e) { return new JSONObject(); } }
    static JSONObject points(Context c) { return load(c, "points"); }
    void save(String k, JSONObject o) { sp(this).edit().putString(k, o.toString()).apply(); }
    static void put(JSONObject o, String k, Object v) { try { o.put(k, v); } catch (JSONException e) { throw new RuntimeException(e); } }
    static List<String> keys(JSONObject o) { List<String> l = new ArrayList<>(); for (Iterator<String> i = o.keys(); i.hasNext(); ) l.add(i.next()); Collections.sort(l); return l; }
    JSONArray steps() { JSONArray a = load(this, "flows").optJSONArray(flow); return a == null ? new JSONArray() : a; }
    void saveSteps(JSONArray a) { JSONObject f = load(this, "flows"); put(f, flow, a); save("flows", f); show(); }
    void msg(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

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
        ask(t("اسم النقطة", "Point name"), t("نقطة ", "Point ") + (points(this).length() + 1), name -> {
            JSONObject p = points(this); put(p, name, new JSONArray().put(x).put(y)); save("points", p); done.accept(name);
        });
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int fill, int stroke, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(fill); g.setCornerRadius(dp(r)); g.setStroke(dp(1), stroke); return g; }
    LinearLayout column() { LinearLayout l = new LinearLayout(this); l.setOrientation(1); l.setLayoutDirection(arabic(this) ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR); return l; }
    TextView text(String s, int size, int color) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color); v.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START); return v;
    }
    void place(ViewGroup parent, View v) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(0, dp(5), 0, dp(5)); parent.addView(v, p); }
    TextView button(ViewGroup parent, String s, boolean primary, Runnable r) {
        TextView v = text(s, 16, primary ? BLACK : WHITE); v.setTypeface(null, Typeface.BOLD);
        v.setTextAlignment(View.TEXT_ALIGNMENT_CENTER); v.setPadding(dp(16), dp(15), dp(16), dp(15));
        v.setBackground(bg(primary ? WHITE : BLACK, primary ? WHITE : LINE, 28));
        v.setOnClickListener(x -> r.run()); place(parent, v); return v;
    }
    LinearLayout card(ViewGroup parent, String title, String sub, Runnable r) {
        LinearLayout c = column(); c.setPadding(dp(18), dp(15), dp(18), dp(15));
        c.setBackground(bg(CARD, LINE, 22)); c.addView(text(title, 17, WHITE));
        if (!sub.isEmpty()) c.addView(text(sub, 13, GREY));
        c.setOnClickListener(v -> r.run()); place(parent, c); return c;
    }
    EditText field(String hint, String value) {
        EditText e = new EditText(this); e.setHint(hint); e.setText(value); e.setSingleLine(); e.setTextColor(WHITE); e.setHintTextColor(GREY);
        e.setPadding(dp(18), dp(14), dp(18), dp(14)); e.setBackground(bg(CARD, LINE, 18)); return e;
    }
    void watch(EditText e, Consumer<String> c) {
        e.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int d) { c.accept(s.toString().trim()); }
            public void afterTextChanged(Editable s) {}
        });
    }
    static boolean match(String s, String q) { return s.toLowerCase().contains(q.toLowerCase()); }

    /** نافذة بحواف دائرية */
    Dialog sheet(String title, View content, String ok, Runnable onOk) {
        Dialog d = new Dialog(this); d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout r = column(); r.setPadding(dp(20), dp(20), dp(20), dp(12)); r.setBackground(bg(SHEET, LINE, 28));
        TextView h = text(title, 20, WHITE); h.setTypeface(null, Typeface.BOLD); h.setPadding(0, 0, 0, dp(10)); r.addView(h, -1, -2);
        if (content != null) r.addView(content, new LinearLayout.LayoutParams(-1, -2, 1));
        if (ok != null) button(r, ok, true, () -> { d.dismiss(); onOk.run(); });
        button(r, t("إلغاء", "Cancel"), false, d::dismiss);
        d.setContentView(r); d.show();
        d.getWindow().setBackgroundDrawable(new ColorDrawable(0));
        d.getWindow().setLayout(getResources().getDisplayMetrics().widthPixels - dp(32), -2);
        return d;
    }
    void ask(String title, String def, Consumer<String> ok) {
        EditText e = field("", def); e.setSelectAllOnFocus(true);
        sheet(title, e, t("تمام", "OK"), () -> { String s = e.getText().toString().trim(); if (!s.isEmpty()) ok.accept(s); });
    }
    void choose(String title, List<String> items, List<Drawable> icons, IntConsumer ok) {
        LinearLayout root = column(), list = column();
        EditText search = field(t("ابحث…", "Search…"), "");
        if (items.size() > 9) place(root, search);
        ScrollView sv = new ScrollView(this); sv.addView(list); root.addView(sv);
        Dialog d = sheet(title, root, null, null);
        Consumer<String> fill = q -> {
            list.removeAllViews();
            for (int i = 0; i < items.size(); i++) {
                if (!match(items.get(i), q)) continue;
                int k = i;
                TextView v = text(items.get(i), 16, WHITE); v.setPadding(dp(16), dp(13), dp(16), dp(13)); v.setGravity(Gravity.CENTER_VERTICAL); v.setBackground(bg(CARD, CARD, 18));
                if (icons != null) { Drawable ic = icons.get(i); ic.setBounds(0, 0, dp(36), dp(36)); v.setCompoundDrawablesRelative(ic, null, null, null); v.setCompoundDrawablePadding(dp(14)); }
                v.setOnClickListener(x -> { d.dismiss(); ok.accept(k); });
                place(list, v);
            }
            if (list.getChildCount() == 0) list.addView(text(t("مفيش نتائج", "No results"), 15, GREY));
        };
        watch(search, fill); fill.accept("");
    }
    void choose(String title, List<String> items, IntConsumer ok) { choose(title, items, null, ok); }
    boolean ready() {
        if (Bot.me != null) return true;
        TextView v = text(t("FlowTap بيستخدم خدمة إمكانية الوصول (AccessibilityService) علشان ينفذ الخطوات اللي انت بتحددها بس: الضغط، السكرول، الكتابة، والرجوع. بيقرأ خانة الكتابة المحددة وقت خطوة الكتابة. مفيش أي بيانات بتتجمع أو بتتبعت.\n\nبعد الموافقة هتفتح شاشة أندرويد: اختار FlowTap وفعّله.",
            "FlowTap uses the AccessibilityService API only to perform the steps you define: tap, scroll, type and go back. It reads the focused input field during a typing step. No data is collected or shared.\n\nAfter you agree, Android opens: choose FlowTap and turn it on."), 15, GREY);
        ScrollView sv = new ScrollView(this); sv.addView(v);
        sheet(t("إذن إمكانية الوصول", "Accessibility permission"), sv, t("أوافق وافتح", "Agree and open"), () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        return false;
    }
    void permissions() {
        choose(t("الأذونات", "Permissions"), Arrays.asList(
            t("إمكانية الوصول: ", "Accessibility: ") + (Bot.me != null ? t("مفعّلة ✓", "On ✓") : t("مقفولة", "Off")),
            t("شرح التفعيل لو ظهر «إعداد مقيّد»", "Help: “Restricted setting”")), i -> {
            if (i == 0) { if (ready()) startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            else guide();
        });
    }
    void newPoint(Consumer<String> done) {
        if (!ready()) return;
        onPoint = done; Bot.me.pick(); moveTaskToBack(true);
        msg(t("روح للشاشة المطلوبة، حرّك الدايرة واضغط حفظ", "Go to the target screen, drag the circle, then save"));
    }
    void point(boolean optional, Consumer<String> done) {
        List<String> l = new ArrayList<>(); l.add(t("＋ نقطة جديدة بالدايرة", "＋ New point with circle"));
        if (optional) l.add(t("وسط الشاشة", "Screen center"));
        l.addAll(keys(points(this)));
        choose(t("المكان", "Location"), l, i -> { if (i == 0) newPoint(done); else done.accept(optional && i == 1 ? "" : l.get(i)); });
    }
    void step(String type, String v, String p, String n) {
        JSONObject o = new JSONObject(); put(o, "t", type); put(o, "v", v); put(o, "p", p); put(o, "n", n); saveSteps(steps().put(o));
    }
    String label(JSONObject o) { int r = o.optInt("r", 1); return name(o) + (r > 1 && !o.optString("t").equals("loop") ? "  ×" + r : ""); }
    String name(JSONObject o) {
        String v = o.optString("v"), p = o.optString("p");
        switch (o.optString("t")) {
            case "loop": return t("🔁 كرر اللي تحت ", "🔁 Repeat below ") + times(o.optInt("r", 1));
            case "end": return t("⤴ نهاية التكرار", "⤴ End of repeat");
            case "app":
                try { v = getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(v, 0)).toString(); } catch (Exception e) {}
                return t("افتح ", "Open ") + v;
            case "url": return t("افتح ", "Open ") + v;
            case "tap": return t("اضغط على ", "Tap ") + p;
            case "long": return t("ضغطة طويلة على ", "Long press ") + p;
            case "scroll": return t("سكرول " + v, "Scroll " + DIRS_EN[Math.max(0, Arrays.asList(DIRS).indexOf(v))]) + " " + o.optString("n") + "%" + (p.isEmpty() ? "" : " · " + p);
            case "text": return t("اكتب: ", "Type: ") + v;
            case "wait": return t("استنى " + v + " ثانية", "Wait " + v + " s");
            case "back": return t("رجوع", "Back");
            default: return t("الشاشة الرئيسية", "Home screen");
        }
    }
    void pickApp() {
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        List<String> names = new ArrayList<>(); List<Drawable> icons = new ArrayList<>();
        for (ResolveInfo a : apps) { names.add(a.loadLabel(pm).toString()); icons.add(a.loadIcon(pm)); }
        choose(t("اختار تطبيق", "Choose an app"), names, icons, k -> step("app", apps.get(k).activityInfo.packageName, "", ""));
    }
    void addStep() {
        choose(t("أضف خطوة", "Add step"), Arrays.asList(t("▣  افتح تطبيق", "▣  Open app"), t("◎  افتح موقع", "◎  Open website"), t("●  اضغط", "●  Tap"), t("◉  ضغطة طويلة", "◉  Long press"), t("↕  سكرول", "↕  Scroll"), t("✎  اكتب نص", "✎  Type text"), t("◷  استنى", "◷  Wait"), t("◀  رجوع", "◀  Back"), t("⌂  الشاشة الرئيسية", "⌂  Home screen")), i -> {
            if (i == 0) pickApp();
            else if (i == 1) ask(t("رابط الموقع", "Website link"), "https://", u -> step("url", u, "", ""));
            else if (i == 2 || i == 3) point(false, p -> step(i == 2 ? "tap" : "long", "", p, ""));
            else if (i == 4) choose(t("الاتجاه", "Direction"), Arrays.asList(arabic(this) ? DIRS : DIRS_EN), k ->
                choose(t("المقدار", "Distance"), Arrays.asList(t("صغير 25%", "Small 25%"), t("متوسط 50%", "Medium 50%"), t("كبير 75%", "Large 75%")), m ->
                    point(true, p -> step("scroll", DIRS[k], p, String.valueOf(25 * (m + 1))))));
            else if (i == 5) ask(t("النص", "Text"), "", s -> step("text", s, "", ""));
            else if (i == 6) ask(t("كام ثانية؟", "How many seconds?"), "2", s -> { if (s.matches("\\d+(\\.\\d+)?")) step("wait", s, "", ""); });
            else step(i == 7 ? "back" : "home", "", "", "");
        });
    }
    static String type(JSONArray a, int i) { return a.optJSONObject(i).optString("t"); }
    static JSONObject marker(String type, int r) { JSONObject o = new JSONObject(); put(o, "t", type); put(o, "r", r); return o; }
    /** يفك مجموعات التكرار لقائمة خطوات عادية */
    static JSONArray expand(JSONArray a, int from, int to) {
        JSONArray out = new JSONArray();
        for (int i = from; i < to && out.length() < 100000; i++) {
            if (type(a, i).equals("end")) continue;
            if (!type(a, i).equals("loop")) { out.put(a.optJSONObject(i)); continue; }
            int j = i + 1;
            for (int depth = 1; j < to; j++) {
                if (type(a, j).equals("loop")) depth++;
                if (type(a, j).equals("end") && --depth == 0) break;
            }
            if (j == to) continue;
            JSONArray body = expand(a, i + 1, j);
            for (int n = 0; n < a.optJSONObject(i).optInt("r", 1); n++)
                for (int k = 0; k < body.length() && out.length() < 100000; k++) out.put(body.optJSONObject(k));
            i = j;
        }
        return out;
    }
    void group() {
        JSONArray a = steps();
        if (a.length() == 0) { msg(t("ضيف خطوات الأول", "Add steps first")); return; }
        List<String> l = new ArrayList<>(); for (int i = 0; i < a.length(); i++) l.add((i + 1) + ".  " + label(a.optJSONObject(i)));
        choose(t("التكرار يبدأ من خطوة", "Repeat from step"), l, f -> choose(t("وينتهي عند خطوة", "Up to step"), l.subList(f, l.size()), x -> {
            int e = f + x, depth = 0;
            for (int i = f; i <= e && depth >= 0; i++) depth += type(a, i).equals("loop") ? 1 : type(a, i).equals("end") ? -1 : 0;
            if (depth != 0) { msg(t("الاختيار بيقطع مجموعة تكرار تانية", "Selection cuts another group")); return; }
            askCount(t("كرر المجموعة كام مرة؟", "Repeat group how many times?"), false, r -> {
                JSONArray out = new JSONArray();
                for (int i = 0; i < a.length(); i++) {
                    if (i == f) out.put(marker("loop", r));
                    out.put(a.optJSONObject(i));
                    if (i == e) out.put(marker("end", 1));
                }
                saveSteps(out);
            });
        }));
    }
    void editGroup(int i) {
        JSONArray a = steps(); boolean start = type(a, i).equals("loop");
        List<String> l = new ArrayList<>(Arrays.asList(t("✕  فك التكرار", "✕  Remove group"), t("↑  لفوق", "↑  Move up"), t("↓  لتحت", "↓  Move down")));
        if (start) l.add(t("✎  غيّر العدد", "✎  Change count"));
        choose(t("مجموعة التكرار", "Repeat group"), l, k -> {
            if (k == 3) { askCount(t("العدد", "Count"), false, r -> { put(a.optJSONObject(i), "r", r); saveSteps(a); }); return; }
            List<JSONObject> x = new ArrayList<>(); for (int j = 0; j < a.length(); j++) x.add(a.optJSONObject(j));
            if (k == 0) {
                int d = start ? 1 : -1, j = i + d;
                for (int depth = 1; j >= 0 && j < x.size(); j += d) {
                    if (type(a, j).equals(start ? "loop" : "end")) depth++;
                    if (type(a, j).equals(start ? "end" : "loop") && --depth == 0) break;
                }
                if (j >= 0 && j < x.size()) x.remove(Math.max(i, j));
                x.remove(j >= 0 && j < i ? j : i);
            } else { int to = i + (k == 1 ? -1 : 1); if (to >= 0 && to < x.size()) Collections.swap(x, i, to); }
            saveSteps(new JSONArray(x));
        });
    }
    void speed() {
        int[] ms = {500, 1500, 3000};
        choose(t("السرعة (الوقت بين الخطوات)", "Speed (delay between steps)"), Arrays.asList(t("سريع · نص ثانية", "Fast · 0.5s"), t("عادي · 1.5 ثانية", "Normal · 1.5s"), t("هادي · 3 ثواني", "Slow · 3s")),
            i -> { sp(this).edit().putInt("gap", ms[i]).apply(); msg(t("اتغيرت السرعة ✓", "Speed saved ✓")); });
    }
    void edit(int i) {
        String type = type(steps(), i);
        if (type.equals("loop") || type.equals("end")) { editGroup(i); return; }
        choose(t("الخطوة", "Step"), Arrays.asList(t("↑  لفوق", "↑  Move up"), t("↓  لتحت", "↓  Move down"), t("✕  امسح", "✕  Delete"), t("🔁  كرر الخطوة", "🔁  Repeat step"), t("❐  انسخ الخطوة", "❐  Duplicate step")), k -> {
            if (k == 4) { JSONArray s = steps(), out = new JSONArray(); for (int j = 0; j < s.length(); j++) { out.put(s.opt(j)); if (j == i) out.put(s.opt(j)); } saveSteps(out); return; }
            if (k == 3) { askCount(t("تكرار الخطوة", "Repeat step"), false, r -> { JSONArray s = steps(); put(s.optJSONObject(i), "r", r); saveSteps(s); }); return; }
            List<Object> l = new ArrayList<>(); JSONArray a = steps();
            for (int j = 0; j < a.length(); j++) l.add(a.opt(j));
            if (k == 2) l.remove(i);
            else { int to = i + (k == 0 ? -1 : 1); if (to >= 0 && to < l.size()) Collections.swap(l, i, to); }
            saveSteps(new JSONArray(l));
        });
    }
    void run(String name) { flow = name; if (ready()) { JSONArray a = steps(); moveTaskToBack(true); Bot.me.run(expand(a, 0, a.length()), reps(name)); } }
    int reps(String n) { return load(this, "reps").optInt(n, 1); }
    void setReps(String n, int r) { JSONObject o = load(this, "reps"); put(o, n, r); save("reps", o); }
    String times(int r) { return r == 0 ? t("لحد ما توقفه", "Until stopped") : r + t(" مرة", "×"); }
    void askCount(String title, boolean forever, IntConsumer ok) {
        int[] v = {1, 5, 10, 50, 100};
        List<String> l = new ArrayList<>(); for (int x : v) l.add(times(x));
        l.add(t("✎  عدد تاني", "✎  Custom")); if (forever) l.add("∞  " + times(0));
        choose(title, l, i -> {
            if (i < 5) ok.accept(v[i]);
            else if (i == 6) ok.accept(0);
            else ask(title, "", s -> { if (s.matches("[1-9]\\d{0,4}")) ok.accept(Integer.parseInt(s)); else msg(t("اكتب رقم من 1 لـ 99999", "Enter 1 to 99999")); });
        });
    }
    void guide() {
        TextView v = text(t("①  اضغط «افتح معلومات التطبيق» تحت\n\n②  اضغط ⋮ فوق\n\n③  اختار «السماح بالإعدادات المقيّدة» وأكّد بالبصمة أو الرمز\n\n④  ارجع هنا، واضغط «إمكانية الوصول» وفعّل FlowTap\n\nلو مش لاقي ⋮: جرّب تفعّل الخدمة مرة الأول، وبعدين ارجع للخطوة ①.", "① Tap “Open App info” below\n\n② Tap ⋮ at the top\n\n③ Choose “Allow restricted settings” and confirm\n\n④ Come back, tap Accessibility and turn FlowTap on\n\nNo ⋮ menu? Try enabling the service once first, then repeat step ①."), 16, WHITE);
        ScrollView sv = new ScrollView(this); sv.addView(v);
        sheet(t("طريقة التفعيل", "How to enable"), sv, t("افتح معلومات التطبيق", "Open App info"), () -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
    }
    void rename() {
        ask(t("احفظ باسم", "Save as"), flow, n -> {
            JSONObject f = load(this, "flows");
            if (!n.equals(flow) && f.has(n)) { msg(t("الاسم ده موجود", "Name already used")); return; }
            JSONArray a = steps(); setReps(n, reps(flow)); f.remove(flow); put(f, n, a); save("flows", f); flow = null; show(); msg(t("اتحفظ ✓", "Saved ✓"));
        });
    }
    void flowMenu(String n) {
        choose(n, Arrays.asList(t("✎  تعديل", "✎  Edit"), t("❐  نسخة منه", "❐  Duplicate"), t("✕  امسح", "✕  Delete")), k -> {
            JSONObject f = load(this, "flows");
            if (k == 0) flow = n;
            else if (k == 1) { String c = n + " (2)"; while (f.has(c)) c += " (2)"; put(f, c, f.optJSONArray(n)); save("flows", f); setReps(c, reps(n)); }
            else { sheet(t("تمسح ", "Delete ") + n + "?", null, t("امسح", "Delete"), () -> { f.remove(n); save("flows", f); setReps(n, 1); show(); }); return; }
            show();
        });
    }
    void showPoints() {
        List<String> l = keys(points(this)); l.add(0, t("＋ نقطة جديدة", "＋ New point"));
        choose(t("النقاط المحفوظة", "Saved points"), l, i -> {
            if (i == 0) newPoint(n -> {});
            else sheet(t("تمسح ", "Delete ") + l.get(i) + "?", null, t("امسح", "Delete"), () -> { JSONObject p = points(this); p.remove(l.get(i)); save("points", p); });
        });
    }
    void show() {
        getWindow().setStatusBarColor(BLACK); getWindow().setNavigationBarColor(BLACK);
        LinearLayout page = column(); page.setBackgroundColor(BLACK);
        page.setOnApplyWindowInsetsListener((v, in) -> { v.setPadding(dp(20), dp(16) + in.getSystemWindowInsetTop(), dp(20), dp(12) + in.getSystemWindowInsetBottom()); return in; });
        TextView title = text(flow == null ? "FlowTap" : flow, 30, WHITE); title.setTypeface(null, Typeface.BOLD); page.addView(title, -1, -2);
        page.addView(text(flow == null ? t("الورك فلو بتاعك", "Your workflows") : t("اضغط على أي خطوة لتعديلها", "Tap a step to edit it"), 14, GREY), -1, -2);
        ScrollView sv = new ScrollView(this); box = column(); sv.addView(box);
        if (flow == null) {
            LinearLayout top = new LinearLayout(this); top.setLayoutDirection(page.getLayoutDirection()); page.addView(top, -1, -2);
            TextView perm = button(top, Bot.me != null ? t("الأذونات ✓", "Permissions ✓") : t("⚠ فعّل الأذونات", "⚠ Permissions"), false, this::permissions);
            TextView lang = button(top, t("English", "العربية"), false, () -> { sp(this).edit().putString("lang", t("en", "ar")).apply(); show(); });
            for (TextView v : new TextView[]{perm, lang}) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1); p.setMargins(dp(4), dp(8), dp(4), dp(8)); v.setLayoutParams(p); }
            EditText search = field(t("ابحث في الورك فلو…", "Search workflows…"), query); place(page, search);
            watch(search, q -> { query = q; fill(); });
            page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1)); fill();
            button(page, t("النقاط المحفوظة", "Saved points"), false, this::showPoints);
            button(page, t("＋ ورك فلو جديد", "＋ New workflow"), true, () -> ask(t("اسم الورك فلو", "Workflow name"), "", n -> { flow = n; query = ""; saveSteps(steps()); }));
        } else {
            page.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            JSONArray a = steps();
            for (int i = 0, depth = 0; i < a.length(); i++) {
                int j = i; if (type(a, i).equals("end")) depth = Math.max(0, depth - 1);
                LinearLayout c = card(box, (i + 1) + ".  " + label(a.optJSONObject(i)), "", () -> edit(j));
                ((LinearLayout.LayoutParams) c.getLayoutParams()).setMarginStart(dp(24 * depth));
                if (type(a, i).equals("loop")) { c.setBackground(bg(BLACK, WHITE, 22)); depth++; }
                if (type(a, i).equals("end")) c.setBackground(bg(BLACK, WHITE, 22));
            }
            button(box, t("＋ أضف خطوة", "＋ Add step"), false, this::addStep);
            button(box, t("🔁 كرر مجموعة خطوات", "🔁 Repeat a group of steps"), false, this::group);
            button(box, t("⚡ السرعة", "⚡ Speed"), false, this::speed);
            button(box, t("🔁 تكرار الورك فلو: ", "🔁 Repeat workflow: ") + times(reps(flow)), false, () -> askCount(t("كام مرة؟", "How many times?"), true, r -> { setReps(flow, r); show(); }));
            button(page, t("▶ شغّل", "▶ Run"), true, () -> run(flow));
            button(page, t("حفظ", "Save"), false, this::rename);
        }
        setContentView(page);
    }
    void fill() {
        box.removeAllViews();
        JSONObject f = load(this, "flows");
        for (String n : keys(f)) {
            if (!match(n, query)) continue;
            LinearLayout c = card(box, n, f.optJSONArray(n).length() + t(" خطوة · ", " steps · ") + times(reps(n)), () -> { flow = n; show(); });
            c.setOnLongClickListener(v -> { flowMenu(n); return true; });
            button(c, t("▶ تشغيل", "▶ Run"), false, () -> { run(n); flow = null; });
        }
        if (box.getChildCount() == 0) box.addView(text(query.isEmpty() ? t("لسه مفيش ورك فلو. ابدأ بواحد جديد.", "No workflows yet. Create one.") : t("مفيش نتائج", "No results"), 15, GREY));
    }
}
