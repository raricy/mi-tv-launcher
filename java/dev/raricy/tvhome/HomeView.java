package dev.raricy.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.animation.ValueAnimator;
import android.graphics.Rect;
import android.view.animation.LinearInterpolator;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class HomeView extends View {

    public interface Callback {
        void onOpenAllApps();
        void onOpenSettings();
        void onLaunch(AppRepo.App app);
    }

    private final AppRepo repo;
    private final Prefs prefs;
    private final Callback cb;
    private final List<AppRepo.App> favs = new ArrayList<>();

    private int focus = 0; // 0..n-1 — приложения, n — All Apps, n+1 — Settings
    private Bitmap dock;
    private int dockW, dockH, dockX, dockY, dockFavCount = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Bitmap fadeFrom;
    private float fadeT = 1f;
    private final Paint fadePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final SimpleDateFormat fmt = new SimpleDateFormat("EEE d | HH:mm", Locale.ENGLISH);
    private final Runnable tick = new ClockTicker();
    private final Runnable slide = new SlideTicker();

    /** Named class, not anonymous: d8 8.2 crashes on EnclosingMethod without a name. */
    private final class ClockTicker implements Runnable {
        @Override
        public void run() {
            invalidate();
            handler.postDelayed(this, 15000);
        }
    }

    private void startCrossfade() {
        fadeFrom = Ui.wallpaper;
        Ui.reloadWallpaper(getContext());
        fadeT = 0f;
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(900);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                fadeT = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        a.start();
    }

    private final class SlideTicker implements Runnable {
        @Override
        public void run() {
            if (prefs.slideshow() && prefs.background() == Prefs.BG_WALLPAPER) {
                int next = (prefs.wallId() + 1) % 8;
                prefs.setWallId(next);
                startCrossfade();
            }
            handler.postDelayed(this, 60000);
        }
    }

    public HomeView(Context c, AppRepo repo, Prefs prefs, Callback cb) {
        super(c);
        this.repo = repo;
        this.prefs = prefs;
        this.cb = cb;
        setFocusable(true);
        setFocusableInTouchMode(true);
        refreshFavorites();
    }

    public void refreshFavorites() {
        favs.clear();
        for (String pkg : prefs.favorites()) {
            AppRepo.App a = repo.find(pkg);
            if (a != null) favs.add(a);
        }
        clampFocus();
        dockFavCount = -1;
        invalidate();
    }

    private void clampFocus() {
        int n = favs.size();
        if (focus < 0) focus = 0;
        if (focus > n + 1) focus = n + 1;
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        handler.postDelayed(tick, 1000);
        handler.postDelayed(slide, 60000);
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(tick);
        handler.removeCallbacks(slide);
        super.onDetachedFromWindow();
    }

    private float iconSize() { return Ui.px(112); }
    private float gap() { return Ui.px(22); }
    private float pad() { return Ui.px(26); }
    private float btn() { return Ui.px(64); }
    private float btnGap() { return Ui.px(18); }
    private float divPad() { return Ui.px(26); }

    private void buildDock() {
        int n = favs.size();
        int content = (int) (n * iconSize() + Math.max(0, n - 1) * gap()
                + divPad() + 1 + divPad() + btn() + btnGap() + btn());
        dockW = (int) (pad() * 2 + content);
        dockH = (int) Ui.px(176);
        dockX = (Ui.W - dockW) / 2;
        dockY = (int) (Ui.H * 0.95f) - dockH;
        int m = (int) Ui.px(18);
        Rect src = new Rect(dockX - m, dockY - m, dockX + dockW + m, dockY + dockH + m);
        dock = Ui.glassPanel(dockW, dockH, Ui.px(44), src, 140, 14);
        dockFavCount = n;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (fadeFrom != null && fadeT < 1f && prefs.background() == Prefs.BG_WALLPAPER) {
            canvas.drawBitmap(fadeFrom, 0, 0, null);
            fadePaint.setAlpha((int) (255 * fadeT));
            canvas.drawBitmap(Ui.wallpaper, 0, 0, fadePaint);
            Ui.drawScrim(canvas);
        } else {
            Ui.drawBackground(canvas, prefs.background());
        }
        drawClock(canvas);

        if (dock == null || dockFavCount != favs.size()) buildDock();
        if (dock != null) canvas.drawBitmap(dock, dockX, dockY, null);

        drawFavorites(canvas);
        drawButtons(canvas);

        super.onDraw(canvas);
    }

    private void drawClock(Canvas canvas) {
        Paint p = Ui.text(50, 0xF2FFFFFF, Ui.TF_MEDIUM, Paint.Align.RIGHT);
        canvas.drawText(fmt.format(new java.util.Date()), Ui.W - Ui.px(88), Ui.px(82) + p.getTextSize() * 0.8f, p);
    }

    private void drawFavorites(Canvas canvas) {
        float icon = iconSize();
        float y = dockY + (dockH - icon) / 2f;
        float x = dockX + pad();
        int accent = prefs.accent();
        for (int i = 0; i < favs.size(); i++) {
            Bitmap bmp = Ui.icon(getContext(), favs.get(i).pkg, (int) icon);
            if (focus == i) drawFocusRing(canvas, x, y, icon, accent, false);
            canvas.drawBitmap(bmp, x, y, null);
            x += icon + gap();
        }
    }

    private void drawButtons(Canvas canvas) {
        float icon = iconSize();
        int n = favs.size();
        float dividerX = dockX + pad() + n * icon + Math.max(0, n - 1) * gap() + divPad();
        Paint line = Ui.stroke(0x26FFFFFF, Ui.px(1));
        canvas.drawLine(dividerX, dockY + Ui.px(34), dividerX, dockY + dockH - Ui.px(34), line);

        float b = btn();
        float by = dockY + (dockH - b) / 2f;
        float bx = dividerX + divPad();
        int accent = prefs.accent();

        // All Apps
        if (focus == n) drawFocusRing(canvas, bx, by, b, accent, true);
        Paint circle = Ui.fill(0x14FFFFFF);
        canvas.drawCircle(bx + b / 2, by + b / 2, b / 2, circle);
        canvas.drawCircle(bx + b / 2, by + b / 2, b / 2, Ui.stroke(0x22FFFFFF, Ui.px(1)));
        Ui.glyphGrid(canvas, bx + b / 2, by + b / 2, 0xCCFFFFFF);

        bx += b + btnGap();
        // Settings
        if (focus == n + 1) drawFocusRing(canvas, bx, by, b, accent, true);
        canvas.drawCircle(bx + b / 2, by + b / 2, b / 2, circle);
        canvas.drawCircle(bx + b / 2, by + b / 2, b / 2, Ui.stroke(0x22FFFFFF, Ui.px(1)));
        Ui.glyphGear(canvas, bx + b / 2, by + b / 2, 0xCCFFFFFF);
    }

    private void drawFocusRing(Canvas canvas, float x, float y, float size, int accent, boolean circle) {
        float pad = Ui.px(12);
        int rgb = accent & 0x00FFFFFF;
        if (circle) {
            float cx = x + size / 2, cy = y + size / 2;
            canvas.drawCircle(cx, cy, size / 2 + pad, Ui.stroke((0x55 << 24) | rgb, Ui.px(14)));
            canvas.drawCircle(cx, cy, size / 2 + pad, Ui.stroke(accent, Ui.px(5)));
        } else {
            RectF r = new RectF(x - pad, y - pad, x + size + pad, y + size + pad);
            float rad = Ui.px(38) + pad;
            canvas.drawRoundRect(r, rad, rad, Ui.stroke((0x55 << 24) | rgb, Ui.px(14)));
            canvas.drawRoundRect(r, rad, rad, Ui.stroke(accent, Ui.px(5)));
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int n = favs.size();
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (focus > 0) { focus--; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (focus < n + 1) { focus++; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                activate();
                return true;
            case KeyEvent.KEYCODE_MENU:
                cb.onOpenSettings();
                return true;
            case KeyEvent.KEYCODE_BACK:
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    @Override
    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
            cb.onOpenSettings();
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    private void activate() {
        int n = favs.size();
        if (focus < n) {
            cb.onLaunch(favs.get(focus));
        } else if (focus == n) {
            cb.onOpenAllApps();
        } else {
            cb.onOpenSettings();
        }
    }
}
