package com.flowtap;
import android.accessibilityservice.*;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.*;
import org.json.*;

public class Bot extends AccessibilityService {
    static Bot me;
    final Handler h = new Handler(Looper.getMainLooper());
    View target, bar;
    @Override protected void onServiceConnected() { me = this; }
    @Override public boolean onUnbind(Intent i) { stop(); me = null; return false; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    WindowManager wm() { return (WindowManager) getSystemService(WINDOW_SERVICE); }
    WindowManager.LayoutParams lp(int size, int gravity) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        return p;
    }
    Button btn(String t, Runnable r) { Button b = new Button(this); b.setText(t); b.setOnClickListener(v -> r.run()); b.setTextColor(Color.WHITE); b.setBackgroundColor(Color.BLACK); return b; }
    void clear() {
        if (target != null) wm().removeView(target);
        if (bar != null) wm().removeView(bar);
        target = bar = null;
    }

    /** دايرة قابلة للسحب لتحديد مكان */
    void pick() {
        clear();
        int s = (int) (64 * getResources().getDisplayMetrics().density);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL); g.setColor(0x66000000); g.setStroke(6, Color.WHITE);
        TextView c = new TextView(this);
        c.setText("+"); c.setTextColor(Color.WHITE); c.setTextSize(30); c.setGravity(Gravity.CENTER); c.setBackground(g);
        WindowManager.LayoutParams p = lp(s, Gravity.TOP | Gravity.LEFT);
        p.x = getResources().getDisplayMetrics().widthPixels / 2 - s / 2;
        p.y = getResources().getDisplayMetrics().heightPixels / 2 - s / 2;
        c.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy;
            public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { dx = p.x - e.getRawX(); dy = p.y - e.getRawY(); }
                if (e.getAction() == MotionEvent.ACTION_MOVE) { p.x = (int) (e.getRawX() + dx); p.y = (int) (e.getRawY() + dy); wm().updateViewLayout(v, p); }
                return true;
            }
        });
        LinearLayout l = new LinearLayout(this);
        l.addView(btn(Main.T(this, "✔ حفظ المكان", "✔ Save spot"), () -> {
            int[] at = new int[2]; target.getLocationOnScreen(at);
            clear(); back(at[0] + s / 2, at[1] + s / 2);
        }));
        l.addView(btn(Main.T(this, "✖ إلغاء", "✖ Cancel"), () -> { clear(); back(-1, -1); }));
        target = c; bar = l;
        wm().addView(target, p);
        wm().addView(bar, lp(-2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
    }
    void back(int x, int y) {
        startActivity(new Intent(this, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).putExtra("x", x).putExtra("y", y));
    }

    void stop() { h.removeCallbacksAndMessages(null); clear(); }
    boolean paused;
    Button counter;
    void run(JSONArray steps, int reps) {
        stop(); paused = false;
        if (steps.length() == 0) return;
        LinearLayout l = new LinearLayout(this);
        counter = btn("⏸", () -> { paused = !paused; counter.setText(paused ? "▶" : "⏸"); });
        l.addView(counter); l.addView(btn("■", this::stop));
        bar = l;
        WindowManager.LayoutParams p = lp(-2, Gravity.TOP | Gravity.RIGHT);
        p.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        wm().addView(bar, p);
        next(steps, 0, 1, 1, reps);
    }
    void next(JSONArray steps, int i, int k, int round, int reps) {
        if (paused) { h.postDelayed(() -> next(steps, i, k, round, reps), 300); return; }
        if (i >= steps.length()) {
            if (reps == 0 || round < reps) h.postDelayed(() -> next(steps, 0, 1, round + 1, reps), 500);
            else { stop(); toast(Main.T(this, "خلص الورك فلو ✅", "Workflow done ✅")); }
            return;
        }
        counter.setText("⏸ " + round + "/" + (reps == 0 ? "∞" : reps));
        int times = steps.optJSONObject(i).optInt("r", 1);
        long wait = Main.sp(this).getInt("gap", 1500);
        try {
            JSONObject s = steps.getJSONObject(i);
            String t = s.getString("t"), v = s.optString("v");
            int W, H; Point d = new Point(); wm().getDefaultDisplay().getRealSize(d); W = d.x; H = d.y;
            JSONArray at = Main.points(this).optJSONArray(s.optString("p"));
            if (!s.optString("p").isEmpty() && at == null) throw new Exception(Main.T(this, "النقطة مش موجودة: ", "Point not found: ") + s.optString("p"));
            float x = at == null ? W / 2f : at.getInt(0), y = at == null ? H / 2f : at.getInt(1);
            switch (t) {
                case "app": startActivity(getPackageManager().getLaunchIntentForPackage(v).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); wait = 2500; break;
                case "url": startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(v.contains("://") ? v : "https://" + v)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); wait = 3500; break;
                case "tap": swipe(x, y, x, y, 80); break;
                case "long": swipe(x, y, x, y, 900); break;
                case "scroll": {
                    float n = Integer.parseInt(s.optString("n", "50")) / 100f;
                    float ux = v.equals("يمين") ? 1 : v.equals("شمال") ? -1 : 0, uy = v.equals("تحت") ? 1 : v.equals("فوق") ? -1 : 0;
                    float mx = ux * W * n / 2, my = uy * H * n / 2;
                    swipe(clamp(x + mx, W), clamp(y + my, H), clamp(x - mx, W), clamp(y - my, H), 500);
                    break;
                }
                case "text": {
                    AccessibilityNodeInfo root = getRootInActiveWindow();
                    AccessibilityNodeInfo f = root == null ? null : root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
                    if (f == null) throw new Exception(Main.T(this, "اضغط على خانة الكتابة قبل خطوة الكتابة", "Tap a text field before typing"));
                    Bundle b = new Bundle(); b.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, v);
                    f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, b); break;
                }
                case "wait": wait = (long) (Double.parseDouble(v) * 1000); break;
                case "back": performGlobalAction(GLOBAL_ACTION_BACK); break;
                case "home": performGlobalAction(GLOBAL_ACTION_HOME); break;
            }
        } catch (Exception e) { stop(); toast(Main.T(this, "خطوة ", "Step ") + (i + 1) + ": " + e.getMessage()); return; }
        h.postDelayed(() -> next(steps, k < times ? i : i + 1, k < times ? k + 1 : 1, round, reps), wait);
    }
    static float clamp(float v, int max) { return Math.max(max * .05f, Math.min(max * .95f, v)); }
    void swipe(float x1, float y1, float x2, float y2, long ms) {
        Path p = new Path(); p.moveTo(x1, y1); if (x1 != x2 || y1 != y2) p.lineTo(x2, y2);
        dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p, 0, ms)).build(), null, null);
    }
    void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_LONG).show(); }
}
