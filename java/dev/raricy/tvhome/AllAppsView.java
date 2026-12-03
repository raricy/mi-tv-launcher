package dev.raricy.tvhome;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

import java.util.List;

public class AllAppsView extends View {

    public interface Callback {
        void onAllAppsBack();
        void onLaunch(AppRepo.App app);
    }

    private static final int COLS = 6;
    private static final int ROWS = 3;
    private static final int PER_PAGE = COLS * ROWS;

    private final AppRepo repo;
    private final Callback cb;

    private int page = 0;
    private int focus = 0;

    public AllAppsView(Context c, AppRepo repo, Callback cb) {
        super(c);
        this.repo = repo;
        this.cb = cb;
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    public void reload() {
        page = 0;
        focus = 0;
        invalidate();
    }

    private int pages() {
        return Math.max(1, (repo.apps.size() + PER_PAGE - 1) / PER_PAGE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Ui.drawBackground(canvas, Prefs.get(getContext()).background());

        Paint title = Ui.text(44, 0xF0FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("All Apps", Ui.px(92), Ui.px(78) + title.getTextSize() * 0.8f, title);

        List<AppRepo.App> apps = repo.apps;
        int start = page * PER_PAGE;
        int end = Math.min(apps.size(), start + PER_PAGE);

        float size = Ui.px(160);
        float gapx = Ui.px(60);
        float pitch = Ui.px(244);
        float totalW = COLS * size + (COLS - 1) * gapx;
        float x0 = (Ui.W - totalW) / 2f;
        float y0 = Ui.px(226);
        int accent = Prefs.get(getContext()).accent();

        for (int i = start; i < end; i++) {
            int idx = i - start;
            int col = idx % COLS;
            int row = idx / COLS;
            float x = x0 + col * (size + gapx);
            float y = y0 + row * pitch;
            AppRepo.App app = apps.get(i);

            if (i == focus) {
                float pad = Ui.px(12);
                RectF r = new RectF(x - pad, y - pad, x + size + pad, y + size + pad);
                canvas.drawRoundRect(r, Ui.px(38) + pad, Ui.px(38) + pad,
                        Ui.stroke((0x55 << 24) | (accent & 0xFFFFFF), Ui.px(14)));
                canvas.drawRoundRect(r, Ui.px(38) + pad, Ui.px(38) + pad, Ui.stroke(accent, Ui.px(5)));
            }
            canvas.drawBitmap(Ui.icon(getContext(), app.pkg, (int) size), x, y, null);

            Paint label = Ui.text(23, i == focus ? 0xFFFFFFFF : 0xB4FFFFFF, Ui.TF_MEDIUM, Paint.Align.CENTER);
            String text = app.label;
            if (text.length() > 18) text = text.substring(0, 17) + "…";
            canvas.drawText(text, x + size / 2, y + size + Ui.px(30) + label.getTextSize() * 0.8f, label);
        }

        if (pages() > 1) {
            float cx = Ui.W / 2f;
            float cy = Ui.H - Ui.px(46);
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
        int col = (focus - page * PER_PAGE) % COLS;
        int row = (focus - page * PER_PAGE) / COLS;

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
                cb.onLaunch(repo.apps.get(focus));
                return true;
            case KeyEvent.KEYCODE_BACK:
                cb.onAllAppsBack();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
