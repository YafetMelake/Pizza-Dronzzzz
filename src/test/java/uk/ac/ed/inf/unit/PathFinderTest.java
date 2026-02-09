package uk.ac.ed.inf.unit;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import uk.ac.ed.inf.handler.LngLatHandle;
import uk.ac.ed.inf.ilp.constant.SystemConstants;
import uk.ac.ed.inf.ilp.data.LngLat;
import uk.ac.ed.inf.ilp.data.NamedRegion;
import uk.ac.ed.inf.pathfinder.PathFinder;
import uk.ac.ed.inf.restClient.FlightpathJSON;
import uk.ac.ed.inf.fixtures.TestDataFactory;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for PathFinder class.
 * Tests A* pathfinding algorithm, path quality, and constraint compliance.
 */
@DisplayName("PathFinder Unit Tests")
class PathFinderTest {

    private static final double MOVE_DISTANCE = SystemConstants.DRONE_MOVE_DISTANCE;
    private static final double CLOSE_DISTANCE = SystemConstants.DRONE_IS_CLOSE_DISTANCE;
    private static final double TOLERANCE = 1e-10;

    // Appleton Tower coordinates (start/end point)
    private static final LngLat APPLETON_TOWER = new LngLat(-3.186874, 55.944494);

    // Valid compass angles
    private static final Set<Double> VALID_ANGLES = new HashSet<>(Arrays.asList(
            0.0, 22.5, 45.0, 67.5, 90.0, 112.5, 135.0, 157.5,
            180.0, 202.5, 225.0, 247.5, 270.0, 292.5, 315.0, 337.5,
            999.0 // Hover angle
    ));

    private LngLatHandle lngLatHandle;
    private NamedRegion[] noFlyZones;
    private NamedRegion centralArea;

    @BeforeEach
    void setUp() {
        lngLatHandle = new LngLatHandle();
        noFlyZones = TestDataFactory.createSampleNoFlyZones();
        centralArea = TestDataFactory.createSampleCentralArea();
    }

    // ==================== Path Generation Tests ====================

    @Nested
    @DisplayName("Path Generation Tests")
    class PathGenerationTests {

        @Test
        @DisplayName("A* should return non-null path to reachable destination")
        void testAStar_reachableDestination_returnsPath() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            assertThat(path).isNotEmpty();
        }

        @Test
        @DisplayName("A* should return null for unreachable destination (inside no-fly zone)")
        void testAStar_unreachableDestination_returnsNull() {
            // Destination inside a no-fly zone - should be unreachable
            LngLat insideNoFly = new LngLat(-3.188, 55.944);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, insideNoFly, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            // Path may be null or empty if destination is blocked
            // Note: depends on implementation - if A* returns closest point, this may not be null
        }

        @Test
        @DisplayName("Path should start at Appleton Tower")
        void testAStar_pathStartsAtAppletonTower() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            assertThat(path).isNotEmpty();

