package dev.raricy.mi_tv_launcher;

import android.content.Context;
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

/**
 * Launcher settings: accent color, background mode, favorites, Mi button and TV settings.
 *
 * <p>Each row keeps its own focused value; the value is applied with the OK key, while the
 * left and right keys only move the focus inside the row.</p>
 */
public class SettingsView extends View {

    /** Receives navigation events from the settings screen. */
    public interface Callback {

        /** Closes settings and returns to the home screen. */
        void onCloseRequested();

        /** Opens the favorites picker. */
        void onFavoritesRequested();

        /** Opens the Mi button target picker. */
        void onMiPickerRequested();

        /** Opens the wallpaper picker. */
        void onWallpaperPickerRequested();

        /** Opens the stock Android TV settings. */
        void onTvSettingsRequested();
    }

    private static final int ROW_ACCENT_COLOR = 0;
    private static final int ROW_BACKGROUND = 1;
    private static final int ROW_FAVORITES = 2;
    private static final int ROW_MI_BUTTON = 3;
    private static final int ROW_TV_SETTINGS = 4;
    private static final int ROW_COUNT = 5;

    private static final int PANEL_WIDTH_DP = 1120;
    private static final int PANEL_HEIGHT_DP = 1000;
    private static final int PANEL_CORNER_RADIUS_DP = 52;
    private static final int PANEL_GLASS_MARGIN_DP = 18;
    private static final int PANEL_DARK_ALPHA = 107;
    private static final int PANEL_TINT_ALPHA = 10;
    private static final int PANEL_LEFT_PADDING_DP = 64;
    private static final int TITLE_TOP_DP = 48;
    private static final int TITLE_TEXT_SIZE_DP = 40;

    private static final int ACCENT_ROW_TOP_DP = 150;
    private static final int ACCENT_SWATCH_RADIUS_DP = 24;
    private static final int ACCENT_SELECTED_RADIUS_DP = 32;
    private static final int ACCENT_FOCUS_RADIUS_DP = 40;
    private static final int ACCENT_START_X_DP = 100;
    private static final int ACCENT_SPACING_DP = 82;
    private static final int ACCENT_LABEL_TEXT_SIZE_DP = 23;

    private static final int BACKGROUND_ROW_TOP_DP = 300;
    private static final int BACKGROUND_CHIP_WIDTH_DP = 300;
    private static final int BACKGROUND_CHIP_HEIGHT_DP = 112;
    private static final int BACKGROUND_CHIP_GAP_DP = 22;
    private static final int BACKGROUND_CHIP_OFFSET_DP = 38;
    private static final int BACKGROUND_THUMB_LEFT_DP = 14;
    private static final int BACKGROUND_THUMB_TOP_DP = 8;
    private static final int BACKGROUND_THUMB_SIZE_DP = 96;
    private static final int BACKGROUND_LABEL_OFFSET_DP = 128;
    private static final int BACKGROUND_LABEL_TOP_DP = 64;
    private static final int CHIP_CORNER_RADIUS_DP = 22;
    private static final int CHIP_TEXT_SIZE_DP = 24;

    private static final int SIMPLE_ROW_FAVORITES_TOP_DP = 512;
    private static final int SIMPLE_ROW_MI_TOP_DP = 676;
    private static final int SIMPLE_ROW_TV_TOP_DP = 840;
    private static final int SIMPLE_CHIP_WIDTH_DP = 460;
    private static final int SIMPLE_CHIP_HEIGHT_DP = 72;
    private static final int SIMPLE_CHIP_OFFSET_DP = 36;
    private static final int SIMPLE_CHIP_CORNER_RADIUS_DP = 18;
    private static final int SIMPLE_TEXT_SIZE_DP = 25;

    private static final int FOCUS_INSET_DP = 5;
    private static final int FOCUS_RING_WIDTH_DP = 2;
    private static final int VALUE_FOCUS_INSET_DP = 5;

