package ru.znanie.parent;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ParentTabStateTest {
    @Test public void keepsAllFiveValidTabs() {
        for (int tab = 0; tab < 5; tab++) {
            assertEquals(tab, ParentTabState.normalize(tab));
        }
    }

    @Test public void invalidTabsReturnHome() {
        assertEquals(0, ParentTabState.normalize(-1));
        assertEquals(0, ParentTabState.normalize(5));
        assertEquals(0, ParentTabState.normalize(Integer.MAX_VALUE));
    }

    @Test public void backFromSecondaryTabReturnsHome() {
        for (int tab = 1; tab < 5; tab++) {
            assertEquals(0, ParentTabState.nextBackTab(tab));
        }
    }

    @Test public void backFromHomeRequestsExit() {
        assertEquals(-1, ParentTabState.nextBackTab(0));
    }
}
