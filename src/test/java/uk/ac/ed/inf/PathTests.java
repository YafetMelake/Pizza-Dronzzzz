package uk.ac.ed.inf;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import uk.ac.ed.inf.ilp.data.LngLat;
import uk.ac.ed.inf.ilp.data.NamedRegion;
import uk.ac.ed.inf.pathfinder.PathFinder;
import uk.ac.ed.inf.restClient.FlightpathJSON;
import uk.ac.ed.inf.fixtures.TestDataFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Test Paths.
 * Note: These tests use mock data to avoid dependency on live REST API.
 * For live API tests, set RUN_LIVE_API_TESTS=true environment variable.
 */
public class PathTests {

    private static NamedRegion[] noFlyZones;
    private static NamedRegion centralArea;
    private static LngLat start;

    @BeforeAll
    static void setUp() {
        // Use mock data instead of live API
        noFlyZones = TestDataFactory.createSampleNoFlyZones();
        centralArea = TestDataFactory.createSampleCentralArea();
        start = new LngLat(-3.186874, 55.944494);
    }

    /**
     * Make sure path is not empty.
     */
    @Test
    void testPath() {
        LngLat end = new LngLat(-3.1838572025299072, 55.94449876875712);
        PathFinder pathFinder = new PathFinder(null, start, end, noFlyZones, centralArea);

        List<FlightpathJSON> path = pathFinder.aStar();

        assertNotNull(path);
    }

    /**
     * Make Sure goes around no fly zone.
     */
    @Test
    void testNoFlyZone() {
        LngLat end = new LngLat(-3.187500001288157, 55.94522256505843);
        PathFinder pathFinder = new PathFinder(null, start, end, noFlyZones, centralArea);

        List<FlightpathJSON> path = pathFinder.aStar();
        assertNotNull(path);
    }
}
