package uk.ac.ed.inf.unit;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import uk.ac.ed.inf.handler.LngLatHandle;
import uk.ac.ed.inf.ilp.constant.SystemConstants;
import uk.ac.ed.inf.ilp.data.LngLat;
import uk.ac.ed.inf.ilp.data.NamedRegion;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for LngLatHandle class.
 * Tests all 16 compass directions, distance calculations, closeness checks,
 * and region boundary testing using JUnit 5 and AssertJ.
 */
@DisplayName("LngLatHandle Unit Tests")
class LngLatHandleTest {

    private static final double MOVE_DISTANCE = SystemConstants.DRONE_MOVE_DISTANCE; // 0.00015
    private static final double CLOSE_DISTANCE = SystemConstants.DRONE_IS_CLOSE_DISTANCE; // 0.00015
    private static final double TOLERANCE = 1e-10;

    private LngLatHandle lngLatHandle;
    private LngLat origin;

    @BeforeEach
    void setUp() {
        lngLatHandle = new LngLatHandle();
        origin = new LngLat(0, 0);
    }

    // ==================== Distance Tests ====================

    @Nested
    @DisplayName("distanceTo() Tests")
    class DistanceToTests {

        @Test
        @DisplayName("Distance to same point should be zero")
        void testDistanceTo_samePoint_returnsZero() {
            LngLat point = new LngLat(55.944494, -3.186874);
            double distance = lngLatHandle.distanceTo(point, point);
            assertThat(distance).isZero();
        }

        @Test
        @DisplayName("Distance calculation should be correct for known points")
        void testDistanceTo_knownPoints_returnsCorrectDistance() {
            LngLat start = new LngLat(1.68687, 1.5777474);
            LngLat end = new LngLat(4.848484, 5.92992);
            double distance = lngLatHandle.distanceTo(start, end);
            assertThat(distance).isCloseTo(5.379331689456113, within(TOLERANCE));
        }

        @Test
        @DisplayName("Distance should be symmetric (A to B equals B to A)")
        void testDistanceTo_symmetric() {
            LngLat pointA = new LngLat(55.944, -3.186);
            LngLat pointB = new LngLat(55.945, -3.187);
            double distanceAB = lngLatHandle.distanceTo(pointA, pointB);
            double distanceBA = lngLatHandle.distanceTo(pointB, pointA);
            assertThat(distanceAB).isCloseTo(distanceBA, within(TOLERANCE));
        }

        @Test
        @DisplayName("Distance should satisfy triangle inequality")
        void testDistanceTo_triangleInequality() {
            LngLat a = new LngLat(55.944, -3.186);
            LngLat b = new LngLat(55.945, -3.187);
            LngLat c = new LngLat(55.946, -3.185);

            double ab = lngLatHandle.distanceTo(a, b);
            double bc = lngLatHandle.distanceTo(b, c);
            double ac = lngLatHandle.distanceTo(a, c);

            assertThat(ac).isLessThanOrEqualTo(ab + bc + TOLERANCE);
        }

        @Test
        @DisplayName("Distance should be non-negative")
        void testDistanceTo_nonNegative() {
            LngLat pointA = new LngLat(-55.944, 3.186);
            LngLat pointB = new LngLat(55.945, -3.187);
            double distance = lngLatHandle.distanceTo(pointA, pointB);
            assertThat(distance).isGreaterThanOrEqualTo(0);
        }
    }

    // ==================== isCloseTo Tests ====================

    @Nested
    @DisplayName("isCloseTo() Tests")
    class IsCloseToTests {

        @Test
        @DisplayName("Same point should be close to itself")
        void testIsCloseTo_samePoint_returnsTrue() {
            LngLat point = new LngLat(55.944494, -3.186874);
            assertThat(lngLatHandle.isCloseTo(point, point)).isTrue();
        }

