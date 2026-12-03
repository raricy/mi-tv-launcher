package dev.raricy.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

import java.util.List;

/** App picker for Mi button */
public class AppPickerView extends View {

    public interface Callback {
        void onPicked();
        void onCancelled();
    }

    private static final int COLS = 6;
    private static final int ROWS = 3;
    private static final int PER_PAGE = COLS * ROWS;

    private final AppRepo repo;
    private final Prefs prefs;
    private final Callback cb;

    private int page = 0;
    private int focus = 0;

    public AppPickerView(Context c, AppRepo repo, Prefs prefs, Callback cb) {
        super(c);
        this.repo = repo;
        this.prefs = prefs;
        this.cb = cb;
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    private int count() {
        return repo.apps.size() + 1; // + All Apps
    }

    private int pages() {
        return Math.max(1, (count() + PER_PAGE - 1) / PER_PAGE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Ui.drawBackground(canvas, prefs.background());
        canvas.drawRect(0, 0, Ui.W, Ui.H, Ui.fill(0xA0000000));

        Paint title = Ui.text(44, 0xF0FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Mi button", Ui.px(92), Ui.px(78) + title.getTextSize() * 0.8f, title);
        Paint sub = Ui.text(24, 0x7AFFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Choose what the Mi key opens", Ui.px(94),
                Ui.px(78) + title.getTextSize() * 0.8f + Ui.px(34), sub);

        float size = Ui.px(150);
        float gapx = Ui.px(58);
        float pitch = Ui.px(238);
        float totalW = COLS * size + (COLS - 1) * gapx;
        float x0 = (Ui.W - totalW) / 2f;
        float y0 = Ui.px(236);
        int accent = prefs.accent();
        String current = prefs.miPackage();

        int start = page * PER_PAGE;
        int end = Math.min(count(), start + PER_PAGE);
        for (int i = start; i < end; i++) {
            int idx = i - start;
            int col = idx % COLS;
            int row = idx / COLS;
            float x = x0 + col * (size + gapx);
            float y = y0 + row * pitch;

            String pkg;
            String label;
            if (i == 0) {
                pkg = Prefs.MI_ALL;
                label = "All Apps";
            } else {
                AppRepo.App app = repo.apps.get(i - 1);
                pkg = app.pkg;
                label = app.label;
            }
            boolean selected = current.equals(pkg);

            if (i == focus) {
                float pad = Ui.px(10);
                RectF r = new RectF(x - pad, y - pad, x + size + pad, y + size + pad);
                canvas.drawRoundRect(r, Ui.px(36) + pad, Ui.px(36) + pad, Ui.stroke(accent, Ui.px(5)));
            }

            if (i == 0) {
                RectF r = new RectF(x, y, x + size, y + size);
                canvas.drawRoundRect(r, Ui.px(40), Ui.px(40), Ui.fill(0x1AFFFFFF));
                canvas.drawRoundRect(r, Ui.px(40), Ui.px(40), Ui.stroke(0x33FFFFFF, Ui.px(1.5f)));
                Ui.glyphGrid(canvas, x + size / 2, y + size / 2, 0xE0FFFFFF);
            } else {
                canvas.drawBitmap(Ui.icon(getContext(), pkg, (int) size), x, y, null);
            }

            if (selected) {
                float bx = x + size - Ui.px(10);
                float by = y + Ui.px(8);
                canvas.drawCircle(bx, by, Ui.px(17), Ui.fill(accent));
                Paint tick = Ui.stroke(0xFFFFFFFF, Ui.px(3.4f));
                tick.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(bx - Ui.px(7), by, bx - Ui.px(1.5f), by + Ui.px(6), tick);
                canvas.drawLine(bx - Ui.px(1.5f), by + Ui.px(6), bx + Ui.px(8), by - Ui.px(6), tick);
            }

            Paint lp = Ui.text(21, i == focus ? 0xFFFFFFFF : 0x96FFFFFF, Ui.TF, Paint.Align.CENTER);
            String text = label;
            if (text.length() > 18) text = text.substring(0, 17) + "…";
            canvas.drawText(text, x + size / 2, y + size + Ui.px(26) + lp.getTextSize() * 0.8f, lp);
        }

        if (pages() > 1) {
            float cx = Ui.W / 2f;
            float cy = Ui.H - Ui.px(40);
            for (int p = 0; p < pages(); p++) {
                Paint dot = Ui.fill(p == page ? 0xDCFFFFFF : 0x46FFFFFF);
                canvas.drawCircle(cx + (p - (pages() - 1) / 2f) * Ui.px(34), cy, Ui.px(4.5f), dot);
            }
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int total = count();
        int local = focus - page * PER_PAGE;
        int col = local % COLS;
        int row = local / COLS;

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (col > 0 && focus > 0) focus--;
                else if (page > 0) { page--; focus = Math.min(total - 1, page * PER_PAGE + PER_PAGE - 1); }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (col < COLS - 1 && focus < total - 1) focus++;
                else if (page < pages() - 1) { page++; focus = Math.min(total - 1, page * PER_PAGE); }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (row > 0) { focus -= COLS; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focus + COLS < total && row < ROWS - 1) { focus += COLS; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (focus == 0) prefs.setMiPackage(Prefs.MI_ALL);
                else prefs.setMiPackage(repo.apps.get(focus - 1).pkg);
                cb.onPicked();
                return true;
            case KeyEvent.KEYCODE_BACK:
                cb.onCancelled();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