    private static final int SCRIM_COLOR = 0x96000000;

    private final LauncherPreferences preferences;
    private final Callback callback;

    private int focusedRow;
    private int focusedValueIndex;

    private int panelWidth;
    private int panelHeight;
    private int panelLeft;
    private int panelTop;
    private Bitmap panelBitmap;
    private Bitmap panelBlurSource;
    private int panelBackgroundMode = -1;

    public SettingsView(Context context, LauncherPreferences preferences,
            Callback callback) {
        super(context);
        this.preferences = preferences;
        this.callback = callback;
        setFocusable(true);
        setFocusableInTouchMode(true);
        syncFocusedValueIndex();
    }

    private void syncFocusedValueIndex() {
        if (focusedRow == ROW_ACCENT_COLOR) {
            focusedValueIndex = 0;
            for (int colorIndex = 0;
                    colorIndex < LauncherPreferences.ACCENT_COLORS.length;
                    colorIndex++) {
                if (LauncherPreferences.ACCENT_COLORS[colorIndex]
                        == preferences.accentColor()) {
                    focusedValueIndex = colorIndex;
                }
            }
        } else if (focusedRow == ROW_BACKGROUND) {
            focusedValueIndex = preferences.backgroundMode();
        } else {
            focusedValueIndex = 0;
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        UiKit.drawBackground(canvas, preferences.backgroundMode());
        canvas.drawRect(0, 0, UiKit.screenWidth, UiKit.screenHeight,
                UiKit.fillPaint(SCRIM_COLOR));

        panelWidth = (int) UiKit.px(PANEL_WIDTH_DP);
        panelHeight = (int) UiKit.px(PANEL_HEIGHT_DP);
        panelLeft = (UiKit.screenWidth - panelWidth) / 2;
        panelTop = (UiKit.screenHeight - panelHeight) / 2;

        int backgroundMode = preferences.backgroundMode();
        if (panelBitmap == null || panelBackgroundMode != backgroundMode
                || panelBlurSource != UiKit.blurredWallpaperBitmap) {
            int glassMargin = (int) UiKit.px(PANEL_GLASS_MARGIN_DP);
            Rect glassSourceRect = new Rect(
                    panelLeft - glassMargin,
                    panelTop - glassMargin,
                    panelLeft + panelWidth + glassMargin,
                    panelTop + panelHeight + glassMargin);
            panelBitmap = UiKit.createGlassPanel(panelWidth, panelHeight,
                    UiKit.px(PANEL_CORNER_RADIUS_DP), glassSourceRect,
                    PANEL_DARK_ALPHA, PANEL_TINT_ALPHA);
            panelBackgroundMode = backgroundMode;
            panelBlurSource = UiKit.blurredWallpaperBitmap;
        }
        canvas.drawBitmap(panelBitmap, panelLeft, panelTop, null);

        Paint titlePaint = UiKit.textPaint(TITLE_TEXT_SIZE_DP, 0xF2FFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        canvas.drawText("Settings",
                panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP),
                panelTop + UiKit.px(TITLE_TOP_DP) + titlePaint.getTextSize() * 0.8f,
                titlePaint);

        drawAccentColorRow(canvas);
        drawBackgroundRow(canvas);
        drawSimpleRow(canvas, ROW_FAVORITES, "Favorites", "Choose apps",
                panelTop + UiKit.px(SIMPLE_ROW_FAVORITES_TOP_DP));
        drawSimpleRow(canvas, ROW_MI_BUTTON, "Mi button", miTargetName(),
                panelTop + UiKit.px(SIMPLE_ROW_MI_TOP_DP));
        drawSimpleRow(canvas, ROW_TV_SETTINGS, "TV settings", "Open TV settings",
                panelTop + UiKit.px(SIMPLE_ROW_TV_TOP_DP));
    }

    private String miTargetName() {
        String targetPackage = preferences.miTargetPackage();
        if (LauncherPreferences.MI_TARGET_ALL_APPS.equals(targetPackage)) {
            return "All Apps";
        }
        try {
            return getContext().getPackageManager().getApplicationLabel(
                    getContext().getPackageManager()
                            .getApplicationInfo(targetPackage, 0)).toString();
        } catch (Exception exception) {
            return targetPackage;
        }
    }

    private Paint labelPaint(boolean isFocused) {
        return UiKit.textPaint(ACCENT_LABEL_TEXT_SIZE_DP,
                isFocused ? 0xF0FFFFFF : 0x8CFFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
    }

    private void drawAccentColorRow(Canvas canvas) {
        float labelBaseline = panelTop + UiKit.px(ACCENT_ROW_TOP_DP);
        boolean isRowFocused = focusedRow == ROW_ACCENT_COLOR;
        canvas.drawText("Accent color",
                panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP), labelBaseline,
                labelPaint(isRowFocused));

        int currentAccentColor = preferences.accentColor();
        int[] accentColors = LauncherPreferences.ACCENT_COLORS;
        for (int colorIndex = 0; colorIndex < accentColors.length; colorIndex++) {
            float centerX = panelLeft + UiKit.px(ACCENT_START_X_DP)
                    + colorIndex * UiKit.px(ACCENT_SPACING_DP);
            float centerY = labelBaseline + UiKit.px(70);
            boolean isSelected = accentColors[colorIndex] == currentAccentColor;
            boolean isValueFocused =
                    isRowFocused && focusedValueIndex == colorIndex;

            canvas.drawCircle(centerX, centerY, UiKit.px(ACCENT_SWATCH_RADIUS_DP),
                    UiKit.fillPaint(accentColors[colorIndex]));
            if (isSelected) {
                canvas.drawCircle(centerX, centerY,
                        UiKit.px(ACCENT_SELECTED_RADIUS_DP),
                        UiKit.strokePaint(accentColors[colorIndex], UiKit.px(3.5f)));
            }
            if (isValueFocused) {
                RectF focusRect = new RectF(
                        centerX - UiKit.px(ACCENT_FOCUS_RADIUS_DP),
                        centerY - UiKit.px(ACCENT_FOCUS_RADIUS_DP),
                        centerX + UiKit.px(ACCENT_FOCUS_RADIUS_DP),
                        centerY + UiKit.px(ACCENT_FOCUS_RADIUS_DP));
                canvas.drawRoundRect(focusRect, UiKit.px(16), UiKit.px(16),
                        UiKit.strokePaint(preferences.accentColor(), UiKit.px(2.5f)));
            }
        }
    }

    private void drawBackgroundRow(Canvas canvas) {
        float labelBaseline = panelTop + UiKit.px(BACKGROUND_ROW_TOP_DP);
        boolean isRowFocused = focusedRow == ROW_BACKGROUND;
        canvas.drawText("Background",
                panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP), labelBaseline,
                labelPaint(isRowFocused));

        String[] backgroundNames = {"Wallpaper", "Gradient", "Dark"};
        int currentBackgroundMode = preferences.backgroundMode();
        for (int modeIndex = 0; modeIndex < backgroundNames.length; modeIndex++) {
            float chipLeft = panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP)
                    + modeIndex * (UiKit.px(BACKGROUND_CHIP_WIDTH_DP)
                            + UiKit.px(BACKGROUND_CHIP_GAP_DP));
            float chipTop = labelBaseline + UiKit.px(BACKGROUND_CHIP_OFFSET_DP);
            RectF chipRect = new RectF(chipLeft, chipTop,
                    chipLeft + UiKit.px(BACKGROUND_CHIP_WIDTH_DP),
                    chipTop + UiKit.px(BACKGROUND_CHIP_HEIGHT_DP));
            boolean isSelected = modeIndex == currentBackgroundMode;
            boolean isValueFocused = isRowFocused && focusedValueIndex == modeIndex;

            canvas.drawRoundRect(chipRect, UiKit.px(CHIP_CORNER_RADIUS_DP),
                    UiKit.px(CHIP_CORNER_RADIUS_DP),
                    UiKit.fillPaint(isSelected ? 0x18FFFFFF : 0x08FFFFFF));
            canvas.drawRoundRect(chipRect, UiKit.px(CHIP_CORNER_RADIUS_DP),
                    UiKit.px(CHIP_CORNER_RADIUS_DP),
                    UiKit.strokePaint(
                            isSelected ? preferences.accentColor() : 0x1AFFFFFF,
                            isSelected ? UiKit.px(2.5f) : UiKit.px(1)));
            if (isValueFocused) {
                RectF focusRect = new RectF(chipRect);
                focusRect.inset(-UiKit.px(VALUE_FOCUS_INSET_DP),
                        -UiKit.px(VALUE_FOCUS_INSET_DP));
                canvas.drawRoundRect(focusRect, UiKit.px(26), UiKit.px(26),
                        UiKit.strokePaint(0xCCFFFFFF, UiKit.px(FOCUS_RING_WIDTH_DP)));
            }

            RectF thumbnailRect = new RectF(
                    chipLeft + UiKit.px(BACKGROUND_THUMB_LEFT_DP),
                    chipTop + UiKit.px(BACKGROUND_THUMB_TOP_DP),
                    chipLeft + UiKit.px(BACKGROUND_THUMB_LEFT_DP)
                            + UiKit.px(BACKGROUND_THUMB_SIZE_DP),
                    chipTop + UiKit.px(BACKGROUND_THUMB_TOP_DP)
                            + UiKit.px(BACKGROUND_THUMB_SIZE_DP));
            drawBackgroundThumbnail(canvas, thumbnailRect, modeIndex);

            Paint namePaint = UiKit.textPaint(CHIP_TEXT_SIZE_DP,
                    isSelected ? 0xEBFFFFFF : 0x96FFFFFF,
                    UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
            canvas.drawText(backgroundNames[modeIndex],
                    chipLeft + UiKit.px(BACKGROUND_LABEL_OFFSET_DP),
                    chipTop + UiKit.px(BACKGROUND_LABEL_TOP_DP), namePaint);

            if (modeIndex == 0) {
                Paint chevronPaint = UiKit.textPaint(26, 0x8CFFFFFF,
                        UiKit.TYPEFACE_REGULAR, Paint.Align.RIGHT);
                canvas.drawText("›",
                        chipLeft + UiKit.px(BACKGROUND_CHIP_WIDTH_DP - 16),
                        chipTop + UiKit.px(BACKGROUND_LABEL_TOP_DP), chevronPaint);
            }
        }
    }

