package dev.raricy.mi_tv_launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

import java.util.List;

/**
 * Picker that assigns an action to the Mi button.
 *
 * <p>The first grid item opens the All Apps screen, the rest are regular applications.
 * The current choice is marked with a check badge.</p>
 */
public class AppPickerView extends View implements GridFocus.Restorable {

    /** Receives navigation events from the Mi button picker. */
    public interface Callback {

        /** Called after a new Mi target was stored. */
        void onAppPicked();

        /** Called when the user leaves the picker without changing anything. */
        void onAppPickerCancelled();
    }

    private static final int COLUMN_COUNT = 6;
    private static final int ROW_COUNT = 3;
    private static final int ITEMS_PER_PAGE = COLUMN_COUNT * ROW_COUNT;

    private static final int ICON_SIZE_DP = 150;
    private static final int ICON_GAP_DP = 58;
    private static final int ROW_PITCH_DP = 238;
    private static final int GRID_TOP_DP = 236;
    private static final int TITLE_TOP_DP = 78;
    private static final int TITLE_LEFT_DP = 92;
    private static final int TITLE_TEXT_SIZE_DP = 44;
    private static final int SUBTITLE_TEXT_SIZE_DP = 24;
    private static final int LABEL_TEXT_SIZE_DP = 21;
    private static final int LABEL_OFFSET_DP = 26;
    private static final int FOCUS_PADDING_DP = 10;
    private static final int ICON_CORNER_RADIUS_DP = 36;
    private static final int FOCUS_RING_WIDTH_DP = 5;
    private static final int MAX_LABEL_LENGTH = 18;
    private static final int PAGE_INDICATOR_BOTTOM_DP = 40;
    private static final int PAGE_INDICATOR_GAP_DP = 34;
    private static final float PAGE_INDICATOR_RADIUS_DP = 4.5f;
    private static final int SCRIM_COLOR = 0xA0000000;

    private final AppRepository appRepository;
    private final LauncherPreferences preferences;
    private final Callback callback;

    private int currentPage;
    private int focusedIndex;

