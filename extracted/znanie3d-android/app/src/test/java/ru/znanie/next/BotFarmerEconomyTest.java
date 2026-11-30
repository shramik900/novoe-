package ru.znanie.next;

import org.junit.Test;
import static org.junit.Assert.*;

public class BotFarmerEconomyTest {
    @Test public void offlineProductionIsCappedAtEightHoursByDefault() {
        BotFarmerEconomy.State state=BotFarmerEconomy.calculate(12L*BotFarmerEconomy.HOUR_MS,8,0,1,1);
        assertEquals(8L*BotFarmerEconomy.HOUR_MS,state.elapsedMs);
        assertEquals(96,state.coins);
        assertEquals(0,state.xp);
    }
    @Test public void onlyAssignedPointsProduceResources() {
        BotFarmerEconomy.State state=BotFarmerEconomy.calculate(2L*BotFarmerEconomy.HOUR_MS,8,0,2,1);
        assertEquals(0,state.coins);
        assertEquals(40,state.xp);
        assertEquals(0,state.badges);
    }
    @Test public void speedUpgradeMultipliesProductionByTwentyPercent() {
        BotFarmerEconomy.State state=BotFarmerEconomy.calculate(BotFarmerEconomy.HOUR_MS,8,1,7,3);
        assertEquals(14,state.coins);
        assertEquals(24,state.xp);
        assertEquals(1,state.badges);
    }
    @Test public void negativeElapsedTimeDoesNotCreateResources() {
        BotFarmerEconomy.State state=BotFarmerEconomy.calculate(-BotFarmerEconomy.HOUR_MS,8,0,7,3);
        assertEquals(0,state.coins);
        assertEquals(0,state.xp);
        assertEquals(0,state.badges);
    }
}
