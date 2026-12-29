package dev.raricy.mi_tv_launcher;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class GridFocusTest {
    public static void main(String[] args) {
        List<AppRepository.AppEntry> previous = apps("a", "b", "c");
        check(previous, apps("b", "c"), 1, 0);
        check(previous, apps("a", "b"), 2, 1);
        check(previous, apps("a", "c"), 1, 1);
        check(previous, Collections.emptyList(), 2, -1);
        check(previous, apps("a", "c"), -1, -1);
        check(Collections.emptyList(), apps("a"), 0, 0);
    }

    private static List<AppRepository.AppEntry> apps(String... packages) {
        List<AppRepository.AppEntry> apps = new ArrayList<>();
        for (String packageName : packages) {
            apps.add(new AppRepository.AppEntry(packageName, packageName, null));
        }
        return apps;
    }

    private static void check(List<AppRepository.AppEntry> previous,
            List<AppRepository.AppEntry> current, int index, int expected) {
        int actual = GridFocus.restore(previous, current, index);
        if (actual != expected) {
            throw new AssertionError("Expected index " + expected + ", got " + actual);
        }
    }
}