        @Test
        @DisplayName("Very close points should be close")
        void testIsCloseTo_veryClosePoints_returnsTrue() {
            LngLat point1 = new LngLat(55.94279900000000, -3.188739883592973);
            LngLat point2 = new LngLat(55.94279906310982, -3.188739883592973);
            assertThat(lngLatHandle.isCloseTo(point1, point2)).isTrue();
        }

        @Test
        @DisplayName("Points just below threshold should be close (BVA)")
        void testIsCloseTo_justBelowThreshold_returnsTrue() {
            LngLat point1 = new LngLat(0, 0);
            // Just below the threshold (0.00015 - epsilon)
            LngLat point2 = new LngLat(0.000149, 0);
            assertThat(lngLatHandle.isCloseTo(point1, point2)).isTrue();
        }

        @Test
        @DisplayName("Points exactly at threshold should NOT be close (strict less than)")
        void testIsCloseTo_exactlyAtThreshold_returnsFalse() {
            LngLat point1 = new LngLat(0, 0);
            // Exactly at threshold
            LngLat point2 = new LngLat(CLOSE_DISTANCE, 0);
            assertThat(lngLatHandle.isCloseTo(point1, point2)).isFalse();
        }

        @Test
        @DisplayName("Points just above threshold should NOT be close (BVA)")
        void testIsCloseTo_justAboveThreshold_returnsFalse() {
            LngLat point1 = new LngLat(0, 0);
            LngLat point2 = new LngLat(0.00016, 0);
            assertThat(lngLatHandle.isCloseTo(point1, point2)).isFalse();
        }

        @Test
        @DisplayName("isCloseTo should be symmetric")
        void testIsCloseTo_symmetric() {
            LngLat point1 = new LngLat(55.944, -3.186);
            LngLat point2 = new LngLat(55.94401, -3.18601);
            assertThat(lngLatHandle.isCloseTo(point1, point2))
                    .isEqualTo(lngLatHandle.isCloseTo(point2, point1));
        }
    }

    // ==================== nextPosition Tests (All 16 Compass Directions) ====================

    @Nested
    @DisplayName("nextPosition() Tests - All 16 Compass Directions")
    class NextPositionTests {

        /**
         * Tests all 16 compass directions.
         * Each direction is 22.5 degrees apart.
         * Movement formula: newLng = startLng + MOVE_DISTANCE * cos(angle)
         *                   newLat = startLat + MOVE_DISTANCE * sin(angle)
         */
        @ParameterizedTest(name = "Direction {0}° ({1}): delta Lng = {2}, delta Lat = {3}")
        @CsvSource({
                "0,     E,      0.00015,      0.0",
                "22.5,  ENE,    0.00013858,   0.00005740",
                "45,    NE,     0.00010607,   0.00010607",
                "67.5,  NNE,    0.00005740,   0.00013858",
                "90,    N,      0.0,          0.00015",
                "112.5, NNW,   -0.00005740,   0.00013858",
                "135,   NW,    -0.00010607,   0.00010607",
                "157.5, WNW,   -0.00013858,   0.00005740",
                "180,   W,     -0.00015,      0.0",
                "202.5, WSW,   -0.00013858,  -0.00005740",
                "225,   SW,    -0.00010607,  -0.00010607",
                "247.5, SSW,   -0.00005740,  -0.00013858",
                "270,   S,      0.0,         -0.00015",
                "292.5, SSE,    0.00005740,  -0.00013858",
                "315,   SE,     0.00010607,  -0.00010607",
                "337.5, ESE,    0.00013858,  -0.00005740"
        })
        void testNextPosition_allCompassDirections(double angle, String direction,
                                                    double expectedDeltaLng, double expectedDeltaLat) {
            LngLat start = new LngLat(0, 0);
            LngLat result = lngLatHandle.nextPosition(start, angle);

            // Verify the movement matches expected deltas
            assertThat(result.lng()).as("Longitude delta for %s", direction)
                    .isCloseTo(expectedDeltaLng, within(1e-7));
            assertThat(result.lat()).as("Latitude delta for %s", direction)
                    .isCloseTo(expectedDeltaLat, within(1e-7));

            // Verify the movement distance is exactly MOVE_DISTANCE
            double actualDistance = lngLatHandle.distanceTo(start, result);
            assertThat(actualDistance).as("Move distance for %s", direction)
                    .isCloseTo(MOVE_DISTANCE, within(1e-10));
        }

