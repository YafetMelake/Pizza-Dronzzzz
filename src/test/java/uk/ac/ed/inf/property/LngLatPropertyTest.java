package uk.ac.ed.inf.property;

import net.jqwik.api.*;
import net.jqwik.api.constraints.*;
import uk.ac.ed.inf.handler.LngLatHandle;
import uk.ac.ed.inf.ilp.constant.SystemConstants;
import uk.ac.ed.inf.ilp.data.LngLat;

import static org.assertj.core.api.Assertions.*;

/**
 * Property-based tests for LngLatHandle using jqwik.
 * Tests mathematical properties that should hold for all valid inputs.
 */
@Label("LngLatHandle Property-Based Tests")
class LngLatPropertyTest {

    private static final double MOVE_DISTANCE = SystemConstants.DRONE_MOVE_DISTANCE;
    private static final double CLOSE_DISTANCE = SystemConstants.DRONE_IS_CLOSE_DISTANCE;
    private static final double TOLERANCE = 1e-8;

    private final LngLatHandle lngLatHandle = new LngLatHandle();

    // ==================== Distance Properties ====================

    @Property
    @Label("Distance is always non-negative")
    void distanceIsAlwaysNonNegative(
            @ForAll @DoubleRange(min = -180, max = 180) double lng1,
            @ForAll @DoubleRange(min = -90, max = 90) double lat1,
            @ForAll @DoubleRange(min = -180, max = 180) double lng2,
            @ForAll @DoubleRange(min = -90, max = 90) double lat2) {

        LngLat point1 = new LngLat(lng1, lat1);
        LngLat point2 = new LngLat(lng2, lat2);

        double distance = lngLatHandle.distanceTo(point1, point2);

        assertThat(distance).isGreaterThanOrEqualTo(0);
    }

    @Property
    @Label("Distance to self is zero")
    void distanceToSelfIsZero(
            @ForAll @DoubleRange(min = -180, max = 180) double lng,
            @ForAll @DoubleRange(min = -90, max = 90) double lat) {

        LngLat point = new LngLat(lng, lat);

        double distance = lngLatHandle.distanceTo(point, point);

        assertThat(distance).isZero();
    }

    @Property
    @Label("Distance is symmetric: d(A,B) = d(B,A)")
    void distanceIsSymmetric(
            @ForAll @DoubleRange(min = -180, max = 180) double lng1,
            @ForAll @DoubleRange(min = -90, max = 90) double lat1,
            @ForAll @DoubleRange(min = -180, max = 180) double lng2,
            @ForAll @DoubleRange(min = -90, max = 90) double lat2) {

        LngLat point1 = new LngLat(lng1, lat1);
        LngLat point2 = new LngLat(lng2, lat2);

        double distanceAB = lngLatHandle.distanceTo(point1, point2);
        double distanceBA = lngLatHandle.distanceTo(point2, point1);

        assertThat(distanceAB).isCloseTo(distanceBA, within(TOLERANCE));
    }

    @Property
    @Label("Triangle inequality: d(A,C) <= d(A,B) + d(B,C)")
    void triangleInequality(
            @ForAll @DoubleRange(min = -4, max = -3) double lng1,
            @ForAll @DoubleRange(min = 55, max = 56) double lat1,
            @ForAll @DoubleRange(min = -4, max = -3) double lng2,
            @ForAll @DoubleRange(min = 55, max = 56) double lat2,
            @ForAll @DoubleRange(min = -4, max = -3) double lng3,
            @ForAll @DoubleRange(min = 55, max = 56) double lat3) {

        LngLat a = new LngLat(lng1, lat1);
        LngLat b = new LngLat(lng2, lat2);
        LngLat c = new LngLat(lng3, lat3);

        double ab = lngLatHandle.distanceTo(a, b);
        double bc = lngLatHandle.distanceTo(b, c);
        double ac = lngLatHandle.distanceTo(a, c);

        // Triangle inequality with small tolerance for floating point errors
        assertThat(ac).isLessThanOrEqualTo(ab + bc + TOLERANCE);
    }

    // ==================== isCloseTo Properties ====================

    @Property
    @Label("isCloseTo is symmetric")
    void isCloseToIsSymmetric(
            @ForAll @DoubleRange(min = -4, max = -3) double lng1,
            @ForAll @DoubleRange(min = 55, max = 56) double lat1,
            @ForAll @DoubleRange(min = -4, max = -3) double lng2,
            @ForAll @DoubleRange(min = 55, max = 56) double lat2) {

        LngLat point1 = new LngLat(lng1, lat1);
        LngLat point2 = new LngLat(lng2, lat2);

        boolean closeAB = lngLatHandle.isCloseTo(point1, point2);
        boolean closeBA = lngLatHandle.isCloseTo(point2, point1);

        assertThat(closeAB).isEqualTo(closeBA);
    }

    @Property
    @Label("Point is always close to itself")
    void pointIsCloseToItself(
            @ForAll @DoubleRange(min = -180, max = 180) double lng,
            @ForAll @DoubleRange(min = -90, max = 90) double lat) {

        LngLat point = new LngLat(lng, lat);

        assertThat(lngLatHandle.isCloseTo(point, point)).isTrue();
    }

