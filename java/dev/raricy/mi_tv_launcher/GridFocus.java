package dev.raricy.mi_tv_launcher;

import java.util.List;

final class GridFocus {
    interface Restorable {
        /** Restores the selection after the installed-app list changes. */
        void restoreFocus(List<AppRepository.AppEntry> previousApps);
    }

    private GridFocus() {
    }

    static int restore(List<AppRepository.AppEntry> previousItems,
            List<AppRepository.AppEntry> items, int previousIndex) {
        if (previousIndex < 0 || items.isEmpty()) {
            return -1;
        }
        if (previousIndex < previousItems.size()) {
            String focusedPackage = previousItems.get(previousIndex).packageName;
            for (int index = 0; index < items.size(); index++) {
                if (focusedPackage.equals(items.get(index).packageName)) {
                    return index;
                }
            }
        }
        return Math.min(previousIndex, items.size() - 1);
    }
}
