package dev.raricy.mi_tv_launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

/**
 * Picker that chooses the home screen wallpaper and toggles the slideshow.
 *
 * <p>Every wallpaper is rendered as a rounded thumbnail; the slideshow switch lives in a
 * pill below the grid and is reachable with the Down key.</p>
 */
public class PhotoPickerView extends View {

    /** Receives navigation events from the wallpaper picker. */
    public interface Callback {

        /** Called after a wallpaper was selected. */
        void onWallpaperPicked();

        /** Called when the user leaves the picker without choosing a wallpaper. */
        void onWallpaperPickerCancelled();
    }

    private static final int COLUMN_COUNT = 4;
    private static final int WALLPAPER_COUNT = 8;
    private static final int SLIDESHOW_TOGGLE_INDEX = WALLPAPER_COUNT;

    private static final int THUMBNAIL_WIDTH_DP = 360;
    private static final int THUMBNAIL_HEIGHT_DP = 203;
    private static final int THUMBNAIL_GAP_X_DP = 34;
    private static final int THUMBNAIL_GAP_Y_DP = 96;
    private static final int GRID_TOP_DP = 232;
    private static final int TITLE_TOP_DP = 78;
    private static final int TITLE_LEFT_DP = 92;
    private static final int TITLE_TEXT_SIZE_DP = 44;
    private static final int SUBTITLE_TEXT_SIZE_DP = 24;
    private static final int LABEL_TEXT_SIZE_DP = 23;
    private static final int LABEL_OFFSET_DP = 30;
    private static final int THUMBNAIL_CORNER_RADIUS_DP = 26;
    private static final int FOCUS_INSET_DP = 8;
    private static final int FOCUS_RING_WIDTH_DP = 5;
    private static final int CHECK_BADGE_RADIUS_DP = 19;
    private static final int SCRIM_COLOR = 0xA0000000;

    private static final int SLIDESHOW_PILL_WIDTH_DP = 420;
    private static final int SLIDESHOW_PILL_HEIGHT_DP = 64;
    private static final int SLIDESHOW_PILL_BOTTOM_DP = 150;
    private static final int SLIDESHOW_PILL_CORNER_RADIUS_DP = 20;
    private static final int SLIDESHOW_PILL_TEXT_SIZE_DP = 24;

    private final LauncherPreferences preferences;
    private final Callback callback;

    private int focusedIndex;

