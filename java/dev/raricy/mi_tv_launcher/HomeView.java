package dev.raricy.mi_tv_launcher;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Home screen: wallpaper, clock and the glass dock with favorite applications.
 *
 * <p>The view draws everything on a single canvas and caches the dock bitmap using the favorite count
 * and the current wallpaper.</p>
 */
public class HomeView extends View {

    /** Receives navigation events from the home screen. */
    public interface Callback {

        /** Opens the All Apps grid. */
        void onAllAppsRequested();

        /** Opens launcher settings. */
        void onSettingsRequested();

        /** Starts the selected application. */
        void onAppSelected(AppRepository.AppEntry appEntry);
    }

    private static final int DOCK_HEIGHT_DP = 176;
    private static final int FAVORITE_ICON_SIZE_DP = 112;
    private static final int FAVORITE_ICON_GAP_DP = 22;
    private static final int DOCK_HORIZONTAL_PADDING_DP = 26;
    private static final int DOCK_BUTTON_SIZE_DP = 64;
    private static final int DOCK_BUTTON_GAP_DP = 18;
    private static final int DOCK_DIVIDER_PADDING_DP = 26;
    private static final int DOCK_DIVIDER_INSET_DP = 34;
    private static final int FOCUS_RING_PADDING_DP = 12;
    private static final int FOCUS_RING_WIDTH_DP = 5;
    private static final int FOCUS_GLOW_WIDTH_DP = 14;
    private static final int ICON_CORNER_RADIUS_DP = 38;
    private static final float DOCK_BOTTOM_MARGIN_RATIO = 0.95f;
    private static final int DOCK_GLASS_MARGIN_DP = 18;
    private static final int DOCK_GLASS_DARK_ALPHA = 140;
    private static final int DOCK_GLASS_TINT_ALPHA = 14;
    private static final int DOCK_GLASS_CORNER_RADIUS_DP = 44;

    private static final int CLOCK_TEXT_SIZE_DP = 50;
    private static final int CLOCK_RIGHT_MARGIN_DP = 88;
    private static final int CLOCK_TOP_MARGIN_DP = 82;
    private static final long CLOCK_REFRESH_INTERVAL_MS = 15000L;

    private static final long SLIDESHOW_INTERVAL_MS = 60000L;
    private static final long CROSSFADE_DURATION_MS = 900L;
    private static final int WALLPAPER_COUNT = 8;

    private final AppRepository appRepository;
    private final LauncherPreferences preferences;
    private final Callback callback;
    private final List<AppRepository.AppEntry> favoriteApps = new ArrayList<>();

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final SimpleDateFormat clockFormat =
            new SimpleDateFormat("EEE d | HH:mm", Locale.ENGLISH);
    private final Paint crossfadePaint =
            new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Runnable clockTicker = new ClockTicker();
    private final Runnable slideshowTicker = new SlideshowTicker();

    private int focusedIndex;
    private Bitmap dockBitmap;
    private Bitmap dockBlurSource;
    private int dockWidth;
    private int dockHeight;
    private int dockLeft;
    private int dockTop;
    private int dockFavoriteCount = -1;

    private Bitmap previousWallpaperBitmap;
    private float crossfadeProgress = 1f;

    public HomeView(Context context, AppRepository appRepository,
            LauncherPreferences preferences, Callback callback) {
        super(context);
        this.appRepository = appRepository;
        this.preferences = preferences;
        this.callback = callback;
        setFocusable(true);
        setFocusableInTouchMode(true);
        refreshFavorites();
    }

    /** Rebuilds the dock from the favorite package names stored in preferences. */
    public void refreshFavorites() {
        favoriteApps.clear();
        for (String packageName : preferences.favoritePackageNames()) {
            AppRepository.AppEntry appEntry = appRepository.findByPackage(packageName);
            if (appEntry != null) {
                favoriteApps.add(appEntry);
            }
        }
        clampFocusedIndex();
        dockFavoriteCount = -1;
        invalidate();
    }