        @Test
        @DisplayName("Hover angle (999) should not change position")
        void testNextPosition_hoverAngle999_returnsSamePosition() {
            LngLat start = new LngLat(55.944494, -3.186874);
            LngLat result = lngLatHandle.nextPosition(start, 999);

            assertThat(result.lng()).isEqualTo(start.lng());
            assertThat(result.lat()).isEqualTo(start.lat());
        }

        @Test
        @DisplayName("Movement from Appleton Tower at 90 degrees")
        void testNextPosition_fromAppletonTower_at90degrees() {
            LngLat start = new LngLat(55.94279906310982, -3.188739883592973);
            LngLat result = lngLatHandle.nextPosition(start, 90);

            // Longitude stays same, latitude increases by MOVE_DISTANCE
            assertThat(result.lng()).isCloseTo(start.lng(), within(TOLERANCE));
            assertThat(result.lat()).isCloseTo(start.lat() + MOVE_DISTANCE, within(TOLERANCE));
        }

        @ParameterizedTest(name = "Invalid angle {0} should return same position")
        @ValueSource(doubles = {11.25, 33.75, 100, 200.5, 500})
        void testNextPosition_invalidAngles_returnsSamePosition(double angle) {
            LngLat start = new LngLat(55.944494, -3.186874);
            LngLat result = lngLatHandle.nextPosition(start, angle);

            // Invalid angles (those where angle % 22.5 != 0 and angle != 999) should return same position
            // Note: 360 and -45 are VALID because 360 % 22.5 = 0 and -45 % 22.5 = 0
            assertThat(result.lng()).isEqualTo(start.lng());
            assertThat(result.lat()).isEqualTo(start.lat());
        }

        @ParameterizedTest(name = "Angle {0} is valid (multiple of 22.5) and should move")
        @ValueSource(doubles = {360, -45, -90, 720})
        void testNextPosition_validMultiplesOf22_5_shouldMove(double angle) {
            LngLat start = new LngLat(55.944494, -3.186874);
            LngLat result = lngLatHandle.nextPosition(start, angle);

            // These angles satisfy angle % 22.5 == 0, so they ARE valid and should move
            double distance = lngLatHandle.distanceTo(start, result);
            assertThat(distance).isCloseTo(MOVE_DISTANCE, within(1e-10));
        }

        @Test
        @DisplayName("Consecutive moves maintain distance consistency")
        void testNextPosition_consecutiveMoves_maintainDistance() {
            LngLat current = new LngLat(55.944494, -3.186874);

            // Make several moves in different directions
            double[] angles = {0, 45, 90, 135, 180};
            for (double angle : angles) {
                LngLat next = lngLatHandle.nextPosition(current, angle);
                double distance = lngLatHandle.distanceTo(current, next);
                assertThat(distance).isCloseTo(MOVE_DISTANCE, within(TOLERANCE));
                current = next;
            }
        }
    }

    // ==================== isInRegion Tests ====================

    @Nested
    @DisplayName("isInRegion() Tests")
    class IsInRegionTests {

        private NamedRegion rectangle;
        private LngLat[] rectangleVertices;

        @BeforeEach
        void setUpRegion() {
            // Create a rectangle region for testing
            rectangleVertices = new LngLat[]{
                    new LngLat(55.943067559235686, -3.1893342007830086),
                    new LngLat(55.94219537835775, -3.1893342007830086),
                    new LngLat(55.94219537835775, -3.1853658189387204),
                    new LngLat(55.943067559235686, -3.1853658189387204)
            };
            rectangle = new NamedRegion("test", rectangleVertices);
        }

