package com.mapstowatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Set;
import org.junit.Test;

public class NavigationTest {
    private static final Set<Integer> ALL_ALERTS = Set.of(1000, 500, 200, 50);

    private static NavInstruction parse(String title, String text) {
        return NavInstruction.parse(title, text, Direction.UNKNOWN);
    }

    private static NavInstruction at(String distance) {
        return parse(distance, "Turn right onto MG Road");
    }

    @Test public void readsDistanceAndDirection() {
        NavInstruction step = at("200\u00A0m");
        assertEquals("→ 200 m", step.watchTitle());
        assertEquals("Turn right onto MG Road", step.watchBody());
    }

    @Test public void readsCombinedTitleAndIgnoresTripInfo() {
        NavInstruction step = parse("1.2 km · Turn left", "12 min · 5 km · 10:45 ETA");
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
        assertEquals("50 m", parse("50 m", "Wright Street").watchTitle());
    }

    @Test public void readsEveryDirection() {
        assertEquals(Direction.LEFT, parse("90 m", "Turn left onto MG Road").direction());
        assertEquals(Direction.SLIGHT_RIGHT, parse("90 m", "Keep right at the fork").direction());
        assertEquals(Direction.SLIGHT_LEFT, parse("90 m", "Slight left").direction());
        assertEquals(Direction.U_TURN, parse("90 m", "Make a U-turn").direction());
        assertEquals(Direction.ROUNDABOUT, parse("90 m", "At the roundabout, turn left").direction());
        assertEquals(Direction.STRAIGHT, parse("90 m", "Continue straight").direction());
        assertEquals(Direction.ARRIVE, parse("90 m", "Your destination is on the right").direction());
    }

    @Test public void returnsNullWithoutInstruction() {
        assertNull(parse(null, ""));
    }

    @Test public void alertsOncePerStage() {
        AlertPolicy policy = new AlertPolicy();
        assertTrue(policy.shouldSend(at("450 m"), ALL_ALERTS));
        assertFalse(policy.shouldSend(at("300 m"), ALL_ALERTS));
        assertTrue(policy.shouldSend(at("195 m"), ALL_ALERTS));
        assertFalse(policy.shouldSend(at("205 m"), ALL_ALERTS));
        assertFalse(policy.shouldSend(at("190 m"), ALL_ALERTS));
        assertTrue(policy.shouldSend(at("50 m"), ALL_ALERTS));
    }

    @Test public void alertsForNewStepWithSameWording() {
        AlertPolicy policy = new AlertPolicy();
        policy.shouldSend(at("20 m"), ALL_ALERTS);
        assertTrue(policy.shouldSend(at("800 m"), ALL_ALERTS));
        assertTrue(policy.shouldSend(at("400 m"), ALL_ALERTS));
    }

    @Test public void picksTheFirstOfTwoTurns() {
        assertEquals(Direction.RIGHT, parse("90 m", "Turn right, then turn left").direction());
        assertEquals(Direction.LEFT, parse("90 m", "Turn left, then keep right").direction());
        assertEquals(Direction.STRAIGHT, parse("90 m", "Continue straight, then turn left").direction());
        assertEquals(Direction.RIGHT, parse("90 m", "Turn right onto Head Post Office Rd").direction());
    }

    private static void assertFace(int number, int code, Direction direction, int meters) {
        FaceValue value = FaceValue.of(direction, meters);
        assertEquals(number, value.number);
        assertEquals(code, value.code);
    }

    @Test public void showsKilometresFromOneKilometre() {
        assertFace(19, Direction.RIGHT.farCode, Direction.RIGHT, 1900);
        assertFace(10, Direction.RIGHT.farCode, Direction.RIGHT, 1000);
        assertFace(999, Direction.RIGHT.aheadCode, Direction.RIGHT, 999);
        assertFace(99, Direction.RIGHT.farCode, Direction.RIGHT, 25000);
    }

    @Test public void bendsTheLaneOnlyWhenTheTurnIsClose() {
        assertFace(301, Direction.LEFT.aheadCode, Direction.LEFT, 301);
        assertFace(300, Direction.LEFT.closeCode, Direction.LEFT, 300);
        assertFace(0, Direction.LEFT.closeCode, Direction.LEFT, 0);
    }

    @Test public void hidesTheNumberWhenHeadingOffWithoutADistance() {
        assertFace(0, FaceValue.NO_DISTANCE_CODE, Direction.STRAIGHT, NavInstruction.UNKNOWN_DISTANCE);
    }

    @Test public void usesThePictureWhenTheTextIsOnlyARoadName() {
        NavInstruction step = NavInstruction.parse("1.2 km", "Head Post Office Rd", Direction.LEFT);
        assertEquals(Direction.LEFT, step.direction());
        assertEquals("← 1.2 km", step.watchTitle());
        assertEquals("Head Post Office Rd", step.watchBody());
        assertFace(12, Direction.LEFT.farCode, step.direction(), step.meters);
    }

    private static final String RIGHT_TURN = "000000000000000000000000000000000000000000000c0000001e0000001f00"
            + "00000f80000007c0000003e001fffff007fffff80ffffff80f8001f01e0003e0"
            + "1c0007c01c000f801c001f001c001e001c0008001c0000001c0000001c000000"
            + "1c0000001c0000001c0000001c00000000000000000000000000000000000000";

    @Test public void recognisesATurnPictureWithSmallDifferences() {
        int[] rows = TurnPictures.fromHex(RIGHT_TURN);
        rows[0] ^= 0xFFFF;
        assertEquals(Direction.RIGHT, TurnPictures.match(rows));
    }

    @Test public void doesNotGuessFromAnUnfamiliarPicture() {
        assertEquals(Direction.UNKNOWN, TurnPictures.match(new int[TurnPictures.SIZE]));
        int[] solid = new int[TurnPictures.SIZE];
        java.util.Arrays.fill(solid, -1);
        assertEquals(Direction.UNKNOWN, TurnPictures.match(solid));
    }

    private static void assertSpoken(String expected, String distance, String text, Direction pictured) {
        assertEquals(expected, SpokenStep.of(NavInstruction.parse(distance, text, pictured)));
    }

    @Test public void speaksTheInstructionWhenItNamesTheTurn() {
        assertSpoken("In 200 metres, Turn right onto MG Road", "195 m", "Turn right onto MG Road", Direction.UNKNOWN);
        assertSpoken("In 200 metres, Turn right onto MG Road", "195 m", "Turn right onto MG Road", Direction.RIGHT);
    }

    @Test public void speaksTheTurnFromThePictureWithARoadName() {
        assertSpoken("In 2.8 kilometres, keep left onto Rajiv Gandhi IT Expy", "2.8 km", "Rajiv Gandhi IT Expy", Direction.SLIGHT_LEFT);
        assertSpoken("In 1 kilometre, turn left toward Adyar", "980 m", "toward Adyar", Direction.LEFT);
        assertSpoken("In 50 metres, turn left onto Head Post Office Rd", "50 m", "Head Post Office Rd", Direction.LEFT);
    }

    @Test public void leavesOutTheDistanceWhenTheTurnIsNow() {
        assertSpoken("turn left onto SEZ Ave", "0 m", "SEZ Ave", Direction.LEFT);
        assertSpoken("continue straight on SEZ Ave", null, "SEZ Ave", Direction.STRAIGHT);
    }
}