    private void clampFocusedIndex() {
        int favoriteCount = favoriteApps.size();
        if (focusedIndex < 0) {
            focusedIndex = 0;
        }
        if (focusedIndex > favoriteCount + 1) {
            focusedIndex = favoriteCount + 1;
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        handler.postDelayed(clockTicker, 1000L);
        handler.postDelayed(slideshowTicker, SLIDESHOW_INTERVAL_MS);
    }

    @Override
    protected void onDetachedFromWindow() {
        handler.removeCallbacks(clockTicker);
        handler.removeCallbacks(slideshowTicker);
        super.onDetachedFromWindow();
    }

    private float favoriteIconSize() {
        return UiKit.px(FAVORITE_ICON_SIZE_DP);
    }

    private float favoriteIconGap() {
        return UiKit.px(FAVORITE_ICON_GAP_DP);
    }

    private float dockHorizontalPadding() {
        return UiKit.px(DOCK_HORIZONTAL_PADDING_DP);
    }

    private float dockButtonSize() {
        return UiKit.px(DOCK_BUTTON_SIZE_DP);
    }

    private float dockButtonGap() {
        return UiKit.px(DOCK_BUTTON_GAP_DP);
    }

    private float dockDividerPadding() {
        return UiKit.px(DOCK_DIVIDER_PADDING_DP);
    }

    private void buildDockBitmap() {
        int favoriteCount = favoriteApps.size();
        float favoritesWidth = favoriteCount * favoriteIconSize()
                + Math.max(0, favoriteCount - 1) * favoriteIconGap();
        float buttonsWidth = dockDividerPadding() + 1 + dockDividerPadding()
                + dockButtonSize() + dockButtonGap() + dockButtonSize();
        float contentWidth = favoritesWidth + buttonsWidth;

        dockWidth = (int) (dockHorizontalPadding() * 2 + contentWidth);
        dockHeight = (int) UiKit.px(DOCK_HEIGHT_DP);
        dockLeft = (UiKit.screenWidth - dockWidth) / 2;
        dockTop = (int) (UiKit.screenHeight * DOCK_BOTTOM_MARGIN_RATIO) - dockHeight;

        int glassMargin = (int) UiKit.px(DOCK_GLASS_MARGIN_DP);
        Rect glassSourceRect = new Rect(
                dockLeft - glassMargin,
                dockTop - glassMargin,
                dockLeft + dockWidth + glassMargin,
                dockTop + dockHeight + glassMargin);
        dockBitmap = UiKit.createGlassPanel(dockWidth, dockHeight,
                UiKit.px(DOCK_GLASS_CORNER_RADIUS_DP), glassSourceRect,
                DOCK_GLASS_DARK_ALPHA, DOCK_GLASS_TINT_ALPHA);
        dockFavoriteCount = favoriteCount;
        dockBlurSource = UiKit.blurredWallpaperBitmap;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        drawBackground(canvas);
        drawClock(canvas);

        if (dockBitmap == null || dockFavoriteCount != favoriteApps.size()
                || dockBlurSource != UiKit.blurredWallpaperBitmap) {
            buildDockBitmap();
        }
        if (dockBitmap != null) {
            canvas.drawBitmap(dockBitmap, dockLeft, dockTop, null);
        }

        drawFavoriteApps(canvas);
        drawDockButtons(canvas);
        super.onDraw(canvas);
    }

    private void drawBackground(Canvas canvas) {
        boolean isCrossfading = previousWallpaperBitmap != null
                && crossfadeProgress < 1f
                && preferences.backgroundMode() == LauncherPreferences.BACKGROUND_WALLPAPER;
        if (isCrossfading) {
            canvas.drawBitmap(previousWallpaperBitmap, 0, 0, null);
            crossfadePaint.setAlpha((int) (255 * crossfadeProgress));
            canvas.drawBitmap(UiKit.wallpaperBitmap, 0, 0, crossfadePaint);
            UiKit.drawBottomScrim(canvas);
        } else {
            UiKit.drawBackground(canvas, preferences.backgroundMode());
        }
    }

    private void drawClock(Canvas canvas) {
        Paint clockPaint = UiKit.textPaint(
                CLOCK_TEXT_SIZE_DP, 0xF2FFFFFF, UiKit.TYPEFACE_MEDIUM, Paint.Align.RIGHT);
        float clockX = UiKit.screenWidth - UiKit.px(CLOCK_RIGHT_MARGIN_DP);
        float clockBaseline =
                UiKit.px(CLOCK_TOP_MARGIN_DP) + clockPaint.getTextSize() * 0.8f;
        canvas.drawText(clockFormat.format(new Date()), clockX, clockBaseline, clockPaint);
    }

    private void drawFavoriteApps(Canvas canvas) {
        float iconSize = favoriteIconSize();
        float iconTop = dockTop + (dockHeight - iconSize) / 2f;
        float iconLeft = dockLeft + dockHorizontalPadding();
        int accentColor = preferences.accentColor();

        for (int index = 0; index < favoriteApps.size(); index++) {
            Bitmap iconBitmap = UiKit.loadIcon(
                    getContext(), favoriteApps.get(index).packageName, (int) iconSize);
            if (focusedIndex == index) {
                drawFocusRing(canvas, iconLeft, iconTop, iconSize, accentColor, false);
            }
            canvas.drawBitmap(iconBitmap, iconLeft, iconTop, null);
            iconLeft += iconSize + favoriteIconGap();
        }
    }

    private void drawDockButtons(Canvas canvas) {
        float iconSize = favoriteIconSize();
        int favoriteCount = favoriteApps.size();
        float dividerX = dockLeft + dockHorizontalPadding()
                + favoriteCount * iconSize
                + Math.max(0, favoriteCount - 1) * favoriteIconGap()
                + dockDividerPadding();

        Paint dividerPaint = UiKit.strokePaint(0x26FFFFFF, UiKit.px(1));
        float dividerInset = UiKit.px(DOCK_DIVIDER_INSET_DP);
        canvas.drawLine(dividerX, dockTop + dividerInset,
                dividerX, dockTop + dockHeight - dividerInset, dividerPaint);

        float buttonSize = dockButtonSize();
        float buttonTop = dockTop + (dockHeight - buttonSize) / 2f;
        float buttonLeft = dividerX + dockDividerPadding();
        int accentColor = preferences.accentColor();

        if (focusedIndex == favoriteCount) {
            drawFocusRing(canvas, buttonLeft, buttonTop, buttonSize, accentColor, true);
        }
        drawRoundDockButton(canvas, buttonLeft, buttonTop, buttonSize);
        UiKit.drawGridGlyph(canvas, buttonLeft + buttonSize / 2,
                buttonTop + buttonSize / 2, 0xCCFFFFFF);

        buttonLeft += buttonSize + dockButtonGap();
        if (focusedIndex == favoriteCount + 1) {
            drawFocusRing(canvas, buttonLeft, buttonTop, buttonSize, accentColor, true);
        }
        drawRoundDockButton(canvas, buttonLeft, buttonTop, buttonSize);
        UiKit.drawGearGlyph(canvas, buttonLeft + buttonSize / 2,
                buttonTop + buttonSize / 2, 0xCCFFFFFF);
    }

    private void drawRoundDockButton(Canvas canvas, float left, float top, float size) {
        float centerX = left + size / 2;
        float centerY = top + size / 2;
        canvas.drawCircle(centerX, centerY, size / 2, UiKit.fillPaint(0x14FFFFFF));
        canvas.drawCircle(centerX, centerY, size / 2,
                UiKit.strokePaint(0x22FFFFFF, UiKit.px(1)));
    }

    private void drawFocusRing(Canvas canvas, float left, float top, float size,
            int accentColor, boolean isCircular) {
        float ringPadding = UiKit.px(FOCUS_RING_PADDING_DP);
        int accentRgb = accentColor & 0x00FFFFFF;

        if (isCircular) {
            float centerX = left + size / 2;
            float centerY = top + size / 2;
            float radius = size / 2 + ringPadding;
            canvas.drawCircle(centerX, centerY, radius,
                    UiKit.strokePaint((0x55 << 24) | accentRgb,
                            UiKit.px(FOCUS_GLOW_WIDTH_DP)));
            canvas.drawCircle(centerX, centerY, radius,
                    UiKit.strokePaint(accentColor, UiKit.px(FOCUS_RING_WIDTH_DP)));
        } else {
            RectF ringRect = new RectF(left - ringPadding, top - ringPadding,
                    left + size + ringPadding, top + size + ringPadding);
            float cornerRadius = UiKit.px(ICON_CORNER_RADIUS_DP) + ringPadding;
            canvas.drawRoundRect(ringRect, cornerRadius, cornerRadius,
                    UiKit.strokePaint((0x55 << 24) | accentRgb,
                            UiKit.px(FOCUS_GLOW_WIDTH_DP)));
            canvas.drawRoundRect(ringRect, cornerRadius, cornerRadius,
                    UiKit.strokePaint(accentColor, UiKit.px(FOCUS_RING_WIDTH_DP)));
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int favoriteCount = favoriteApps.size();
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (focusedIndex > 0) {
                    focusedIndex--;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (focusedIndex < favoriteCount + 1) {
                    focusedIndex++;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                activateFocusedItem();
                return true;
            case KeyEvent.KEYCODE_MENU:
                callback.onSettingsRequested();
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
            callback.onSettingsRequested();
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    private void activateFocusedItem() {
        int favoriteCount = favoriteApps.size();
        if (focusedIndex < favoriteCount) {
            callback.onAppSelected(favoriteApps.get(focusedIndex));
        } else if (focusedIndex == favoriteCount) {
            callback.onAllAppsRequested();
        } else {
            callback.onSettingsRequested();
        }
    }

    private void startWallpaperCrossfade() {
        previousWallpaperBitmap = UiKit.wallpaperBitmap;
        UiKit.reloadWallpaper(getContext());
        crossfadeProgress = 0f;

        ValueAnimator crossfadeAnimator = ValueAnimator.ofFloat(0f, 1f);
        crossfadeAnimator.setDuration(CROSSFADE_DURATION_MS);
        crossfadeAnimator.setInterpolator(new LinearInterpolator());
        crossfadeAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                crossfadeProgress = (float) animation.getAnimatedValue();
                invalidate();
            }
        });
        crossfadeAnimator.start();
    }

    /** Updates the clock once every few seconds so the minutes stay current. */
    private final class ClockTicker implements Runnable {

        @Override
        public void run() {
            invalidate();
            handler.postDelayed(this, CLOCK_REFRESH_INTERVAL_MS);
        }
    }

    /**
     * Advances the wallpaper every minute when the slideshow is enabled.
     *
     * <p>A named class is used instead of an anonymous one because d8 8.2 crashes on
     * anonymous classes created in field initializers.</p>
     */
    private final class SlideshowTicker implements Runnable {

        @Override
        public void run() {
            if (preferences.isSlideshowEnabled()
                    && preferences.backgroundMode() == LauncherPreferences.BACKGROUND_WALLPAPER) {
                int nextWallpaperId = (preferences.wallpaperId() + 1) % WALLPAPER_COUNT;
                preferences.setWallpaperId(nextWallpaperId);
                startWallpaperCrossfade();
            }
            handler.postDelayed(this, SLIDESHOW_INTERVAL_MS);
        }
    }
}
