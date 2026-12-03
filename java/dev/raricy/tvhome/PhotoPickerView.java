package dev.raricy.tvhome;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

public class PhotoPickerView extends View {

    public interface Callback {
        void onPhotoPicked();
        void onPhotoCancelled();
    }

    private static final int COLS = 4;
    private static final int COUNT = 8; // обои
    private static final int SLIDE_INDEX = 8; // переключатель слайдшоу

    private final Prefs prefs;
    private final Callback cb;
    private int focus;

    public PhotoPickerView(Context c, Prefs prefs, Callback cb) {
        super(c);
        this.prefs = prefs;
        this.cb = cb;
        this.focus = Math.max(0, Math.min(COUNT - 1, prefs.wallId()));
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    private static String label(int i) {
        switch (i) {
            case 0: return "Ambient";
            case 1: return "Lake";
            case 2: return "Waterfall";
            case 3: return "Coast";
            case 4: return "Mountains";
            case 5: return "Autumn";
            case 6: return "Sunflowers";
            default: return "Sunset";
        }
    }

    private static int res(int i) {
        return i == 0 ? R.drawable.wall : Ui.photoRes(i);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Ui.drawBackground(canvas, prefs.background());
        canvas.drawRect(0, 0, Ui.W, Ui.H, Ui.fill(0xA0000000));

        Paint title = Ui.text(44, 0xF0FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Wallpaper", Ui.px(92), Ui.px(78) + title.getTextSize() * 0.8f, title);
        Paint sub = Ui.text(24, 0x7AFFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Choose a photo for the home screen", Ui.px(94),
                Ui.px(78) + title.getTextSize() * 0.8f + Ui.px(34), sub);

        float tw = Ui.px(360), th = Ui.px(203), gapx = Ui.px(34), gapy = Ui.px(96);
        float totalW = COLS * tw + (COLS - 1) * gapx;
        float x0 = (Ui.W - totalW) / 2f;
        float y0 = Ui.px(232);
        int accent = prefs.accent();
        int current = prefs.wallId();

        for (int i = 0; i < COUNT; i++) {
            int col = i % COLS;
            int row = i / COLS;
            float x = x0 + col * (tw + gapx);
            float y = y0 + row * (th + gapy);
            RectF r = new RectF(x, y, x + tw, y + th);

            Bitmap bmp = Ui.photoThumb(getContext(), res(i), (int) tw, (int) th);
            if (bmp != null) {
                canvas.save();
                Path clip = new Path();
                clip.addRoundRect(r, Ui.px(26), Ui.px(26), Path.Direction.CW);
                canvas.clipPath(clip);
                canvas.drawBitmap(bmp, x, y, Ui.filterPaint());
                canvas.restore();
            }
            canvas.drawRoundRect(r, Ui.px(26), Ui.px(26), Ui.stroke(0x22FFFFFF, Ui.px(1)));

            if (i == focus) {
                RectF o = new RectF(r);
                o.inset(-Ui.px(8), -Ui.px(8));
                canvas.drawRoundRect(o, Ui.px(32), Ui.px(32), Ui.stroke(accent, Ui.px(5)));
            }
            if (i == current) {
                float bx = x + tw - Ui.px(26);
                float by = y + Ui.px(26);
                canvas.drawCircle(bx, by, Ui.px(19), Ui.fill(accent));
                Paint tick = Ui.stroke(0xFFFFFFFF, Ui.px(3.6f));
                tick.setStrokeCap(Paint.Cap.ROUND);
                canvas.drawLine(bx - Ui.px(8), by, bx - Ui.px(2), by + Ui.px(7), tick);
                canvas.drawLine(bx - Ui.px(2), by + Ui.px(7), bx + Ui.px(9), by - Ui.px(7), tick);
            }

            Paint lp = Ui.text(23, i == focus ? 0xFFFFFFFF : 0x96FFFFFF, Ui.TF, Paint.Align.CENTER);
            canvas.drawText(label(i), x + tw / 2, y + th + Ui.px(30) + lp.getTextSize() * 0.8f, lp);
        }

        // slideshow toggle
        boolean slide = prefs.slideshow();
        float pw = Ui.px(420), ph = Ui.px(64);
        float pxx = (Ui.W - pw) / 2f, pyy = Ui.H - Ui.px(150);
        RectF pill = new RectF(pxx, pyy, pxx + pw, pyy + ph);
        canvas.drawRoundRect(pill, Ui.px(20), Ui.px(20), Ui.fill(slide ? 0x1AFFFFFF : 0x0AFFFFFF));
        canvas.drawRoundRect(pill, Ui.px(20), Ui.px(20),
                Ui.stroke(slide ? accent : 0x2AFFFFFF, slide ? Ui.px(2.5f) : Ui.px(1)));
        if (focus == SLIDE_INDEX) {
            RectF o = new RectF(pill);
            o.inset(-Ui.px(5), -Ui.px(5));
            canvas.drawRoundRect(o, Ui.px(24), Ui.px(24), Ui.stroke(0xCCFFFFFF, Ui.px(2)));
        }
        Paint pl = Ui.text(24, 0xE6FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Slideshow", pxx + Ui.px(28), pyy + ph / 2f + pl.getTextSize() * 0.35f, pl);
        Paint pv = Ui.text(24, slide ? accent : 0x8CFFFFFF, Ui.TF_MEDIUM, Paint.Align.RIGHT);
        canvas.drawText(slide ? "On" : "Off", pxx + pw - Ui.px(28), pyy + ph / 2f + pv.getTextSize() * 0.35f, pv);

    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (focus < SLIDE_INDEX && focus > 0) { focus--; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (focus < SLIDE_INDEX && focus < COUNT - 1) { focus++; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (focus == SLIDE_INDEX) { focus = 4; invalidate(); }
                else if (focus >= COLS) { focus -= COLS; invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focus < SLIDE_INDEX) {
                    if (focus + COLS < COUNT) { focus += COLS; invalidate(); }
                    else { focus = SLIDE_INDEX; invalidate(); }
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (focus == SLIDE_INDEX) {
                    prefs.setSlideshow(!prefs.slideshow());
                    invalidate();
                    return true;
                }
                prefs.setWallId(focus);
                prefs.setBackground(Prefs.BG_WALLPAPER);
                Ui.reloadWallpaper(getContext());
                cb.onPhotoPicked();
                return true;
            case KeyEvent.KEYCODE_BACK:
                cb.onPhotoCancelled();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
