package dev.raricy.tvhome;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.KeyEvent;
import android.view.View;

public class SettingsView extends View {

    public interface Callback {
        void onSettingsClose();
        void onOpenFavorites();
        void onOpenMiPicker();
        void onOpenPhotoPicker();
        void onOpenTvSettings();
    }

    private static final int ROW_ACCENT = 0;
    private static final int ROW_BG = 1;
    private static final int ROW_FAV = 2;
    private static final int ROW_MI = 3;
    private static final int ROW_TV = 4;
    private static final int ROWS = 5;

    private final Prefs prefs;
    private final Callback cb;

    private int row = 0;
    private int valueFocus = 0;

    private int panelW, panelH, px, py;
    private Bitmap panel;
    private int panelKey = -1;

    public SettingsView(Context c, Prefs prefs, Callback cb) {
        super(c);
        this.prefs = prefs;
        this.cb = cb;
        setFocusable(true);
        setFocusableInTouchMode(true);
        syncValueFocus();
    }

    private void syncValueFocus() {
        if (row == ROW_ACCENT) {
            valueFocus = 0;
            for (int i = 0; i < Prefs.ACCENTS.length; i++) {
                if (Prefs.ACCENTS[i] == prefs.accent()) valueFocus = i;
            }
        } else if (row == ROW_BG) {
            valueFocus = prefs.background();
        } else {
            valueFocus = 0;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        Ui.drawBackground(canvas, prefs.background());
        canvas.drawRect(0, 0, Ui.W, Ui.H, Ui.fill(0x96000000));

        panelW = (int) Ui.px(1120);
        panelH = (int) Ui.px(1000);
        px = (Ui.W - panelW) / 2;
        py = (Ui.H - panelH) / 2;
        int key = prefs.background();
        if (panel == null || panelKey != key) {
            Rect src = new Rect(px - (int) Ui.px(18), py - (int) Ui.px(18),
                    px + panelW + (int) Ui.px(18), py + panelH + (int) Ui.px(18));
            panel = Ui.glassPanel(panelW, panelH, Ui.px(52), src, 107, 10);
            panelKey = key;
        }
        canvas.drawBitmap(panel, px, py, null);

        Paint title = Ui.text(40, 0xF2FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText("Settings", px + Ui.px(64), py + Ui.px(48) + title.getTextSize() * 0.8f, title);

        drawAccentRow(canvas);
        drawBackgroundRow(canvas);
        drawSimpleRow(canvas, ROW_FAV, "Favorites", "Choose apps", py + Ui.px(512));
        drawSimpleRow(canvas, ROW_MI, "Mi button", miName(), py + Ui.px(676));
        drawSimpleRow(canvas, ROW_TV, "TV settings", "Open TV settings", py + Ui.px(840));

    }

    private String miName() {
        String pkg = prefs.miPackage();
        if (Prefs.MI_ALL.equals(pkg)) return "All Apps";
        try {
            return getContext().getPackageManager().getApplicationLabel(
                    getContext().getPackageManager().getApplicationInfo(pkg, 0)).toString();
        } catch (Throwable t) {
            return pkg;
        }
    }

    private Paint labelPaint(boolean focused) {
        return Ui.text(23, focused ? 0xF0FFFFFF : 0x8CFFFFFF, Ui.TF, Paint.Align.LEFT);
    }

    private void drawAccentRow(Canvas canvas) {
        float y = py + Ui.px(150);
        boolean focused = row == ROW_ACCENT;
        canvas.drawText("Accent color", px + Ui.px(64), y, labelPaint(focused));

        int current = prefs.accent();
        for (int i = 0; i < Prefs.ACCENTS.length; i++) {
            float cx = px + Ui.px(100) + i * Ui.px(82);
            float cy = y + Ui.px(70);
            boolean selected = Prefs.ACCENTS[i] == current;
            boolean vf = focused && valueFocus == i;

            canvas.drawCircle(cx, cy, Ui.px(24), Ui.fill(Prefs.ACCENTS[i]));
            if (selected) {
                canvas.drawCircle(cx, cy, Ui.px(32), Ui.stroke(Prefs.ACCENTS[i], Ui.px(3.5f)));
            }
            if (vf) {
                RectF r = new RectF(cx - Ui.px(40), cy - Ui.px(40), cx + Ui.px(40), cy + Ui.px(40));
                canvas.drawRoundRect(r, Ui.px(16), Ui.px(16), Ui.stroke(prefs.accent(), Ui.px(2.5f)));
            }
        }
    }

    private void drawBackgroundRow(Canvas canvas) {
        float y = py + Ui.px(300);
        boolean focused = row == ROW_BG;
        canvas.drawText("Background", px + Ui.px(64), y, labelPaint(focused));

        String[] names = {"Wallpaper", "Gradient", "Dark"};
        int current = prefs.background();
        for (int i = 0; i < 3; i++) {
            float cx = px + Ui.px(64) + i * (Ui.px(300) + Ui.px(22));
            float top = y + Ui.px(38);
            RectF r = new RectF(cx, top, cx + Ui.px(300), top + Ui.px(112));
            boolean selected = i == current;
            boolean vf = focused && valueFocus == i;

            canvas.drawRoundRect(r, Ui.px(22), Ui.px(22), Ui.fill(selected ? 0x18FFFFFF : 0x08FFFFFF));
            canvas.drawRoundRect(r, Ui.px(22), Ui.px(22),
                    Ui.stroke(selected ? prefs.accent() : 0x1AFFFFFF, selected ? Ui.px(2.5f) : Ui.px(1)));
            if (vf) {
                RectF o = new RectF(r);
                o.inset(-Ui.px(5), -Ui.px(5));
                canvas.drawRoundRect(o, Ui.px(26), Ui.px(26), Ui.stroke(0xCCFFFFFF, Ui.px(2)));
            }

            RectF thumb = new RectF(cx + Ui.px(14), top + Ui.px(8), cx + Ui.px(110), top + Ui.px(104));
            if (i == 0 && Ui.wallpaper != null) {
                Rect src = new Rect(0, 0, Ui.wallpaper.getWidth(), Ui.wallpaper.getHeight());
                canvas.save();
                android.graphics.Path clip = new android.graphics.Path();
                clip.addRoundRect(thumb, Ui.px(14), Ui.px(14), android.graphics.Path.Direction.CW);
                canvas.clipPath(clip);
                canvas.drawBitmap(Ui.wallpaper, src, thumb, Ui.filterPaint());
                canvas.restore();
            } else if (i == 1) {
                Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
                g.setShader(new LinearGradient(thumb.left, thumb.top, thumb.right, thumb.bottom,
                        new int[]{0xFF3A2A8C, 0xFF7A3AA0, 0xFF2A1A5C}, null, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(thumb, Ui.px(14), Ui.px(14), g);
            } else {
                canvas.drawRoundRect(thumb, Ui.px(14), Ui.px(14), Ui.fill(0xFF0A0A0C));
            }
            Paint name = Ui.text(24, selected ? 0xEBFFFFFF : 0x96FFFFFF, Ui.TF, Paint.Align.LEFT);
            canvas.drawText(names[i], cx + Ui.px(128), top + Ui.px(64), name);
            if (i == 0) {
                Paint chev = Ui.text(26, 0x8CFFFFFF, Ui.TF, Paint.Align.RIGHT);
                canvas.drawText("›", cx + Ui.px(300) - Ui.px(16), top + Ui.px(64), chev);
            }
        }
    }

    private void drawSimpleRow(Canvas canvas, int rowIndex, String label, String value, float y) {
        boolean focused = row == rowIndex;
        canvas.drawText(label, px + Ui.px(64), y, labelPaint(focused));

        float top = y + Ui.px(36);
        RectF r = new RectF(px + Ui.px(64), top, px + Ui.px(64) + Ui.px(460), top + Ui.px(72));
        canvas.drawRoundRect(r, Ui.px(18), Ui.px(18), Ui.fill(focused ? 0x1AFFFFFF : 0x10FFFFFF));
        canvas.drawRoundRect(r, Ui.px(18), Ui.px(18),
                Ui.stroke(focused ? prefs.accent() : 0x1AFFFFFF, focused ? Ui.px(2.5f) : Ui.px(1)));

        Paint p = Ui.text(25, 0xE1FFFFFF, Ui.TF, Paint.Align.LEFT);
        canvas.drawText(value, r.left + Ui.px(28), top + r.height() / 2f + p.getTextSize() * 0.35f, p);

        Paint c = Ui.text(30, 0x8CFFFFFF, Ui.TF, Paint.Align.RIGHT);
        canvas.drawText("›", r.right - Ui.px(22), top + r.height() / 2f + c.getTextSize() * 0.3f, c);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (row > 0) { row--; syncValueFocus(); invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (row < ROWS - 1) { row++; syncValueFocus(); invalidate(); }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (row == ROW_ACCENT) {
                    valueFocus = (valueFocus + Prefs.ACCENTS.length - 1) % Prefs.ACCENTS.length;
                    invalidate();
                } else if (row == ROW_BG) {
                    valueFocus = (valueFocus + 2) % 3;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (row == ROW_ACCENT) {
                    valueFocus = (valueFocus + 1) % Prefs.ACCENTS.length;
                    invalidate();
                } else if (row == ROW_BG) {
                    valueFocus = (valueFocus + 1) % 3;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                apply();
                return true;
            case KeyEvent.KEYCODE_BACK:
                cb.onSettingsClose();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private void apply() {
        switch (row) {
            case ROW_ACCENT:
                prefs.setAccent(Prefs.ACCENTS[valueFocus]);
                invalidate();
                break;
            case ROW_BG:
                if (valueFocus == 0) {
                    cb.onOpenPhotoPicker();
                } else {
                    prefs.setBackground(valueFocus);
                    panelKey = -1;
                    invalidate();
                }
                break;
            case ROW_FAV:
                cb.onOpenFavorites();
                break;
            case ROW_MI:
                cb.onOpenMiPicker();
                break;
            case ROW_TV:
                cb.onOpenTvSettings();
                break;
        }
    }
}
