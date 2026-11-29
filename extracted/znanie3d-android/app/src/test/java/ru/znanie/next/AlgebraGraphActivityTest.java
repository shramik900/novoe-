package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class AlgebraGraphActivityTest {
    @Test public void acceptsPointOnLinearFunction(){assertTrue(AlgebraGraphActivity.isOnGraph(2f,5f,2,1));}
    @Test public void rejectsPointAwayFromLinearFunction(){assertFalse(AlgebraGraphActivity.isOnGraph(2f,3f,2,1));}
    @Test public void acceptsNegativeSlopeAndIntercept(){assertTrue(AlgebraGraphActivity.isOnGraph(1f,-4f,-3,-1));}
}