    public AppPickerView(Context context, AppRepository appRepository,
            LauncherPreferences preferences, Callback callback) {
        super(context);
        this.appRepository = appRepository;
        this.preferences = preferences;
        this.callback = callback;
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    private int itemCount() {
        return appRepository.installedApps.size() + 1;
    }

    @Override
    public void restoreFocus(List<AppRepository.AppEntry> previousApps) {
        int restoredIndex = GridFocus.restore(previousApps, appRepository.installedApps,
                focusedIndex - 1);
        focusedIndex = restoredIndex + 1;
        currentPage = focusedIndex / ITEMS_PER_PAGE;
        invalidate();
    }

    private int pageCount() {
        return Math.max(1, (itemCount() + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        UiKit.drawBackground(canvas, preferences.backgroundMode());
        canvas.drawRect(0, 0, UiKit.screenWidth, UiKit.screenHeight,
                UiKit.fillPaint(SCRIM_COLOR));

        Paint titlePaint = UiKit.textPaint(TITLE_TEXT_SIZE_DP, 0xF0FFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        float titleBaseline = UiKit.px(TITLE_TOP_DP) + titlePaint.getTextSize() * 0.8f;
        canvas.drawText("Mi button", UiKit.px(TITLE_LEFT_DP), titleBaseline, titlePaint);

        Paint subtitlePaint = UiKit.textPaint(SUBTITLE_TEXT_SIZE_DP, 0x7AFFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        canvas.drawText("Choose what the Mi key opens", UiKit.px(TITLE_LEFT_DP + 2),
                titleBaseline + UiKit.px(34), subtitlePaint);

        drawGrid(canvas);
        drawPageIndicator(canvas);
    }

    private void drawGrid(Canvas canvas) {
        int installedAppCount = appRepository.installedApps.size();
        int firstItemIndex = currentPage * ITEMS_PER_PAGE;
        int lastItemIndex = Math.min(itemCount(), firstItemIndex + ITEMS_PER_PAGE);

        float iconSize = UiKit.px(ICON_SIZE_DP);
        float iconGap = UiKit.px(ICON_GAP_DP);
        float rowPitch = UiKit.px(ROW_PITCH_DP);
        float gridWidth = COLUMN_COUNT * iconSize + (COLUMN_COUNT - 1) * iconGap;
        float gridLeft = (UiKit.screenWidth - gridWidth) / 2f;
        float gridTop = UiKit.px(GRID_TOP_DP);
        int accentColor = preferences.accentColor();
        String currentTarget = preferences.miTargetPackage();
        List<AppRepository.AppEntry> installedApps = appRepository.installedApps;

        for (int itemIndex = firstItemIndex; itemIndex < lastItemIndex; itemIndex++) {
            int pageItemIndex = itemIndex - firstItemIndex;
            int column = pageItemIndex % COLUMN_COUNT;
            int row = pageItemIndex / COLUMN_COUNT;
            float iconLeft = gridLeft + column * (iconSize + iconGap);
            float iconTop = gridTop + row * rowPitch;

            String itemPackageName;
            String itemLabel;
            if (itemIndex == 0) {
                itemPackageName = LauncherPreferences.MI_TARGET_ALL_APPS;
                itemLabel = "All Apps";
            } else {
                AppRepository.AppEntry appEntry = installedApps.get(itemIndex - 1);
                itemPackageName = appEntry.packageName;
                itemLabel = appEntry.displayLabel;
            }
            boolean isSelected = currentTarget.equals(itemPackageName);

            if (itemIndex == focusedIndex) {
                drawFocusRing(canvas, iconLeft, iconTop, iconSize, accentColor);
            }
            if (itemIndex == 0) {
                drawAllAppsTile(canvas, iconLeft, iconTop, iconSize);
            } else {
                canvas.drawBitmap(UiKit.loadIcon(getContext(), itemPackageName,
                        (int) iconSize), iconLeft, iconTop, null);
            }
            if (isSelected) {
                drawCheckBadge(canvas, iconLeft, iconTop, iconSize, accentColor);
            }

            Paint labelPaint = UiKit.textPaint(LABEL_TEXT_SIZE_DP,
                    itemIndex == focusedIndex ? 0xFFFFFFFF : 0x96FFFFFF,
                    UiKit.TYPEFACE_REGULAR, Paint.Align.CENTER);
            String shortenedLabel = shortenLabel(itemLabel);
            float labelBaseline = iconTop + iconSize + UiKit.px(LABEL_OFFSET_DP)
                    + labelPaint.getTextSize() * 0.8f;
            canvas.drawText(shortenedLabel, iconLeft + iconSize / 2,
                    labelBaseline, labelPaint);
        }
    }

    private void drawAllAppsTile(Canvas canvas, float left, float top, float size) {
        RectF tileRect = new RectF(left, top, left + size, top + size);
        canvas.drawRoundRect(tileRect, UiKit.px(40), UiKit.px(40),
                UiKit.fillPaint(0x1AFFFFFF));
        canvas.drawRoundRect(tileRect, UiKit.px(40), UiKit.px(40),
                UiKit.strokePaint(0x33FFFFFF, UiKit.px(1.5f)));
        UiKit.drawGridGlyph(canvas, left + size / 2, top + size / 2, 0xE0FFFFFF);
    }

    private void drawFocusRing(Canvas canvas, float left, float top, float size,
            int accentColor) {
        float padding = UiKit.px(FOCUS_PADDING_DP);
        RectF ringRect = new RectF(left - padding, top - padding,
                left + size + padding, top + size + padding);
        float cornerRadius = UiKit.px(ICON_CORNER_RADIUS_DP) + padding;
        canvas.drawRoundRect(ringRect, cornerRadius, cornerRadius,
                UiKit.strokePaint(accentColor, UiKit.px(FOCUS_RING_WIDTH_DP)));
    }

    private void drawCheckBadge(Canvas canvas, float left, float top, float size,
            int accentColor) {
        float badgeCenterX = left + size - UiKit.px(10);
        float badgeCenterY = top + UiKit.px(8);
        canvas.drawCircle(badgeCenterX, badgeCenterY, UiKit.px(17),
                UiKit.fillPaint(accentColor));

        Paint tickPaint = UiKit.strokePaint(0xFFFFFFFF, UiKit.px(3.4f));
        tickPaint.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(badgeCenterX - UiKit.px(7), badgeCenterY,
                badgeCenterX - UiKit.px(1.5f), badgeCenterY + UiKit.px(6), tickPaint);
        canvas.drawLine(badgeCenterX - UiKit.px(1.5f), badgeCenterY + UiKit.px(6),
                badgeCenterX + UiKit.px(8), badgeCenterY - UiKit.px(6), tickPaint);
    }

    private String shortenLabel(String label) {
        if (label.length() <= MAX_LABEL_LENGTH) {
            return label;
        }
        return label.substring(0, MAX_LABEL_LENGTH - 1) + "…";
    }

    private void drawPageIndicator(Canvas canvas) {
        int pageCount = pageCount();
        if (pageCount <= 1) {
            return;
        }
        float centerX = UiKit.screenWidth / 2f;
        float centerY = UiKit.screenHeight - UiKit.px(PAGE_INDICATOR_BOTTOM_DP);
        for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
            Paint dotPaint = UiKit.fillPaint(
                    pageIndex == currentPage ? 0xDCFFFFFF : 0x46FFFFFF);
            float offset = (pageIndex - (pageCount - 1) / 2f) * UiKit.px(PAGE_INDICATOR_GAP_DP);
            canvas.drawCircle(centerX + offset, centerY,
                    UiKit.px(PAGE_INDICATOR_RADIUS_DP), dotPaint);
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        int itemCount = itemCount();
        int pageItemIndex = focusedIndex - currentPage * ITEMS_PER_PAGE;
        int column = pageItemIndex % COLUMN_COUNT;
        int row = pageItemIndex / COLUMN_COUNT;

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (column > 0 && focusedIndex > 0) {
                    focusedIndex--;
                } else if (currentPage > 0) {
                    currentPage--;
                    focusedIndex = Math.min(itemCount - 1,
                            currentPage * ITEMS_PER_PAGE + ITEMS_PER_PAGE - 1);
                }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (column < COLUMN_COUNT - 1 && focusedIndex < itemCount - 1) {
                    focusedIndex++;
                } else if (currentPage < pageCount() - 1) {
                    currentPage++;
                    focusedIndex = Math.min(itemCount - 1,
                            currentPage * ITEMS_PER_PAGE);
                }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_UP:
                if (row > 0) {
                    focusedIndex -= COLUMN_COUNT;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:
                if (focusedIndex + COLUMN_COUNT < itemCount && row < ROW_COUNT - 1) {
                    focusedIndex += COLUMN_COUNT;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                storeFocusedTarget();
                return true;
            case KeyEvent.KEYCODE_BACK:
                callback.onAppPickerCancelled();
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }

    private void storeFocusedTarget() {
        if (focusedIndex == 0) {
            preferences.setMiTargetPackage(LauncherPreferences.MI_TARGET_ALL_APPS);
        } else {
            preferences.setMiTargetPackage(
                    appRepository.installedApps.get(focusedIndex - 1).packageName);
        }
        callback.onAppPicked();
    }
}