    public PhotoPickerView(Context context, LauncherPreferences preferences,
            Callback callback) {
        super(context);
        this.preferences = preferences;
        this.callback = callback;
        focusedIndex = Math.max(0,
                Math.min(WALLPAPER_COUNT - 1, preferences.wallpaperId()));
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    private static String wallpaperName(int wallpaperIndex) {
        switch (wallpaperIndex) {
            case 0:
                return "Ambient";
            case 1:
                return "Lake";
            case 2:
                return "Waterfall";
            case 3:
                return "Coast";
            case 4:
                return "Mountains";
            case 5:
                return "Autumn";
            case 6:
                return "Sunflowers";
            default:
                return "Sunset";
        }
    }

    private static int wallpaperResource(int wallpaperIndex) {
        return wallpaperIndex == 0
                ? R.drawable.wall
                : UiKit.photoResource(wallpaperIndex);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        UiKit.drawBackground(canvas, preferences.backgroundMode());
        canvas.drawRect(0, 0, UiKit.screenWidth, UiKit.screenHeight,
                UiKit.fillPaint(SCRIM_COLOR));

        Paint titlePaint = UiKit.textPaint(TITLE_TEXT_SIZE_DP, 0xF0FFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        float titleBaseline = UiKit.px(TITLE_TOP_DP) + titlePaint.getTextSize() * 0.8f;
        canvas.drawText("Wallpaper", UiKit.px(TITLE_LEFT_DP), titleBaseline, titlePaint);

        Paint subtitlePaint = UiKit.textPaint(SUBTITLE_TEXT_SIZE_DP, 0x7AFFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        canvas.drawText("Choose a photo for the home screen",
                UiKit.px(TITLE_LEFT_DP + 2), titleBaseline + UiKit.px(34), subtitlePaint);

        drawWallpaperGrid(canvas);
        drawSlideshowToggle(canvas);
    }

    private void drawWallpaperGrid(Canvas canvas) {
        float thumbnailWidth = UiKit.px(THUMBNAIL_WIDTH_DP);
        float thumbnailHeight = UiKit.px(THUMBNAIL_HEIGHT_DP);
        float thumbnailGapX = UiKit.px(THUMBNAIL_GAP_X_DP);
        float thumbnailGapY = UiKit.px(THUMBNAIL_GAP_Y_DP);
        float gridWidth = COLUMN_COUNT * thumbnailWidth
                + (COLUMN_COUNT - 1) * thumbnailGapX;
        float gridLeft = (UiKit.screenWidth - gridWidth) / 2f;
        float gridTop = UiKit.px(GRID_TOP_DP);
        int accentColor = preferences.accentColor();
        int selectedWallpaperId = preferences.wallpaperId();

        for (int wallpaperIndex = 0; wallpaperIndex < WALLPAPER_COUNT; wallpaperIndex++) {
            int column = wallpaperIndex % COLUMN_COUNT;
            int row = wallpaperIndex / COLUMN_COUNT;
            float thumbnailLeft = gridLeft + column * (thumbnailWidth + thumbnailGapX);
            float thumbnailTop = gridTop + row * (thumbnailHeight + thumbnailGapY);
            RectF thumbnailRect = new RectF(thumbnailLeft, thumbnailTop,
                    thumbnailLeft + thumbnailWidth, thumbnailTop + thumbnailHeight);

            Bitmap thumbnailBitmap = UiKit.loadPhotoThumbnail(getContext(),
                    wallpaperResource(wallpaperIndex),
                    (int) thumbnailWidth, (int) thumbnailHeight);
            drawThumbnailBitmap(canvas, thumbnailBitmap, thumbnailRect);
            canvas.drawRoundRect(thumbnailRect,
                    UiKit.px(THUMBNAIL_CORNER_RADIUS_DP),
                    UiKit.px(THUMBNAIL_CORNER_RADIUS_DP),
                    UiKit.strokePaint(0x22FFFFFF, UiKit.px(1)));

            if (wallpaperIndex == focusedIndex) {
                drawFocusRing(canvas, thumbnailRect, accentColor);
            }
            if (wallpaperIndex == selectedWallpaperId) {
                drawSelectedBadge(canvas, thumbnailRect, accentColor);
            }

            Paint labelPaint = UiKit.textPaint(LABEL_TEXT_SIZE_DP,
                    wallpaperIndex == focusedIndex ? 0xFFFFFFFF : 0x96FFFFFF,
                    UiKit.TYPEFACE_REGULAR, Paint.Align.CENTER);
            float labelBaseline = thumbnailRect.bottom + UiKit.px(LABEL_OFFSET_DP)
                    + labelPaint.getTextSize() * 0.8f;
            canvas.drawText(wallpaperName(wallpaperIndex),
                    thumbnailRect.centerX(), labelBaseline, labelPaint);
        }
    }

    private void drawThumbnailBitmap(Canvas canvas, Bitmap thumbnailBitmap,
            RectF thumbnailRect) {
        if (thumbnailBitmap == null) {
            return;
        }
        canvas.save();
        Path clipPath = new Path();
        clipPath.addRoundRect(thumbnailRect,
                UiKit.px(THUMBNAIL_CORNER_RADIUS_DP),
                UiKit.px(THUMBNAIL_CORNER_RADIUS_DP), Path.Direction.CW);
        canvas.clipPath(clipPath);
        canvas.drawBitmap(thumbnailBitmap, thumbnailRect.left, thumbnailRect.top,
                UiKit.bitmapPaint());
        canvas.restore();
    }

    private void drawFocusRing(Canvas canvas, RectF thumbnailRect, int accentColor) {
        RectF focusRect = new RectF(thumbnailRect);
        focusRect.inset(-UiKit.px(FOCUS_INSET_DP), -UiKit.px(FOCUS_INSET_DP));
        float cornerRadius = UiKit.px(THUMBNAIL_CORNER_RADIUS_DP + 6);
        canvas.drawRoundRect(focusRect, cornerRadius, cornerRadius,
                UiKit.strokePaint(accentColor, UiKit.px(FOCUS_RING_WIDTH_DP)));
    }

    private void drawSelectedBadge(Canvas canvas, RectF thumbnailRect, int accentColor) {
        float badgeCenterX = thumbnailRect.right - UiKit.px(26);
        float badgeCenterY = thumbnailRect.top + UiKit.px(26);
        canvas.drawCircle(badgeCenterX, badgeCenterY,
                UiKit.px(CHECK_BADGE_RADIUS_DP), UiKit.fillPaint(accentColor));

        Paint tickPaint = UiKit.strokePaint(0xFFFFFFFF, UiKit.px(3.6f));
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(badgeCenterX - UiKit.px(8), badgeCenterY,
                badgeCenterX - UiKit.px(2), badgeCenterY + UiKit.px(7), tickPaint);
        canvas.drawLine(badgeCenterX - UiKit.px(2), badgeCenterY + UiKit.px(7),
                badgeCenterX + UiKit.px(9), badgeCenterY - UiKit.px(7), tickPaint);
    }

    private void drawSlideshowToggle(Canvas canvas) {
        boolean isSlideshowEnabled = preferences.isSlideshowEnabled();
        int accentColor = preferences.accentColor();

        float pillWidth = UiKit.px(SLIDESHOW_PILL_WIDTH_DP);
        float pillHeight = UiKit.px(SLIDESHOW_PILL_HEIGHT_DP);
        float pillLeft = (UiKit.screenWidth - pillWidth) / 2f;
        float pillTop = UiKit.screenHeight - UiKit.px(SLIDESHOW_PILL_BOTTOM_DP);
        RectF pillRect = new RectF(pillLeft, pillTop,
                pillLeft + pillWidth, pillTop + pillHeight);

        canvas.drawRoundRect(pillRect,
                UiKit.px(SLIDESHOW_PILL_CORNER_RADIUS_DP),
                UiKit.px(SLIDESHOW_PILL_CORNER_RADIUS_DP),
                UiKit.fillPaint(isSlideshowEnabled ? 0x1AFFFFFF : 0x0AFFFFFF));
        canvas.drawRoundRect(pillRect,
                UiKit.px(SLIDESHOW_PILL_CORNER_RADIUS_DP),
                UiKit.px(SLIDESHOW_PILL_CORNER_RADIUS_DP),
                UiKit.strokePaint(
                        isSlideshowEnabled ? accentColor : 0x2AFFFFFF,
                        isSlideshowEnabled ? UiKit.px(2.5f) : UiKit.px(1)));

        if (focusedIndex == SLIDESHOW_TOGGLE_INDEX) {
            RectF focusRect = new RectF(pillRect);
            focusRect.inset(-UiKit.px(5), -UiKit.px(5));
            canvas.drawRoundRect(focusRect, UiKit.px(24), UiKit.px(24),
                    UiKit.strokePaint(0xCCFFFFFF, UiKit.px(2)));
        }

        Paint labelPaint = UiKit.textPaint(SLIDESHOW_PILL_TEXT_SIZE_DP,
                0xE6FFFFFF, UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        canvas.drawText("Slideshow", pillLeft + UiKit.px(28),
                pillTop + pillHeight / 2f + labelPaint.getTextSize() * 0.35f, labelPaint);

        Paint statePaint = UiKit.textPaint(SLIDESHOW_PILL_TEXT_SIZE_DP,
                isSlideshowEnabled ? accentColor : 0x8CFFFFFF,
                UiKit.TYPEFACE_MEDIUM, Paint.Align.RIGHT);
        canvas.drawText(isSlideshowEnabled ? "On" : "Off",
                pillLeft + pillWidth - UiKit.px(28),
                pillTop + pillHeight / 2f + statePaint.getTextSize() * 0.35f, statePaint);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (focusedIndex < SLIDESHOW_TOGGLE_INDEX && focusedIndex > 0) {
                    focusedIndex--;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (focusedIndex < SLIDESHOW_TOGGLE_INDEX
                        && focusedIndex < WALLPAPER_COUNT - 1) {
                    focusedIndex++;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (focusedIndex == SLIDESHOW_TOGGLE_INDEX) {
                    focusedIndex = COLUMN_COUNT;
                    invalidate();
                } else if (focusedIndex >= COLUMN_COUNT) {
                    focusedIndex -= COLUMN_COUNT;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focusedIndex < SLIDESHOW_TOGGLE_INDEX) {
                    if (focusedIndex + COLUMN_COUNT < WALLPAPER_COUNT) {
                        focusedIndex += COLUMN_COUNT;
                    } else {
                        focusedIndex = SLIDESHOW_TOGGLE_INDEX;
                    }
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                if (focusedIndex == SLIDESHOW_TOGGLE_INDEX) {
                    preferences.setSlideshowEnabled(!preferences.isSlideshowEnabled());
                    invalidate();
                } else {
                    selectWallpaper(focusedIndex);
                }
                return true;
            case KeyEvent.KEYCODE_BACK:
                callback.onWallpaperPickerCancelled();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private void selectWallpaper(int wallpaperIndex) {
        preferences.setWallpaperId(wallpaperIndex);
        preferences.setBackgroundMode(LauncherPreferences.BACKGROUND_WALLPAPER);
        UiKit.reloadWallpaper(getContext());
        callback.onWallpaperPicked();
    }
}
