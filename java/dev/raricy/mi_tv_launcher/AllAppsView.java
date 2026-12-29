package dev.raricy.mi_tv_launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.View;

import java.util.List;

/**
 * Paginated grid with every installed application.
 *
 * <p>The grid shows six columns and three rows per page; left and right presses on the
 * edges switch pages.</p>
 */
public class AllAppsView extends View implements GridFocus.Restorable {

    /** Receives navigation events from the All Apps grid. */
    public interface Callback {

        /** Called when the user presses Back. */
        void onBackRequested();

        /** Called when the user confirms an application. */
        void onAppSelected(AppRepository.AppEntry appEntry);
    }

    private static final int COLUMN_COUNT = 6;
    private static final int ROW_COUNT = 3;
    private static final int ITEMS_PER_PAGE = COLUMN_COUNT * ROW_COUNT;

    private static final int ICON_SIZE_DP = 160;
    private static final int ICON_GAP_DP = 60;
    private static final int ROW_PITCH_DP = 244;
    private static final int GRID_TOP_DP = 226;
    private static final int TITLE_TOP_DP = 78;
    private static final int TITLE_LEFT_DP = 92;
    private static final int TITLE_TEXT_SIZE_DP = 44;
    private static final int LABEL_TEXT_SIZE_DP = 23;
    private static final int LABEL_OFFSET_DP = 30;
    private static final int FOCUS_PADDING_DP = 12;
    private static final int ICON_CORNER_RADIUS_DP = 38;
    private static final int FOCUS_GLOW_WIDTH_DP = 14;
    private static final int FOCUS_RING_WIDTH_DP = 5;
    private static final int MAX_LABEL_LENGTH = 18;
    private static final int PAGE_INDICATOR_BOTTOM_DP = 46;
    private static final int PAGE_INDICATOR_GAP_DP = 34;
    private static final float PAGE_INDICATOR_RADIUS_DP = 4.5f;

    private final AppRepository appRepository;
    private final Callback callback;

    private int currentPage;
    private int focusedIndex;

