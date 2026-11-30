package ru.znanie.parent;

/** Pure navigation state shared by the parent app shell and its unit tests. */
public final class ParentTabState {
    public static final int HOME = 0;
    public static final int CHILD = 1;
    public static final int CHAT = 2;
    public static final int REPORTS = 3;
    public static final int SETTINGS = 4;
    public static final int TAB_COUNT = 5;

    private ParentTabState() { }

    public static int normalize(int tab) {
        return tab >= 0 && tab < TAB_COUNT ? tab : HOME;
    }

    /** Returns HOME when leaving a secondary tab, or -1 when Home should exit. */
    public static int nextBackTab(int currentTab) {
        return normalize(currentTab) == HOME ? -1 : HOME;
    }
}