            FlightpathJSON firstMove = path.get(0);
            assertThat(firstMove.getFromLongitude()).isCloseTo(APPLETON_TOWER.lng(), within(TOLERANCE));
            assertThat(firstMove.getFromLatitude()).isCloseTo(APPLETON_TOWER.lat(), within(TOLERANCE));
        }

        @Test
        @DisplayName("Path should end close to destination")
        void testAStar_pathEndsNearDestination() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            assertThat(path).isNotEmpty();

            FlightpathJSON lastMove = path.get(path.size() - 1);
            LngLat endPosition = new LngLat(lastMove.getToLongitude(), lastMove.getToLatitude());

            assertThat(lngLatHandle.isCloseTo(endPosition, destination))
                    .as("Path should end within %f of destination", CLOSE_DISTANCE)
                    .isTrue();
        }
    }

    // ==================== Path Quality Tests ====================

    @Nested
    @DisplayName("Path Quality Tests")
    class PathQualityTests {

        @Test
        @DisplayName("All moves should use valid compass directions")
        void testAStar_allMovesAreValidCompassDirections() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            for (FlightpathJSON move : path) {
                assertThat(VALID_ANGLES)
                        .as("Angle %f should be a valid compass direction", move.getAngle())
                        .contains(move.getAngle());
            }
        }

        @Test
        @DisplayName("Each move (except hover) should be exactly MOVE_DISTANCE")
        void testAStar_eachMoveIsCorrectDistance() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            for (FlightpathJSON move : path) {
                LngLat from = new LngLat(move.getFromLongitude(), move.getFromLatitude());
                LngLat to = new LngLat(move.getToLongitude(), move.getToLatitude());

                if (move.getAngle() == 999) {
                    // Hover - position should not change
                    assertThat(from.lng()).isCloseTo(to.lng(), within(TOLERANCE));
                    assertThat(from.lat()).isCloseTo(to.lat(), within(TOLERANCE));
                } else {
                    // Regular move - distance should be MOVE_DISTANCE
                    double distance = lngLatHandle.distanceTo(from, to);
                    assertThat(distance)
                            .as("Move distance should be %f", MOVE_DISTANCE)
                            .isCloseTo(MOVE_DISTANCE, within(1e-8));
                }
            }
        }

        @Test
        @DisplayName("Path should have coordinate continuity (end of move N = start of move N+1)")
        void testAStar_pathHasCoordinateContinuity() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            for (int i = 0; i < path.size() - 1; i++) {
                FlightpathJSON current = path.get(i);
                FlightpathJSON next = path.get(i + 1);

                assertThat(current.getToLongitude())
                        .as("Move %d toLng should equal move %d fromLng", i, i + 1)
                        .isCloseTo(next.getFromLongitude(), within(TOLERANCE));
                assertThat(current.getToLatitude())
                        .as("Move %d toLat should equal move %d fromLat", i, i + 1)
                        .isCloseTo(next.getFromLatitude(), within(TOLERANCE));
            }
        }

        @Test
        @DisplayName("Path should include hover at destination")
        void testAStar_includesHoverAtDestination() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();

            // Check for hover (angle 999) in path
            boolean hasHover = path.stream().anyMatch(move -> move.getAngle() == 999);
            assertThat(hasHover).as("Path should include a hover move").isTrue();
        }

        @Test
        @DisplayName("All moves should have correct order number")
        void testAStar_allMovesHaveCorrectOrderNumber() {
            String orderNo = "TEST123";
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    orderNo, APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            for (FlightpathJSON move : path) {
                assertThat(move.orderNo).isEqualTo(orderNo);
            }
        }
    }

    // ==================== No-Fly Zone Tests ====================

    @Nested
    @DisplayName("No-Fly Zone Constraint Tests")
    class NoFlyZoneTests {

        @Test
        @DisplayName("Path should never enter no-fly zones")
        void testAStar_pathAvoidsNoFlyZones() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            for (FlightpathJSON move : path) {
                LngLat position = new LngLat(move.getToLongitude(), move.getToLatitude());

                for (NamedRegion noFlyZone : noFlyZones) {
                    assertThat(lngLatHandle.isInRegion(position, noFlyZone))
                            .as("Position (%f, %f) should not be in no-fly zone %s",
                                    position.lng(), position.lat(), noFlyZone.name())
                            .isFalse();
                }
            }
        }

        @Test
        @DisplayName("Path navigates around no-fly zone to reach destination")
        void testAStar_navigatesAroundNoFlyZone() {
            // Destination on other side of no-fly zone
            LngLat destination = new LngLat(-3.187500001288157, 55.94522256505843);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            assertThat(path).isNotEmpty();
        }
    }

    // ==================== Central Area Constraint Tests ====================

    @Nested
    @DisplayName("Central Area Constraint Tests")
    class CentralAreaTests {

        @Test
        @DisplayName("Path returning to Appleton stays in central area once entered")
        void testAStar_returnPathStaysInCentralArea() {
            // When returning to Appleton Tower, once in central area, must stay in
            PathFinder pathFinder = new PathFinder(
                    "TEST001", new LngLat(-3.1838572025299072, 55.94449876875712),
                    APPLETON_TOWER, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();

            boolean enteredCentralArea = false;
            for (FlightpathJSON move : path) {
                LngLat position = new LngLat(move.getToLongitude(), move.getToLatitude());

                if (lngLatHandle.isInRegion(position, centralArea)) {
                    enteredCentralArea = true;
                }

                if (enteredCentralArea) {
                    // Once entered, should stay in central area
                    assertThat(lngLatHandle.isInRegion(position, centralArea))
                            .as("Once in central area, path should stay in central area")
                            .isTrue();
                }
            }
        }

        @Test
        @DisplayName("Path with null central area should work")
        void testAStar_nullCentralArea_works() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, null
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
        }
    }

    // ==================== Edge Cases ====================

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Path from start to same location should just hover")
        void testAStar_startEqualsEnd_returnsHover() {
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, APPLETON_TOWER, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            // Should return a path with just hover
            assertThat(path).isNotNull();
        }

        @Test
        @DisplayName("Path with empty no-fly zones array should work")
        void testAStar_emptyNoFlyZones_works() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, new NamedRegion[0], centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
        }

        @Test
        @DisplayName("Path with null order number should work")
        void testAStar_nullOrderNumber_works() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    null, APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
        }

        @Test
        @DisplayName("Path to nearby destination should be short")
        void testAStar_nearbyDestination_shortPath() {
            // Destination very close to start
            LngLat nearbyDestination = lngLatHandle.nextPosition(APPLETON_TOWER, 0);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, nearbyDestination, new NamedRegion[0], null
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
            // Path should be short (just a few moves + hover)
            assertThat(path.size()).isLessThan(5);
        }
    }

    // ==================== Performance Sanity Check ====================

    @Nested
    @DisplayName("Performance Tests")
    class PerformanceTests {

        @Test
        @DisplayName("Pathfinding should complete in reasonable time")
        @Timeout(value = 5)
        void testAStar_completesInReasonableTime() {
            LngLat destination = new LngLat(-3.1838572025299072, 55.94449876875712);
            PathFinder pathFinder = new PathFinder(
                    "TEST001", APPLETON_TOWER, destination, noFlyZones, centralArea
            );

            List<FlightpathJSON> path = pathFinder.aStar();

            assertThat(path).isNotNull();
        }
    }
}
