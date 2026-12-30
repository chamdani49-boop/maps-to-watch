package com.mapstowatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Set;
import org.junit.Test;

public class TripTest {
    private static final double EXACT = 1e-9;

    private static NavInstruction step(String title, String text) {
        return NavInstruction.parse(title, text, Direction.UNKNOWN);
    }

    private static TripInfo left(String distance) {
        return TripInfo.parse("13 min · " + distance + " · 11:55 PM ETA");
    }

    @Test
    public void readsArrivalDurationAndDistance() {
        TripInfo trip = TripInfo.parse("13 min · 4.6 km · 11:55 PM ETA");
        assertEquals("11:55", trip.arrival);
        assertEquals("13 min", trip.duration);
        assertEquals("4.6 km", trip.distanceLeft);
        assertEquals(4600, trip.metersLeft);
        assertEquals("⚑ Arrive 11:55", trip.watchTitle());
        assertEquals("4.6 km, 13 min left", trip.watchBody());
    }

    @Test
    public void readsHoursMetresAndSpecialSpaces() {
        TripInfo trip = TripInfo.parse("1\u00A0hr 5\u00A0min · 850\u202Fm · 07:05 ETA");
        assertEquals("1 hr 5 min", trip.duration);
        assertEquals(850, trip.metersLeft);
        assertEquals("07:05", trip.arrival);
    }

    @Test
    public void usesTheFirstLineWithTripInfo() {
        TripInfo trip = TripInfo.parse(null, "Turn right onto Hill Road", "9 min · 2.1 km · 8:04 am");
        assertEquals("8:04", trip.arrival);
        assertEquals(2100, trip.metersLeft);
    }

    @Test
    public void leavesMissingPartsEmpty() {
        TripInfo nothing = TripInfo.parse("200 m", null);
        assertEquals("", nothing.arrival);
        assertEquals(TripInfo.UNKNOWN_DISTANCE, nothing.metersLeft);
        TripInfo timeOnly = TripInfo.parse("Arrive 10:20");
        assertEquals("10:20", timeOnly.arrival);
        assertEquals("On the way", timeOnly.watchBody());
    }

    @Test
    public void sendsEachArrivalCardOnce() {
        ArrivalPolicy policy = new ArrivalPolicy();
        assertTrue(policy.shouldSend(left("12 km")));
        assertFalse(policy.shouldSend(left("8 km")));
        assertTrue(policy.shouldSend(left("5 km")));
        assertFalse(policy.shouldSend(left("5.2 km")));
        assertTrue(policy.shouldSend(left("950 m")));
        assertFalse(policy.shouldSend(left("100 m")));
        policy.reset();
        assertTrue(policy.shouldSend(left("3 km")));
    }

    @Test
    public void sendsNoArrivalCardWithoutADistance() {
        assertFalse(new ArrivalPolicy().shouldSend(TripInfo.parse("10:20 ETA")));
    }

    @Test
    public void buzzesOnlyAtTheChosenDistances() {
        AlertPolicy policy = new AlertPolicy();
        Set<Integer> only200 = Set.of(200);
        assertTrue(policy.shouldSend(step("900 m", "Turn left"), only200));
        assertFalse(policy.shouldSend(step("480 m", "Turn left"), only200));
        assertTrue(policy.shouldSend(step("190 m", "Turn left"), only200));
        assertFalse(policy.shouldSend(step("40 m", "Turn left"), only200));
    }

    @Test
    public void stillAnnouncesANewTurnWithEveryDistanceOff() {
        AlertPolicy policy = new AlertPolicy();
        assertTrue(policy.shouldSend(step("900 m", "Turn left"), Set.of()));
        assertFalse(policy.shouldSend(step("40 m", "Turn left"), Set.of()));
        assertTrue(policy.shouldSend(step("700 m", "Turn right"), Set.of()));
    }

    @Test
    public void showsOnlyTheRoadWhenTheTurnIsDrawn() {
        assertEquals("Lake View Road", step("200 m", "Turn right onto Lake View Road").road());
        assertEquals("Hill Road", step("200 m", "Hill Road").road());
        assertEquals("Head north", step("Head north", "").road());
    }

    @Test
    public void tracksTheStepAndTheTrip() {
        RideState ride = new RideState();
        assertNull(ride.now());
        ride.update(step("800 m", "Hill Road"), left("4 km"));
        ride.update(step("200 m", "Hill Road"), left("3 km"));
        assertEquals(0.75, ride.now().closeness(), EXACT);
        assertEquals(0.25, ride.now().progress(), EXACT);
        ride.update(step("500 m", "Lake Road"), left("2.8 km"));
        assertEquals("Hill Road", ride.now().passedRoad());
        assertEquals(0, ride.now().closeness(), EXACT);
        ride.clear();
        assertNull(ride.now());
    }

    @Test
    public void showsNoProgressWhenMapsGivesNoDistance() {
        RideState ride = new RideState();
        ride.update(step("Head north", ""), TripInfo.parse(""));
        assertEquals(0, ride.now().closeness(), EXACT);
        assertEquals(0, ride.now().progress(), EXACT);
    }
}
