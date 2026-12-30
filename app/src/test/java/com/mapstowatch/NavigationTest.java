package com.mapstowatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class NavigationTest {
    private static NavInstruction at(String distance) {
        return NavInstruction.parse(distance, "Turn right onto MG Road");
    }

    @Test public void readsDistanceAndDirection() {
        NavInstruction step = at("200\u00A0m");
        assertEquals("→ 200 m", step.watchTitle());
        assertEquals("Turn right onto MG Road", step.watchBody());
    }

    @Test public void readsCombinedTitleAndIgnoresTripInfo() {
        NavInstruction step = NavInstruction.parse("1.2 km · Turn left", "12 min · 5 km · 10:45 ETA");
        assertEquals("← 1.2 km", step.watchTitle());
        assertEquals("Turn left", step.watchBody());
        assertEquals(1200, step.meters);
    }

    @Test public void convertsUnits() {
        assertEquals(305, at("1,000 ft").meters);
        assertEquals(805, at("0.5 mi").meters);
        assertEquals(1500, at("1,5 km").meters);
    }

    @Test public void showsNoArrowWhenDirectionIsUnknown() {
        assertEquals("50 m", NavInstruction.parse("50 m", "Wright Street").watchTitle());
    }

    @Test public void readsEveryDirection() {
        assertEquals(Direction.LEFT, NavInstruction.parse("90 m", "Turn left onto MG Road").direction());
        assertEquals(Direction.SLIGHT_RIGHT, NavInstruction.parse("90 m", "Keep right at the fork").direction());
        assertEquals(Direction.SLIGHT_LEFT, NavInstruction.parse("90 m", "Slight left").direction());
        assertEquals(Direction.U_TURN, NavInstruction.parse("90 m", "Make a U-turn").direction());
        assertEquals(Direction.ROUNDABOUT, NavInstruction.parse("90 m", "At the roundabout, turn left").direction());
        assertEquals(Direction.STRAIGHT, NavInstruction.parse("90 m", "Continue straight").direction());
        assertEquals(Direction.ARRIVE, NavInstruction.parse("90 m", "Your destination is on the right").direction());
    }

    @Test public void returnsNullWithoutInstruction() {
        assertNull(NavInstruction.parse(null, ""));
    }

    @Test public void alertsOncePerStage() {
        AlertPolicy policy = new AlertPolicy();
        assertTrue(policy.shouldSend(at("450 m")));
        assertFalse(policy.shouldSend(at("300 m")));
        assertTrue(policy.shouldSend(at("195 m")));
        assertFalse(policy.shouldSend(at("205 m")));
        assertFalse(policy.shouldSend(at("190 m")));
        assertTrue(policy.shouldSend(at("50 m")));
    }

    @Test public void alertsForNewStepWithSameWording() {
        AlertPolicy policy = new AlertPolicy();
        policy.shouldSend(at("20 m"));
        assertTrue(policy.shouldSend(at("800 m")));
        assertTrue(policy.shouldSend(at("400 m")));
    }
}
