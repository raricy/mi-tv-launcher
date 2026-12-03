package dev.raricy.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

import java.util.List;

public class FavoritesView extends View {

    public interface Callback {
        void onFavoritesDone();
    }

    private static final int COLS = 6;
    private static final int ROWS = 3;
    private static final int PER_PAGE = COLS * ROWS;
    private static final int MAX_FAVORITES = 8;

    private final AppRepo repo;
    private final Prefs prefs;
    private final Callback cb;

    private int page = 0;
    private int focus = 0;

    public FavoritesView(Context c, AppRepo repo, Prefs prefs, Callback cb) {
        super(c);
        this.repo = repo;
        this.prefs = prefs;
        this.cb = cb;
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    private int pages() {
        return Math.max(1, (repo.apps.size() + PER_PAGE - 1) / PER_PAGE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Ui.drawBackground(canvas, prefs.background());
        canvas.drawRect(0, 0, Ui.W, Ui.H, Ui.fill(0xA0000000));

        Paint title = Ui.text(44, 0xF0FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Favorites", Ui.px(92), Ui.px(78) + title.getTextSize() * 0.8f, title);

        Paint sub = Ui.text(24, 0x7AFFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Choose up to " + MAX_FAVORITES + " apps for the dock", Ui.px(94),
                Ui.px(78) + title.getTextSize() * 0.8f + Ui.px(34), sub);

        List<AppRepo.App> apps = repo.apps;
        List<String> selected = prefs.favorites();
        int start = page * PER_PAGE;
        int end = Math.min(apps.size(), start + PER_PAGE);

        float size = Ui.px(150);
        float gapx = Ui.px(58);
        float pitch = Ui.px(238);
        float totalW = COLS * size + (COLS - 1) * gapx;
        float x0 = (Ui.W - totalW) / 2f;
        float y0 = Ui.px(236);
        int accent = prefs.accent();

        for (int i = start; i < end; i++) {
            int idx = i - start;
            int col = idx % COLS;
            int row = idx / COLS;
            float x = x0 + col * (size + gapx);
            float y = y0 + row * pitch;
            AppRepo.App app = apps.get(i);
            boolean isSel = selected.contains(app.pkg);

            if (i == focus) {
                float pad = Ui.px(10);
                RectF r = new RectF(x - pad, y - pad, x + size + pad, y + size + pad);
                canvas.drawRoundRect(r, Ui.px(36) + pad, Ui.px(36) + pad, Ui.stroke(accent, Ui.px(5)));
            }
            canvas.drawBitmap(Ui.icon(getContext(), app.pkg, (int) size), x, y, null);

            // check badge
            float bx = x + size - Ui.px(12);
            float by = y + Ui.px(6);
            if (isSel) {
                canvas.drawCircle(bx, by, Ui.px(17), Ui.fill(accent));
                Paint tick = Ui.stroke(0xFFFFFFFF, Ui.px(3.4f));
                tick.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(bx - Ui.px(7), by, bx - Ui.px(1.5f), by + Ui.px(6), tick);
                canvas.drawLine(bx - Ui.px(1.5f), by + Ui.px(6), bx + Ui.px(8), by - Ui.px(6), tick);
            } else {
                canvas.drawCircle(bx, by, Ui.px(15), Ui.fill(0x55000000));
                canvas.drawCircle(bx, by, Ui.px(15), Ui.stroke(0x77FFFFFF, Ui.px(2)));
            }

            Paint label = Ui.text(21, i == focus ? 0xFFFFFFFF : 0x96FFFFFF, Ui.TF, Paint.Align.CENTER);
            String text = app.label;
            if (text.length() > 18) text = text.substring(0, 17) + "…";
            canvas.drawText(text, x + size / 2, y + size + Ui.px(26) + label.getTextSize() * 0.8f, label);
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
        int count = repo.apps.size();
        if (count == 0) return super.onKeyDown(keyCode, event);
        int local = focus - page * PER_PAGE;
        int col = local % COLS;
        int row = local / COLS;

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (col > 0 && focus > 0) focus--;
                else if (page > 0) { page--; focus = Math.min(count - 1, page * PER_PAGE + PER_PAGE - 1); }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (col < COLS - 1 && focus < count - 1) focus++;
                else if (page < pages() - 1) { page++; focus = Math.min(count - 1, page * PER_PAGE); }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (row > 0) { focus -= COLS; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focus + COLS < count && row < ROWS - 1) { focus += COLS; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                toggle(repo.apps.get(focus));
                return true;
            case KeyEvent.KEYCODE_BACK:
                cb.onFavoritesDone();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private void toggle(AppRepo.App app) {
        List<String> selected = prefs.favorites();
        if (selected.contains(app.pkg)) {
            if (selected.size() > 1) selected.remove(app.pkg);
        } else if (selected.size() < MAX_FAVORITES) {
            selected.add(app.pkg);
        }
        prefs.setFavorites(selected);
        invalidate();
    }
}
