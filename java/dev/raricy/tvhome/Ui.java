package dev.raricy.tvhome;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.LruCache;

public final class Ui {

    public static int W = 1920, H = 1080;
    public static float s = 1f;

    public static Bitmap wallpaper;
    public static Bitmap wallpaperBlur;
    public static Bitmap gradientBg;
    private static int currentWallId = -1;
    private static final LruCache<String, Bitmap> PHOTOS = new LruCache<>(16);

    public static final Typeface TF = Typeface.create("sans-serif", Typeface.NORMAL);
    public static final Typeface TF_LIGHT = Typeface.create("sans-serif-light", Typeface.NORMAL);
    public static final Typeface TF_MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private static final LruCache<String, Bitmap> ICONS = new LruCache<>(96);

    private Ui() {}

    public static void init(Context c) {
        DisplayMetrics dm = c.getResources().getDisplayMetrics();
        W = dm.widthPixels;
        H = dm.heightPixels;
        s = H / 1080f;
        gradientBg = gradient();
        currentWallId = Prefs.get(c).wallId();
        wallpaper = loadWallpaper(c, currentWallId);
        wallpaperBlur = blur(wallpaper);
    }

    public static float px(float design) {
        return design * s;
    }

    // ---------- paints ----------
    public static Paint fill(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.FILL);
        return p;
    }

    public static Paint stroke(int color, float width) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(width);
        return p;
    }

    public static Paint text(float size, int color, Typeface tf, Paint.Align align) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size * s);
        p.setColor(color);
        p.setTextAlign(align);
        p.setShadowLayer(px(5), 0, px(1.4f), 0xA6000000);
        return p;
    }

    // ---------- wallpaper ----------
    public static void reloadWallpaper(Context c) {
        int id = Prefs.get(c).wallId();
        if (id == currentWallId && wallpaper != null) return;
        currentWallId = id;
        wallpaper = loadWallpaper(c, id);
        wallpaperBlur = blur(wallpaper);
    }

    public static int photoRes(int id) {
        switch (id) {
            case 1: return R.drawable.photo1;
            case 2: return R.drawable.photo2;
            case 3: return R.drawable.photo3;
            case 4: return R.drawable.photo4;
            case 5: return R.drawable.photo5;
            case 6: return R.drawable.photo6;
            case 7: return R.drawable.photo7;
            default: return R.drawable.wall;
        }
    }

    public static Bitmap photoThumb(Context c, int resId, int w, int h) {
        String key = resId + "@" + w + "x" + h;
        Bitmap cached = PHOTOS.get(key);
        if (cached != null) return cached;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(c.getResources(), resId, o);
            int sample = 1;
            while (o.outWidth / (sample * 2) >= w) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            Bitmap src = BitmapFactory.decodeResource(c.getResources(), resId, o2);
            Bitmap out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            cv.drawBitmap(src, null, new Rect(0, 0, w, h), filterPaint());
            PHOTOS.put(key, out);
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap loadWallpaper(Context c, int id) {
        if (id > 0) {
            Bitmap photo = bundledPhoto(c, photoRes(id));
            if (photo != null) return photo;
        }
        Bitmap system = systemWallpaper(c);
        if (system != null && !isNearBlack(system)) return system;
        Bitmap bundled = bundledWallpaper(c);
        if (bundled != null) return bundled;
        return gradient();
    }

    private static Bitmap bundledWallpaper(Context c) {
        return bundledPhoto(c, R.drawable.wall);
    }

    private static Bitmap bundledPhoto(Context c, int resId) {
        try {
            Bitmap src = BitmapFactory.decodeResource(c.getResources(), resId);
            if (src == null) return null;
            Bitmap out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            float sc = Math.max(W / (float) src.getWidth(), H / (float) src.getHeight());
            int dw = Math.round(src.getWidth() * sc), dh = Math.round(src.getHeight() * sc);
            cv.drawBitmap(src, null, new Rect((W - dw) / 2, (H - dh) / 2, (W - dw) / 2 + dw, (H - dh) / 2 + dh), filterPaint());
            return out;
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean isNearBlack(Bitmap b) {
        try {
            long sum = 0; int n = 0;
            for (int i = 1; i <= 4; i++) {
                for (int j = 1; j <= 4; j++) {
                    int p = b.getPixel(b.getWidth() * i / 5, b.getHeight() * j / 5);
                    sum += ((p >> 16) & 0xFF) + ((p >> 8) & 0xFF) + (p & 0xFF); n += 3;
                }
            }
            return sum / Math.max(1, n) < 10;
        } catch (Throwable t) {
            return false;
        }
    }

    private static Bitmap systemWallpaper(Context c) {
        try {
            WallpaperManager wm = WallpaperManager.getInstance(c);
            Drawable d = wm.getDrawable();
            if (d != null) {
                Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
                Canvas cv = new Canvas(b);
                int iw = d.getIntrinsicWidth();
                int ih = d.getIntrinsicHeight();
                if (iw <= 0 || ih <= 0) { iw = W; ih = H; }
                float sc = Math.max(W / (float) iw, H / (float) ih);
                int dw = Math.round(iw * sc), dh = Math.round(ih * sc);
                d.setBounds((W - dw) / 2, (H - dh) / 2, (W - dw) / 2 + dw, (H - dh) / 2 + dh);
                d.draw(cv);
                return b;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Bitmap gradient() {
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(W * 0.1f, 0, W * 0.4f, H,
                new int[]{0xFF0B0D20, 0xFF151033, 0xFF07070F}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, p);
        Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
        g.setShader(new RadialGradient(W * 0.79f, H * 0.10f, W * 0.62f,
                new int[]{0x77280C58, 0x221A0A38, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, g);
        g.setShader(new RadialGradient(W * 0.10f, H * 0.86f, W * 0.50f,
                new int[]{0x331A0A0A, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, g);
        g.setShader(new RadialGradient(W * 0.52f, H * 0.38f, W * 0.75f,
                new int[]{0x33101A45, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, W, H, g);
        return b;
    }

    public static void drawBackground(Canvas c, int mode) {
        if (mode == Prefs.BG_WALLPAPER && wallpaper != null) {
            c.drawBitmap(wallpaper, 0, 0, null);
            // без тонировки: TV Wallpaper должен отличаться от Gradient
        } else if (mode == Prefs.BG_DARK) {
            c.drawColor(0xFF07070A);
        } else if (gradientBg != null) {
            c.drawBitmap(gradientBg, 0, 0, null);
        } else {
            c.drawColor(0xFF0A0C1A);
        }
        drawScrim(c);
    }

    public static void drawScrim(Canvas c) {
        Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
        scrim.setShader(new LinearGradient(0, H * 0.55f, 0, H,
                new int[]{0x00000000, 0x55000000, 0xB4000000}, new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, H * 0.55f, W, H, scrim);
    }


    public static Paint filterPaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setFilterBitmap(true);
        p.setDither(true);
        return p;
    }

    // ---------- blur ----------
    public static Bitmap blur(Bitmap src) {
        if (src == null) return null;
        int w = Math.max(2, src.getWidth() / 8);
        int h = Math.max(2, src.getHeight() / 8);
        Bitmap small = Bitmap.createScaledBitmap(src, w, h, true);
        int[] pix = new int[w * h];
        small.getPixels(pix, 0, w, 0, 0, w, h);
        int radius = Math.max(2, w / 26);
        for (int i = 0; i < 3; i++) boxBlur(pix, w, h, radius);
        small.setPixels(pix, 0, w, 0, 0, w, h);
        return small;
    }

    private static void boxBlur(int[] pix, int w, int h, int r) {
        int[] tmp = new int[Math.max(w, h)];
        int div = 2 * r + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                long a = 0, rr = 0, gg = 0, bb = 0;
                for (int k = -r; k <= r; k++) {
                    int xx = x + k;
                    if (xx < 0) xx = 0;
                    if (xx >= w) xx = w - 1;
                    int p = pix[row + xx];
                    a += (p >>> 24) & 0xFF;
                    rr += (p >> 16) & 0xFF;
                    gg += (p >> 8) & 0xFF;
                    bb += p & 0xFF;
                }
                tmp[x] = ((int) (a / div) << 24) | ((int) (rr / div) << 16) | ((int) (gg / div) << 8) | (int) (bb / div);
            }
            System.arraycopy(tmp, 0, pix, row, w);
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                long a = 0, rr = 0, gg = 0, bb = 0;
                for (int k = -r; k <= r; k++) {
                    int yy = y + k;
                    if (yy < 0) yy = 0;
                    if (yy >= h) yy = h - 1;
                    int p = pix[yy * w + x];
                    a += (p >>> 24) & 0xFF;
                    rr += (p >> 16) & 0xFF;
                    gg += (p >> 8) & 0xFF;
                    bb += p & 0xFF;
                }
                tmp[y] = ((int) (a / div) << 24) | ((int) (rr / div) << 16) | ((int) (gg / div) << 8) | (int) (bb / div);
            }
            for (int y = 0; y < h; y++) pix[y * w + x] = tmp[y];
        }
    }

    // ---------- icons ----------
    public static Bitmap icon(Context c, String pkg, int size) {
        String key = pkg + "@" + size;
        Bitmap cached = ICONS.get(key);
        if (cached != null) return cached;
        Bitmap out;
        try {
            Drawable d = c.getPackageManager().getApplicationIcon(pkg);
            Bitmap src = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(src);
            d.setBounds(0, 0, size, size);
            d.draw(cv);
            out = roundBitmap(src, size * 0.27f);
        } catch (Throwable t) {
            out = placeholder(size);
        }
        ICONS.put(key, out);
        return out;
    }

    public static Bitmap roundBitmap(Bitmap src, float radius) {
        int size = src.getWidth();
        Bitmap out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        Path p = new Path();
        p.addRoundRect(new RectF(0, 0, size, size), radius, radius, Path.Direction.CW);
        c.clipPath(p);
        c.drawBitmap(src, 0, 0, filterPaint());
        return out;
    }

    private static Bitmap placeholder(int size) {
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawRoundRect(new RectF(0, 0, size, size), size * 0.27f, size * 0.27f, fill(0xFF23232B));
        return b;
    }

    // ---------- glass ----------
    public static Bitmap glassPanel(int w, int h, float radius, Rect src, int darkAlpha, int tintAlpha) {
        Bitmap b = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        Path p = new Path();
        p.addRoundRect(new RectF(0, 0, w, h), radius, radius, Path.Direction.CW);
        c.save();
        c.clipPath(p);
        if (wallpaperBlur != null) {
            c.drawBitmap(wallpaperBlur, src, new Rect(0, 0, w, h), filterPaint());
        } else {
            c.drawRect(0, 0, w, h, fill(0xFF15131F));
        }
        c.drawRect(0, 0, w, h, fill((darkAlpha << 24) | 0x0C0A1A));
        Paint sheen = new Paint(Paint.ANTI_ALIAS_FLAG);
        sheen.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{(tintAlpha << 24) | 0xFFFFFF, (Math.max(2, tintAlpha / 3) << 24) | 0xFFFFFF},
                null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, sheen);
        c.restore();
        c.drawRoundRect(new RectF(1, 1, w - 1, h - 1), radius, radius, stroke(0x2EFFFFFF, 2f));
        c.drawLine(radius * 0.7f, 1.6f, w - radius * 0.7f, 1.6f, stroke(0x26FFFFFF, 1.2f));
        return b;
    }

    public static void glyphGrid(Canvas c, float cx, float cy, int color) {
        Paint p = fill(color);
        for (int r = -1; r <= 1; r++) {
            for (int col = -1; col <= 1; col++) {
                c.drawCircle(cx + col * px(10), cy + r * px(10), px(2.7f), p);
            }
        }
    }

    public static void glyphGear(Canvas c, float cx, float cy, int color) {
        Paint line = stroke(color, px(3.4f));
        line.setStrokeCap(Paint.Cap.ROUND);
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4;
            c.drawLine(cx + (float) Math.cos(a) * px(13), cy + (float) Math.sin(a) * px(13),
                    cx + (float) Math.cos(a) * px(18), cy + (float) Math.sin(a) * px(18), line);
        }
        Paint circle = stroke(color, px(2.6f));
        c.drawCircle(cx, cy, px(12), circle);
        c.drawCircle(cx, cy, px(3.8f), circle);
    }
}