        @Test
        @DisplayName("Point inside region should return true")
        void testIsInRegion_pointInside_returnsTrue() {
            LngLat inside = new LngLat(55.94262561135076, -3.187409601839363);
            assertThat(lngLatHandle.isInRegion(inside, rectangle)).isTrue();
        }

        @Test
        @DisplayName("Point outside region should return false")
        void testIsInRegion_pointOutside_returnsFalse() {
            LngLat outside = new LngLat(55.950, -3.180);
            assertThat(lngLatHandle.isInRegion(outside, rectangle)).isFalse();
        }

        @Test
        @DisplayName("Point on right edge should be inside (BVA)")
        void testIsInRegion_pointOnRightEdge_returnsTrue() {
            LngLat onRightEdge = new LngLat(55.94262561135076, -3.1893342007830086);
            assertThat(lngLatHandle.isInRegion(onRightEdge, rectangle)).isTrue();
        }

        @Test
        @DisplayName("Point on left edge should be inside (BVA)")
        void testIsInRegion_pointOnLeftEdge_returnsTrue() {
            LngLat onLeftEdge = new LngLat(55.94262561135076, -3.1853658189387204);
            assertThat(lngLatHandle.isInRegion(onLeftEdge, rectangle)).isTrue();
        }

        @Test
        @DisplayName("Point on upper edge should be inside (BVA)")
        void testIsInRegion_pointOnUpperEdge_returnsTrue() {
            LngLat onUpperEdge = new LngLat(55.943067559235686, -3.187409601839363);
            assertThat(lngLatHandle.isInRegion(onUpperEdge, rectangle)).isTrue();
        }

        @Test
        @DisplayName("Point on bottom edge should be inside (BVA)")
        void testIsInRegion_pointOnBottomEdge_returnsTrue() {
            LngLat onBottomEdge = new LngLat(55.94219537835775, -3.187409601839363);
            assertThat(lngLatHandle.isInRegion(onBottomEdge, rectangle)).isTrue();
        }

        @Test
        @DisplayName("Point on vertex should be inside (BVA)")
        void testIsInRegion_pointOnVertex_returnsTrue() {
            LngLat onVertex = new LngLat(55.943067559235686, -3.1893342007830086);
            assertThat(lngLatHandle.isInRegion(onVertex, rectangle)).isTrue();
        }

        @Test
        @DisplayName("Point just outside boundary should return false (BVA)")
        void testIsInRegion_pointJustOutside_returnsFalse() {
            // Just outside the top boundary
            LngLat justOutside = new LngLat(55.943067559235686 + 0.0001, -3.187409601839363);
            assertThat(lngLatHandle.isInRegion(justOutside, rectangle)).isFalse();
        }
    }

    // ==================== Edge Cases ====================

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Distance from origin to origin is zero")
        void testDistanceTo_origin_returnsZero() {
            double distance = lngLatHandle.distanceTo(origin, origin);
            assertThat(distance).isZero();
        }

        @Test
        @DisplayName("Distance works with negative coordinates")
        void testDistanceTo_negativeCoordinates_works() {
            LngLat negative1 = new LngLat(-55.944, -3.186);
            LngLat negative2 = new LngLat(-55.945, -3.187);
            double distance = lngLatHandle.distanceTo(negative1, negative2);
            assertThat(distance).isGreaterThan(0);
        }

        @Test
        @DisplayName("nextPosition handles coordinates near boundary values")
        void testNextPosition_nearBoundary_works() {
            // Test near the edge of coordinate system
            LngLat nearBoundary = new LngLat(179.9999, 89.9999);
            LngLat result = lngLatHandle.nextPosition(nearBoundary, 0);
            assertThat(result).isNotNull();
        }
    }
}