    private void drawBackgroundThumbnail(Canvas canvas, RectF thumbnailRect,
            int backgroundMode) {
        if (backgroundMode == 0 && UiKit.wallpaperBitmap != null) {
            Rect sourceRect = new Rect(0, 0,
                    UiKit.wallpaperBitmap.getWidth(), UiKit.wallpaperBitmap.getHeight());
            canvas.save();
            Path clipPath = new Path();
            clipPath.addRoundRect(thumbnailRect, UiKit.px(14), UiKit.px(14),
                    Path.Direction.CW);
            canvas.clipPath(clipPath);
            canvas.drawBitmap(UiKit.wallpaperBitmap, sourceRect, thumbnailRect,
                    UiKit.bitmapPaint());
            canvas.restore();
        } else if (backgroundMode == 1) {
            Paint gradientPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            gradientPaint.setShader(new LinearGradient(
                    thumbnailRect.left, thumbnailRect.top,
                    thumbnailRect.right, thumbnailRect.bottom,
                    new int[]{0xFF3A2A8C, 0xFF7A3AA0, 0xFF2A1A5C},
                    null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(thumbnailRect, UiKit.px(14), UiKit.px(14),
                    gradientPaint);
        } else {
            canvas.drawRoundRect(thumbnailRect, UiKit.px(14), UiKit.px(14),
                    UiKit.fillPaint(0xFF0A0A0C));
        }
    }

    private void drawSimpleRow(Canvas canvas, int rowIndex, String label,
            String value, float labelBaseline) {
        boolean isRowFocused = focusedRow == rowIndex;
        canvas.drawText(label, panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP),
                labelBaseline, labelPaint(isRowFocused));

        float chipTop = labelBaseline + UiKit.px(SIMPLE_CHIP_OFFSET_DP);
        RectF chipRect = new RectF(
                panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP),
                chipTop,
                panelLeft + UiKit.px(PANEL_LEFT_PADDING_DP)
                        + UiKit.px(SIMPLE_CHIP_WIDTH_DP),
                chipTop + UiKit.px(SIMPLE_CHIP_HEIGHT_DP));
        canvas.drawRoundRect(chipRect, UiKit.px(SIMPLE_CHIP_CORNER_RADIUS_DP),
                UiKit.px(SIMPLE_CHIP_CORNER_RADIUS_DP),
                UiKit.fillPaint(isRowFocused ? 0x1AFFFFFF : 0x10FFFFFF));
        canvas.drawRoundRect(chipRect, UiKit.px(SIMPLE_CHIP_CORNER_RADIUS_DP),
                UiKit.px(SIMPLE_CHIP_CORNER_RADIUS_DP),
                UiKit.strokePaint(
                        isRowFocused ? preferences.accentColor() : 0x1AFFFFFF,
                        isRowFocused ? UiKit.px(2.5f) : UiKit.px(1)));

        Paint valuePaint = UiKit.textPaint(SIMPLE_TEXT_SIZE_DP, 0xE1FFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        float valueBaseline = chipRect.centerY() + valuePaint.getTextSize() * 0.35f;
        canvas.drawText(value, chipRect.left + UiKit.px(28), valueBaseline, valuePaint);

        Paint chevronPaint = UiKit.textPaint(30, 0x8CFFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.RIGHT);
        canvas.drawText("›", chipRect.right - UiKit.px(22),
                chipRect.centerY() + chevronPaint.getTextSize() * 0.3f, chevronPaint);
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_UP:
                if (focusedRow > 0) {
                    focusedRow--;
                    syncFocusedValueIndex();
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focusedRow < ROW_COUNT - 1) {
                    focusedRow++;
                    syncFocusedValueIndex();
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_LEFT:
                moveFocusedValue(-1);
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                moveFocusedValue(1);
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                applyFocusedValue();
                return true;
            case KeyEvent.KEYCODE_BACK:
                callback.onCloseRequested();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private void moveFocusedValue(int direction) {
        if (focusedRow == ROW_ACCENT_COLOR) {
            int colorCount = LauncherPreferences.ACCENT_COLORS.length;
            focusedValueIndex = (focusedValueIndex + direction + colorCount) % colorCount;
            invalidate();
        } else if (focusedRow == ROW_BACKGROUND) {
            focusedValueIndex = (focusedValueIndex + direction + 3) % 3;
            invalidate();
        }
    }

    private void applyFocusedValue() {
        switch (focusedRow) {
            case ROW_ACCENT_COLOR:
                preferences.setAccentColor(
                        LauncherPreferences.ACCENT_COLORS[focusedValueIndex]);
                invalidate();
                break;
            case ROW_BACKGROUND:
                if (focusedValueIndex == 0) {
                    callback.onWallpaperPickerRequested();
                } else {
                    preferences.setBackgroundMode(focusedValueIndex);
                    panelBackgroundMode = -1;
                    invalidate();
                }
                break;
            case ROW_FAVORITES:
                callback.onFavoritesRequested();
                break;
            case ROW_MI_BUTTON:
                callback.onMiPickerRequested();
                break;
            case ROW_TV_SETTINGS:
                callback.onTvSettingsRequested();
                break;
            default:
                break;
        }
    }
}