    public AllAppsView(Context context, AppRepository appRepository, Callback callback) {
        super(context);
        this.appRepository = appRepository;
        this.callback = callback;
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    /** Returns to the first page and focuses the first application. */
    public void resetToFirstPage() {
        currentPage = 0;
        focusedIndex = 0;
        invalidate();
    }

    @Override
    public void restoreFocus(List<AppRepository.AppEntry> previousApps) {
        int restoredIndex = GridFocus.restore(previousApps, appRepository.installedApps,
                focusedIndex);
        focusedIndex = Math.max(0, restoredIndex);
        currentPage = focusedIndex / ITEMS_PER_PAGE;
        invalidate();
    }

    private int pageCount() {
        int appCount = appRepository.installedApps.size();
        return Math.max(1, (appCount + ITEMS_PER_PAGE - 1) / ITEMS_PER_PAGE);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        LauncherPreferences preferences = LauncherPreferences.getInstance(getContext());
        UiKit.drawBackground(canvas, preferences.backgroundMode());

        Paint titlePaint = UiKit.textPaint(TITLE_TEXT_SIZE_DP, 0xF0FFFFFF,
                UiKit.TYPEFACE_REGULAR, Paint.Align.LEFT);
        canvas.drawText("All Apps", UiKit.px(TITLE_LEFT_DP),
                UiKit.px(TITLE_TOP_DP) + titlePaint.getTextSize() * 0.8f, titlePaint);

        List<AppRepository.AppEntry> installedApps = appRepository.installedApps;
        int firstItemIndex = currentPage * ITEMS_PER_PAGE;
        int lastItemIndex = Math.min(installedApps.size(), firstItemIndex + ITEMS_PER_PAGE);

        float iconSize = UiKit.px(ICON_SIZE_DP);
        float iconGap = UiKit.px(ICON_GAP_DP);
        float rowPitch = UiKit.px(ROW_PITCH_DP);
        float gridWidth = COLUMN_COUNT * iconSize + (COLUMN_COUNT - 1) * iconGap;
        float gridLeft = (UiKit.screenWidth - gridWidth) / 2f;
        float gridTop = UiKit.px(GRID_TOP_DP);
        int accentColor = preferences.accentColor();

        for (int itemIndex = firstItemIndex; itemIndex < lastItemIndex; itemIndex++) {
            int pageItemIndex = itemIndex - firstItemIndex;
            int column = pageItemIndex % COLUMN_COUNT;
            int row = pageItemIndex / COLUMN_COUNT;
            float iconLeft = gridLeft + column * (iconSize + iconGap);
            float iconTop = gridTop + row * rowPitch;
            AppRepository.AppEntry appEntry = installedApps.get(itemIndex);

            if (itemIndex == focusedIndex) {
                drawFocusRing(canvas, iconLeft, iconTop, iconSize, accentColor);
            }
            canvas.drawBitmap(UiKit.loadIcon(getContext(), appEntry.packageName,
                    (int) iconSize), iconLeft, iconTop, null);

            Paint labelPaint = UiKit.textPaint(LABEL_TEXT_SIZE_DP,
                    itemIndex == focusedIndex ? 0xFFFFFFFF : 0xB4FFFFFF,
                    UiKit.TYPEFACE_MEDIUM, Paint.Align.CENTER);
            String displayLabel = shortenLabel(appEntry.displayLabel);
            float labelBaseline = iconTop + iconSize + UiKit.px(LABEL_OFFSET_DP)
                    + labelPaint.getTextSize() * 0.8f;
            canvas.drawText(displayLabel, iconLeft + iconSize / 2, labelBaseline, labelPaint);
        }

        drawPageIndicator(canvas);
    }

    private String shortenLabel(String displayLabel) {
        if (displayLabel.length() <= MAX_LABEL_LENGTH) {
            return displayLabel;
        }
        return displayLabel.substring(0, MAX_LABEL_LENGTH - 1) + "…";
    }

    private void drawFocusRing(Canvas canvas, float iconLeft, float iconTop,
            float iconSize, int accentColor) {
        float padding = UiKit.px(FOCUS_PADDING_DP);
        RectF ringRect = new RectF(iconLeft - padding, iconTop - padding,
                iconLeft + iconSize + padding, iconTop + iconSize + padding);
        float cornerRadius = UiKit.px(ICON_CORNER_RADIUS_DP) + padding;
        int accentRgb = accentColor & 0x00FFFFFF;
        canvas.drawRoundRect(ringRect, cornerRadius, cornerRadius,
                UiKit.strokePaint((0x55 << 24) | accentRgb,
                        UiKit.px(FOCUS_GLOW_WIDTH_DP)));
        canvas.drawRoundRect(ringRect, cornerRadius, cornerRadius,
                UiKit.strokePaint(accentColor, UiKit.px(FOCUS_RING_WIDTH_DP)));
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
        int appCount = appRepository.installedApps.size();
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            callback.onBackRequested();
            return true;
        }
        if (appCount == 0) {
            return super.onKeyDown(keyCode, event);
        }

        int pageItemIndex = focusedIndex - currentPage * ITEMS_PER_PAGE;
        int column = pageItemIndex % COLUMN_COUNT;
        int row = pageItemIndex / COLUMN_COUNT;

        switch (keyCode) {
            case KeyEvent.KEYCODE_DPAD_LEFT:
                if (column > 0 && focusedIndex > 0) {
                    focusedIndex--;
                } else if (currentPage > 0) {
                    currentPage--;
                    focusedIndex = Math.min(appCount - 1,
                            currentPage * ITEMS_PER_PAGE + ITEMS_PER_PAGE - 1);
                }
                invalidate();
                return true;
            case KeyEvent.KEYCODE_DPAD_RIGHT:
                if (column < COLUMN_COUNT - 1 && focusedIndex < appCount - 1) {
                    focusedIndex++;
                } else if (currentPage < pageCount() - 1) {
                    currentPage++;
                    focusedIndex = Math.min(appCount - 1,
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
                if (focusedIndex + COLUMN_COUNT < appCount && row < ROW_COUNT - 1) {
                    focusedIndex += COLUMN_COUNT;
                    invalidate();
                }
                return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
                callback.onAppSelected(appRepository.installedApps.get(focusedIndex));
                return true;
            default:
                return super.onKeyDown(keyCode, event);
        }
    }
}
