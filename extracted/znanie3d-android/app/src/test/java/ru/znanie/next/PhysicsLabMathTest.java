package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class PhysicsLabMathTest {
    @Test public void longerPendulumHasLongerPeriod() {
        assertTrue(PhysicsLabMath.pendulumPeriodSeconds(100)>PhysicsLabMath.pendulumPeriodSeconds(25));
    }
    @Test public void pendulumPeriodMatchesFormula() {
        assertEquals(2.006,PhysicsLabMath.pendulumPeriodSeconds(100),0.002);
    }
    @Test public void openCircuitHasNoCurrent() {
        assertEquals(0.0,PhysicsLabMath.circuitCurrentAmps(12,false,10),0.0001);
    }
    @Test public void closedCircuitUsesOhmsLaw() {
        assertEquals(1.2,PhysicsLabMath.circuitCurrentAmps(12,true,10),0.0001);
    }
    @Test public void inclineForceIncreasesWithAngle() {
        assertTrue(PhysicsLabMath.inclineForceNewtons(2,45)>PhysicsLabMath.inclineForceNewtons(2,20));
    }
    @Test public void experimentConditionsAreCheckedPerMode() {
        assertTrue(PhysicsLabMath.experimentPassed(0,75,false));
        assertFalse(PhysicsLabMath.experimentPassed(1,8,false));
        assertTrue(PhysicsLabMath.experimentPassed(1,8,true));
        assertTrue(PhysicsLabMath.experimentPassed(2,40,false));
        assertFalse(PhysicsLabMath.experimentPassed(2,60,false));
    }
}