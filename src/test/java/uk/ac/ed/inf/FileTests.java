package uk.ac.ed.inf;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.File;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Note: These tests require the live REST API.
 * Set RUN_SYSTEM_TESTS=true environment variable to enable.
 */
@EnabledIfEnvironmentVariable(named = "RUN_SYSTEM_TESTS", matches = "true")
public class FileTests {

    public static String date;
    public static String url = "https://ilp-rest.azurewebsites.net/";

    @BeforeEach
    void setUp() {
        Random random = new Random();
        int day = random.nextInt(1, 31);

        if (day < 10) {
            date = "2023-09-" + "0" + day;
        } else {
            date = "2023-09-" + day;
        }
    }

    /**
     * Drone file name test.
     */
    @Test
    void testDroneFileName() throws Exception {
        App.main(new String[]{date, url});
        File expectedFile = new File("resultfiles/drone-" + date + ".geojson");
        assertTrue(expectedFile.exists());
    }

    /**
     * Deliveries file name test.
     */
    @Test
    void testDeliveriesFileName() throws Exception {
        App.main(new String[]{date, url});
        File expectedFile = new File("resultfiles/deliveries-" + date + ".json");
        assertTrue(expectedFile.exists());
    }

    /**
     * FlightPath file name test.
     */
    @Test
    void testFlightPathFileName() throws Exception {
        App.main(new String[]{date, url});
        File expectedFile = new File("resultfiles/flightpath-" + date + ".json");
        assertTrue(expectedFile.exists());
    }
}
