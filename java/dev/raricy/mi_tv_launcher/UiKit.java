package dev.raricy.mi_tv_launcher;

import android.app.WallpaperManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.LruCache;

/**
 * Shared drawing helpers: dimensions, typefaces, wallpapers, icons and glass panels.
 *
 * <p>All sizes in this class and in the launcher views are expressed in design pixels of a
 * 1920×1080 canvas. {@link #px(float)} converts them to real screen pixels so the layout
 * scales on every TV resolution.</p>
 */
public final class UiKit {

    /** Width of the current display in pixels. */
    public static int screenWidth = 1920;

    /** Height of the current display in pixels. */
    public static int screenHeight = 1080;

    /** Multiplier that converts design pixels to screen pixels. */
    public static float designScale = 1f;

    /** Wallpaper currently drawn behind the launcher. */
    public static Bitmap wallpaperBitmap;

    /** Downscaled and blurred copy of the wallpaper used by glass panels. */
    public static Bitmap blurredWallpaperBitmap;

    /** Cached purple gradient used when the wallpaper is unavailable. */
    public static Bitmap gradientBitmap;

    public static final Typeface TYPEFACE_REGULAR =
            Typeface.create("sans-serif", Typeface.NORMAL);
    public static final Typeface TYPEFACE_LIGHT =
            Typeface.create("sans-serif-light", Typeface.NORMAL);
    public static final Typeface TYPEFACE_MEDIUM =
            Typeface.create("sans-serif-medium", Typeface.NORMAL);

    private static final int DESIGN_HEIGHT = 1080;
    private static final int ICON_CACHE_SIZE = 96;
    private static final int PHOTO_CACHE_SIZE = 16;
    private static final int BLUR_DOWNSCALE_FACTOR = 8;
    private static final int BLUR_PASS_COUNT = 3;
    private static final float MAX_BLACK_LEVEL = 10f;
    private static final float TEXT_SHADOW_RADIUS = 5f;
    private static final float TEXT_SHADOW_OFFSET_Y = 1.4f;
    private static final int TEXT_SHADOW_COLOR = 0xA6000000;

    private static final LruCache<String, Bitmap> ICON_CACHE =
            new LruCache<>(ICON_CACHE_SIZE);
    private static final LruCache<String, Bitmap> PHOTO_CACHE =
            new LruCache<>(PHOTO_CACHE_SIZE);

    private static int currentWallpaperId = -1;

    private UiKit() {
    }

    /**
     * Initializes screen metrics, the gradient and the wallpaper for the given context.
     *
     * @param context activity context used to read the wallpaper
     */
    public static void initialize(Context context) {
        DisplayMetrics displayMetrics = context.getResources().getDisplayMetrics();
        screenWidth = displayMetrics.widthPixels;
        screenHeight = displayMetrics.heightPixels;
        designScale = screenHeight / (float) DESIGN_HEIGHT;
        gradientBitmap = createGradientBitmap();
        currentWallpaperId = LauncherPreferences.getInstance(context).wallpaperId();
        wallpaperBitmap = loadWallpaperBitmap(context, currentWallpaperId);
        blurredWallpaperBitmap = blurBitmap(wallpaperBitmap);
    }

    /**
     * Converts design pixels into screen pixels.
     *
     * @param designPixels size expressed in the 1920×1080 design grid
     * @return size in real screen pixels
     */
    public static float px(float designPixels) {
        return designPixels * designScale;
    }

    // ---------- paints ----------