    @Property
    @Label("isCloseTo consistent with distanceTo")
    void isCloseToConsistentWithDistanceTo(
            @ForAll @DoubleRange(min = -4, max = -3) double lng1,
            @ForAll @DoubleRange(min = 55, max = 56) double lat1,
            @ForAll @DoubleRange(min = -4, max = -3) double lng2,
            @ForAll @DoubleRange(min = 55, max = 56) double lat2) {

        LngLat point1 = new LngLat(lng1, lat1);
        LngLat point2 = new LngLat(lng2, lat2);

        double distance = lngLatHandle.distanceTo(point1, point2);
        boolean isClose = lngLatHandle.isCloseTo(point1, point2);

        // If distance < CLOSE_DISTANCE, should be close
        if (distance < CLOSE_DISTANCE) {
            assertThat(isClose).isTrue();
        }
        // If distance >= CLOSE_DISTANCE, should not be close
        if (distance >= CLOSE_DISTANCE) {
            assertThat(isClose).isFalse();
        }
    }

    // ==================== nextPosition Properties ====================

    @Property
    @Label("Movement distance is always exactly MOVE_DISTANCE for valid angles")
    void movementDistanceIsConstant(
            @ForAll @DoubleRange(min = -4, max = -3) double startLng,
            @ForAll @DoubleRange(min = 55, max = 56) double startLat,
            @ForAll @IntRange(min = 0, max = 15) int directionIndex) {

        double angle = directionIndex * 22.5;
        LngLat start = new LngLat(startLng, startLat);
        LngLat end = lngLatHandle.nextPosition(start, angle);

        double distance = lngLatHandle.distanceTo(start, end);

        assertThat(distance).isCloseTo(MOVE_DISTANCE, within(TOLERANCE));
    }

    @Property
    @Label("Hover (angle 999) does not change position")
    void hoverDoesNotChangePosition(
            @ForAll @DoubleRange(min = -180, max = 180) double lng,
            @ForAll @DoubleRange(min = -90, max = 90) double lat) {

        LngLat start = new LngLat(lng, lat);
        LngLat result = lngLatHandle.nextPosition(start, 999);

        assertThat(result.lng()).isEqualTo(start.lng());
        assertThat(result.lat()).isEqualTo(start.lat());
    }

    @Property
    @Label("Opposite directions result in roughly opposite displacements")
    void oppositeDirectionsOppositeDisplacements(
            @ForAll @DoubleRange(min = -4, max = -3) double startLng,
            @ForAll @DoubleRange(min = 55, max = 56) double startLat,
            @ForAll @IntRange(min = 0, max = 7) int directionIndex) {

        double angle1 = directionIndex * 22.5;
        double angle2 = (directionIndex + 8) * 22.5; // Opposite direction

        LngLat start = new LngLat(startLng, startLat);
        LngLat pos1 = lngLatHandle.nextPosition(start, angle1);
        LngLat pos2 = lngLatHandle.nextPosition(start, angle2);

        // The sum of displacements should be close to zero
        double totalDeltaLng = (pos1.lng() - start.lng()) + (pos2.lng() - start.lng());
        double totalDeltaLat = (pos1.lat() - start.lat()) + (pos2.lat() - start.lat());

        assertThat(totalDeltaLng).isCloseTo(0, within(TOLERANCE));
        assertThat(totalDeltaLat).isCloseTo(0, within(TOLERANCE));
    }

    @Property
    @Label("Four 90-degree moves return to approximately start position")
    void fourRightAnglesReturnToStart(
            @ForAll @DoubleRange(min = -4, max = -3) double startLng,
            @ForAll @DoubleRange(min = 55, max = 56) double startLat) {

        LngLat current = new LngLat(startLng, startLat);

        // Move in a square: 0, 90, 180, 270 degrees
        current = lngLatHandle.nextPosition(current, 0);
        current = lngLatHandle.nextPosition(current, 90);
        current = lngLatHandle.nextPosition(current, 180);
        current = lngLatHandle.nextPosition(current, 270);

        LngLat start = new LngLat(startLng, startLat);
        double distance = lngLatHandle.distanceTo(start, current);

        // Should return to approximately the start (allowing for floating point errors)
        assertThat(distance).isLessThan(TOLERANCE * 100);
    }

    // ==================== Custom Generators ====================

    @Provide
    Arbitrary<LngLat> edinburghAreaPoints() {
        return Combinators.combine(
                Arbitraries.doubles().between(-3.2, -3.1),
                Arbitraries.doubles().between(55.9, 56.0)
        ).as(LngLat::new);
    }

    @Property
    @Label("Edinburgh area points have reasonable distances")
    void edinburghPointsHaveReasonableDistances(
            @ForAll("edinburghAreaPoints") LngLat point1,
            @ForAll("edinburghAreaPoints") LngLat point2) {

        double distance = lngLatHandle.distanceTo(point1, point2);

        // Maximum distance in Edinburgh area should be bounded
        // (roughly 0.2 degrees max in our test area)
        assertThat(distance).isLessThan(0.3);
    }

    @Provide
    Arbitrary<Double> validCompassAngles() {
        return Arbitraries.of(
                0.0, 22.5, 45.0, 67.5, 90.0, 112.5, 135.0, 157.5,
                180.0, 202.5, 225.0, 247.5, 270.0, 292.5, 315.0, 337.5
        );
    }

    @Property
    @Label("All valid compass angles produce movement")
    void allValidAnglesProduceMovement(
            @ForAll("edinburghAreaPoints") LngLat start,
            @ForAll("validCompassAngles") double angle) {

        LngLat result = lngLatHandle.nextPosition(start, angle);

        // Position should change (not hover)
        double distance = lngLatHandle.distanceTo(start, result);
        assertThat(distance).isCloseTo(MOVE_DISTANCE, within(TOLERANCE));
    }
}