    /** Creates a fill paint with anti-aliasing enabled. */
    public static Paint fillPaint(int color) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.FILL);
        return paint;
    }

    /** Creates a stroke paint with anti-aliasing enabled. */
    public static Paint strokePaint(int color, float width) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        return paint;
    }

    /**
     * Creates a text paint with the launcher's soft shadow.
     *
     * @param size text size in design pixels
     * @param color text color
     * @param typeface typeface to use
     * @param align horizontal alignment
     * @return configured paint
     */
    public static Paint textPaint(float size, int color, Typeface typeface,
            Paint.Align align) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTypeface(typeface);
        paint.setTextSize(size * designScale);
        paint.setColor(color);
        paint.setTextAlign(align);
        paint.setShadowLayer(px(TEXT_SHADOW_RADIUS), 0, px(TEXT_SHADOW_OFFSET_Y),
                TEXT_SHADOW_COLOR);
        return paint;
    }

    /** Creates a bitmap paint with bilinear filtering and dithering. */
    public static Paint bitmapPaint() {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setFilterBitmap(true);
        paint.setDither(true);
        return paint;
    }

    // ---------- wallpaper ----------

    /**
     * Reloads the wallpaper when the stored wallpaper identifier has changed.
     *
     * @param context context used to read preferences and resources
     */
    public static void reloadWallpaper(Context context) {
        int wallpaperId = LauncherPreferences.getInstance(context).wallpaperId();
        if (wallpaperId == currentWallpaperId && wallpaperBitmap != null) {
            return;
        }
        currentWallpaperId = wallpaperId;
        wallpaperBitmap = loadWallpaperBitmap(context, wallpaperId);
        blurredWallpaperBitmap = blurBitmap(wallpaperBitmap);
    }

    /**
     * Resolves the drawable resource of a wallpaper by its identifier.
     *
     * @param wallpaperId identifier stored in preferences
     * @return drawable resource id
     */
    public static int photoResource(int wallpaperId) {
        switch (wallpaperId) {
            case 1:
                return R.drawable.photo1;
            case 2:
                return R.drawable.photo2;
            case 3:
                return R.drawable.photo3;
            case 4:
                return R.drawable.photo4;
            case 5:
                return R.drawable.photo5;
            case 6:
                return R.drawable.photo6;
            case 7:
                return R.drawable.photo7;
            default:
                return R.drawable.wall;
        }
    }

    /**
     * Loads a downscaled wallpaper thumbnail for the picker grid.
     *
     * @param context context used to decode the resource
     * @param resourceId drawable resource of the wallpaper
     * @param width target width in pixels
     * @param height target height in pixels
     * @return thumbnail bitmap or {@code null} when decoding failed
     */
    public static Bitmap loadPhotoThumbnail(Context context, int resourceId,
            int width, int height) {
        String cacheKey = resourceId + "@" + width + "x" + height;
        Bitmap cachedThumbnail = PHOTO_CACHE.get(cacheKey);
        if (cachedThumbnail != null) {
            return cachedThumbnail;
        }
        try {
            BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
            boundsOptions.inJustDecodeBounds = true;
            BitmapFactory.decodeResource(context.getResources(), resourceId, boundsOptions);

            int sampleSize = 1;
            while (boundsOptions.outWidth / (sampleSize * 2) >= width) {
                sampleSize *= 2;
            }

            BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
            decodeOptions.inSampleSize = sampleSize;
            Bitmap sourceBitmap = BitmapFactory.decodeResource(
                    context.getResources(), resourceId, decodeOptions);

            Bitmap thumbnail = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas thumbnailCanvas = new Canvas(thumbnail);
            thumbnailCanvas.drawBitmap(sourceBitmap, null,
                    new Rect(0, 0, width, height), bitmapPaint());
            PHOTO_CACHE.put(cacheKey, thumbnail);
            return thumbnail;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static Bitmap loadWallpaperBitmap(Context context, int wallpaperId) {
        if (wallpaperId > 0) {
            Bitmap selectedPhoto = loadBundledBitmap(context, photoResource(wallpaperId));
            if (selectedPhoto != null) {
                return selectedPhoto;
            }
        }
        Bitmap systemWallpaper = loadSystemWallpaper(context);
        if (systemWallpaper != null && !isNearBlack(systemWallpaper)) {
            return systemWallpaper;
        }
        Bitmap bundledWallpaper = loadBundledBitmap(context, R.drawable.wall);
        if (bundledWallpaper != null) {
            return bundledWallpaper;
        }
        return createGradientBitmap();
    }

    private static Bitmap loadBundledBitmap(Context context, int resourceId) {
        try {
            Bitmap sourceBitmap = BitmapFactory.decodeResource(
                    context.getResources(), resourceId);
            if (sourceBitmap == null) {
                return null;
            }
            Bitmap scaledBitmap = Bitmap.createBitmap(
                    screenWidth, screenHeight, Bitmap.Config.ARGB_8888);
            Canvas scaledCanvas = new Canvas(scaledBitmap);
            float scale = Math.max(screenWidth / (float) sourceBitmap.getWidth(),
                    screenHeight / (float) sourceBitmap.getHeight());
            int scaledWidth = Math.round(sourceBitmap.getWidth() * scale);
            int scaledHeight = Math.round(sourceBitmap.getHeight() * scale);
            int left = (screenWidth - scaledWidth) / 2;
            int top = (screenHeight - scaledHeight) / 2;
            scaledCanvas.drawBitmap(sourceBitmap, null,
                    new Rect(left, top, left + scaledWidth, top + scaledHeight),
                    bitmapPaint());
            return scaledBitmap;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static boolean isNearBlack(Bitmap bitmap) {
        try {
            long colorSum = 0;
            int sampleCount = 0;
            for (int row = 1; row <= 4; row++) {
                for (int column = 1; column <= 4; column++) {
                    int pixel = bitmap.getPixel(
                            bitmap.getWidth() * column / 5,
                            bitmap.getHeight() * row / 5);
                    colorSum += ((pixel >> 16) & 0xFF)
                            + ((pixel >> 8) & 0xFF)
                            + (pixel & 0xFF);
                    sampleCount += 3;
                }
            }
            return colorSum / Math.max(1, sampleCount) < (int) MAX_BLACK_LEVEL;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    private static Bitmap loadSystemWallpaper(Context context) {
        try {
            WallpaperManager wallpaperManager = WallpaperManager.getInstance(context);
            Drawable wallpaperDrawable = wallpaperManager.getDrawable();
            if (wallpaperDrawable == null) {
                return null;
            }
            Bitmap wallpaper = Bitmap.createBitmap(
                    screenWidth, screenHeight, Bitmap.Config.ARGB_8888);
            Canvas wallpaperCanvas = new Canvas(wallpaper);

            int intrinsicWidth = wallpaperDrawable.getIntrinsicWidth();
            int intrinsicHeight = wallpaperDrawable.getIntrinsicHeight();
            if (intrinsicWidth <= 0 || intrinsicHeight <= 0) {
                intrinsicWidth = screenWidth;
                intrinsicHeight = screenHeight;
            }
            float scale = Math.max(screenWidth / (float) intrinsicWidth,
                    screenHeight / (float) intrinsicHeight);
            int scaledWidth = Math.round(intrinsicWidth * scale);
            int scaledHeight = Math.round(intrinsicHeight * scale);
            int left = (screenWidth - scaledWidth) / 2;
            int top = (screenHeight - scaledHeight) / 2;
            wallpaperDrawable.setBounds(left, top, left + scaledWidth, top + scaledHeight);
            wallpaperDrawable.draw(wallpaperCanvas);
            return wallpaper;
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private static Bitmap createGradientBitmap() {
        Bitmap gradient = Bitmap.createBitmap(
                screenWidth, screenHeight, Bitmap.Config.ARGB_8888);
        Canvas gradientCanvas = new Canvas(gradient);

        Paint basePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        basePaint.setShader(new LinearGradient(
                screenWidth * 0.1f, 0,
                screenWidth * 0.4f, screenHeight,
                new int[]{0xFF0B0D20, 0xFF151033, 0xFF07070F},
                null, Shader.TileMode.CLAMP));
        gradientCanvas.drawRect(0, 0, screenWidth, screenHeight, basePaint);

        Paint glowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        glowPaint.setShader(new RadialGradient(
                screenWidth * 0.79f, screenHeight * 0.10f, screenWidth * 0.62f,
                new int[]{0x77280C58, 0x221A0A38, 0x00000000},
                null, Shader.TileMode.CLAMP));
        gradientCanvas.drawRect(0, 0, screenWidth, screenHeight, glowPaint);

        glowPaint.setShader(new RadialGradient(
                screenWidth * 0.10f, screenHeight * 0.86f, screenWidth * 0.50f,
                new int[]{0x331A0A0A, 0x00000000},
                null, Shader.TileMode.CLAMP));
        gradientCanvas.drawRect(0, 0, screenWidth, screenHeight, glowPaint);

        glowPaint.setShader(new RadialGradient(
                screenWidth * 0.52f, screenHeight * 0.38f, screenWidth * 0.75f,
                new int[]{0x33101A45, 0x00000000},
                null, Shader.TileMode.CLAMP));
        gradientCanvas.drawRect(0, 0, screenWidth, screenHeight, glowPaint);
        return gradient;
    }

    /**
     * Draws the background for the given mode and the bottom readability scrim.
     *
     * @param canvas canvas to draw on
     * @param backgroundMode one of the {@code BACKGROUND_*} constants
     */
    public static void drawBackground(Canvas canvas, int backgroundMode) {
        if (backgroundMode == LauncherPreferences.BACKGROUND_WALLPAPER
                && wallpaperBitmap != null) {
            canvas.drawBitmap(wallpaperBitmap, 0, 0, null);
        } else if (backgroundMode == LauncherPreferences.BACKGROUND_DARK) {
            canvas.drawColor(0xFF07070A);
        } else if (gradientBitmap != null) {
            canvas.drawBitmap(gradientBitmap, 0, 0, null);
        } else {
            canvas.drawColor(0xFF0A0C1A);
        }
        drawBottomScrim(canvas);
    }

    /** Draws the dark gradient that keeps the dock readable on bright wallpapers. */
    public static void drawBottomScrim(Canvas canvas) {
        Paint scrimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        scrimPaint.setShader(new LinearGradient(
                0, screenHeight * 0.55f, 0, screenHeight,
                new int[]{0x00000000, 0x55000000, 0xB4000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, screenHeight * 0.55f, screenWidth, screenHeight, scrimPaint);
    }

    // ---------- blur ----------

    /**
     * Creates a small blurred copy of the given bitmap.
     *
     * @param source bitmap to blur
     * @return blurred bitmap or {@code null} when the source is {@code null}
     */
    public static Bitmap blurBitmap(Bitmap source) {
        if (source == null) {
            return null;
        }
        int blurredWidth = Math.max(2, source.getWidth() / BLUR_DOWNSCALE_FACTOR);
        int blurredHeight = Math.max(2, source.getHeight() / BLUR_DOWNSCALE_FACTOR);
        Bitmap downscaledBitmap = Bitmap.createScaledBitmap(
                source, blurredWidth, blurredHeight, true);

        int[] pixels = new int[blurredWidth * blurredHeight];
        downscaledBitmap.getPixels(pixels, 0, blurredWidth, 0, 0,
                blurredWidth, blurredHeight);
        int blurRadius = Math.max(2, blurredWidth / 26);
        for (int pass = 0; pass < BLUR_PASS_COUNT; pass++) {
            boxBlur(pixels, blurredWidth, blurredHeight, blurRadius);
        }
        downscaledBitmap.setPixels(pixels, 0, blurredWidth, 0, 0,
                blurredWidth, blurredHeight);
        return downscaledBitmap;
    }

    private static void boxBlur(int[] pixels, int width, int height, int radius) {
        int[] temporaryRow = new int[Math.max(width, height)];
        int windowSize = 2 * radius + 1;

        for (int row = 0; row < height; row++) {
            int rowOffset = row * width;
            for (int column = 0; column < width; column++) {
                long alphaSum = 0;
                long redSum = 0;
                long greenSum = 0;
                long blueSum = 0;
                for (int offset = -radius; offset <= radius; offset++) {
                    int sampledColumn = Math.max(0, Math.min(width - 1,
                            column + offset));
                    int pixel = pixels[rowOffset + sampledColumn];
                    alphaSum += (pixel >>> 24) & 0xFF;
                    redSum += (pixel >> 16) & 0xFF;
                    greenSum += (pixel >> 8) & 0xFF;
                    blueSum += pixel & 0xFF;
                }
                temporaryRow[column] = (int) (alphaSum / windowSize) << 24
                        | (int) (redSum / windowSize) << 16
                        | (int) (greenSum / windowSize) << 8
                        | (int) (blueSum / windowSize);
            }
            System.arraycopy(temporaryRow, 0, pixels, rowOffset, width);
        }

        for (int column = 0; column < width; column++) {
            for (int row = 0; row < height; row++) {
                long alphaSum = 0;
                long redSum = 0;
                long greenSum = 0;
                long blueSum = 0;
                for (int offset = -radius; offset <= radius; offset++) {
                    int sampledRow = Math.max(0, Math.min(height - 1, row + offset));
                    int pixel = pixels[sampledRow * width + column];
                    alphaSum += (pixel >>> 24) & 0xFF;
                    redSum += (pixel >> 16) & 0xFF;
                    greenSum += (pixel >> 8) & 0xFF;
                    blueSum += pixel & 0xFF;
                }
                temporaryRow[row] = (int) (alphaSum / windowSize) << 24
                        | (int) (redSum / windowSize) << 16
                        | (int) (greenSum / windowSize) << 8
                        | (int) (blueSum / windowSize);
            }
            for (int row = 0; row < height; row++) {
                pixels[row * width + column] = temporaryRow[row];
            }
        }
    }

    // ---------- icons ----------

    /**
     * Loads and caches an application icon with rounded corners.
     *
     * @param context context used to load the icon
     * @param packageName application package name
     * @param size target icon size in pixels
     * @return rounded icon bitmap, or a placeholder when the icon is unavailable
     */
    public static Bitmap loadIcon(Context context, String packageName, int size) {
        String cacheKey = packageName + "@" + size;
        Bitmap cachedIcon = ICON_CACHE.get(cacheKey);
        if (cachedIcon != null) {
            return cachedIcon;
        }

        Bitmap iconBitmap;
        try {
            Drawable applicationIcon =
                    context.getPackageManager().getApplicationIcon(packageName);
            Bitmap sourceBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas iconCanvas = new Canvas(sourceBitmap);
            applicationIcon.setBounds(0, 0, size, size);
            applicationIcon.draw(iconCanvas);
            iconBitmap = roundBitmapCorners(sourceBitmap, size * 0.27f);
        } catch (Exception exception) {
            iconBitmap = createPlaceholderIcon(size);
        }
        ICON_CACHE.put(cacheKey, iconBitmap);
        return iconBitmap;
    }

    /**
     * Rounds the corners of a square bitmap.
     *
     * @param sourceBitmap bitmap to round
     * @param cornerRadius corner radius in pixels
     * @return new bitmap with transparent rounded corners
     */
    public static Bitmap roundBitmapCorners(Bitmap sourceBitmap, float cornerRadius) {
        int size = sourceBitmap.getWidth();
        Bitmap roundedBitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas roundedCanvas = new Canvas(roundedBitmap);
        Path roundedPath = new Path();
        roundedPath.addRoundRect(new RectF(0, 0, size, size),
                cornerRadius, cornerRadius, Path.Direction.CW);
        roundedCanvas.clipPath(roundedPath);
        roundedCanvas.drawBitmap(sourceBitmap, 0, 0, bitmapPaint());
        return roundedBitmap;
    }

    private static Bitmap createPlaceholderIcon(int size) {
        Bitmap placeholderBitmap = Bitmap.createBitmap(
                size, size, Bitmap.Config.ARGB_8888);
        Canvas placeholderCanvas = new Canvas(placeholderBitmap);
        placeholderCanvas.drawRoundRect(new RectF(0, 0, size, size),
                size * 0.27f, size * 0.27f, fillPaint(0xFF23232B));
        return placeholderBitmap;
    }

    // ---------- glass ----------

    /**
     * Renders a “liquid glass” panel: a blurred wallpaper crop with a dark tint, a sheen
     * and a light border.
     *
     * @param width panel width in pixels
     * @param height panel height in pixels
     * @param cornerRadius corner radius in pixels
     * @param sourceRect area of the wallpaper to blur inside the panel
     * @param darkAlpha alpha of the dark tint (0–255)
     * @param tintAlpha alpha of the white sheen (0–255)
     * @return rendered panel bitmap
     */
    public static Bitmap createGlassPanel(int width, int height, float cornerRadius,
            Rect sourceRect, int darkAlpha, int tintAlpha) {
        Bitmap panelBitmap = Bitmap.createBitmap(
                Math.max(1, width), Math.max(1, height), Bitmap.Config.ARGB_8888);
        Canvas panelCanvas = new Canvas(panelBitmap);

        Path panelPath = new Path();
        panelPath.addRoundRect(new RectF(0, 0, width, height),
                cornerRadius, cornerRadius, Path.Direction.CW);

        panelCanvas.save();
        panelCanvas.clipPath(panelPath);
        if (blurredWallpaperBitmap != null) {
            int blurWidth = blurredWallpaperBitmap.getWidth();
            int blurHeight = blurredWallpaperBitmap.getHeight();
            float scaleX = blurWidth / (float) screenWidth;
            float scaleY = blurHeight / (float) screenHeight;
            int left = Math.max(0, Math.min(blurWidth - 1, (int) (sourceRect.left * scaleX)));
            int top = Math.max(0, Math.min(blurHeight - 1, (int) (sourceRect.top * scaleY)));
            int right = Math.max(left + 1,
                    Math.min(blurWidth, (int) Math.ceil(sourceRect.right * scaleX)));
            int bottom = Math.max(top + 1,
                    Math.min(blurHeight, (int) Math.ceil(sourceRect.bottom * scaleY)));
            Rect blurSourceRect = new Rect(left, top, right, bottom);
            panelCanvas.drawBitmap(blurredWallpaperBitmap, blurSourceRect,
                    new Rect(0, 0, width, height), bitmapPaint());
        } else {
            panelCanvas.drawRect(0, 0, width, height, fillPaint(0xFF15131F));
        }
        panelCanvas.drawRect(0, 0, width, height,
                fillPaint((darkAlpha << 24) | 0x0C0A1A));

        Paint sheenPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sheenPaint.setShader(new LinearGradient(
                0, 0, 0, height,
                new int[]{
                        (tintAlpha << 24) | 0xFFFFFF,
                        (Math.max(2, tintAlpha / 3) << 24) | 0xFFFFFF
                },
                null, Shader.TileMode.CLAMP));
        panelCanvas.drawRect(0, 0, width, height, sheenPaint);
        panelCanvas.restore();

        panelCanvas.drawRoundRect(new RectF(1, 1, width - 1, height - 1),
                cornerRadius, cornerRadius, strokePaint(0x2EFFFFFF, 2f));
        panelCanvas.drawLine(cornerRadius * 0.7f, 1.6f,
                width - cornerRadius * 0.7f, 1.6f, strokePaint(0x26FFFFFF, 1.2f));
        return panelBitmap;
    }

    /**
     * Draws the All Apps glyph (a 3×3 grid of dots).
     *
     * @param canvas canvas to draw on
     * @param centerX glyph center X
     * @param centerY glyph center Y
     * @param color glyph color
     */
    public static void drawGridGlyph(Canvas canvas, float centerX, float centerY, int color) {
        Paint dotPaint = fillPaint(color);
        for (int row = -1; row <= 1; row++) {
            for (int column = -1; column <= 1; column++) {
                canvas.drawCircle(centerX + column * px(10), centerY + row * px(10),
                        px(2.7f), dotPaint);
            }
        }
    }

    /**
     * Draws the Settings glyph (a gear with eight teeth).
     *
     * @param canvas canvas to draw on
     * @param centerX glyph center X
     * @param centerY glyph center Y
     * @param color glyph color
     */
    public static void drawGearGlyph(Canvas canvas, float centerX, float centerY, int color) {
        Paint toothPaint = strokePaint(color, px(3.4f));
        toothPaint.setStrokeCap(Paint.Cap.ROUND);
        for (int toothIndex = 0; toothIndex < 8; toothIndex++) {
            double angle = toothIndex * Math.PI / 4;
            canvas.drawLine(
                    centerX + (float) Math.cos(angle) * px(13),
                    centerY + (float) Math.sin(angle) * px(13),
                    centerX + (float) Math.cos(angle) * px(18),
                    centerY + (float) Math.sin(angle) * px(18),
                    toothPaint);
        }
        Paint ringPaint = strokePaint(color, px(2.6f));
        canvas.drawCircle(centerX, centerY, px(12), ringPaint);
        canvas.drawCircle(centerX, centerY, px(3.8f), ringPaint);
    }
}
