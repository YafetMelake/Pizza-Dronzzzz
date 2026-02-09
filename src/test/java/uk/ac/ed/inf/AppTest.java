package uk.ac.ed.inf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit test for simple App.
 * Note: Tests that require the live REST API are disabled by default.
 * To run them, set environment variable RUN_LIVE_API_TESTS=true
 */
public class AppTest {

    /**
     * Basic placeholder test to verify test framework is working.
     */
    @Test
    void testApp() {
        assertTrue(true);
    }

    /**
     * Check its under 60 seconds.
     * This test requires the live REST API, so it's disabled by default.
     * Set RUN_LIVE_API_TESTS=true to enable it.
     *
     * @throws IOException In case of IO errors.
     */
    @Test
    @EnabledIfEnvironmentVariable(named = "RUN_LIVE_API_TESTS", matches = "true")
    void testTime() throws IOException {
        long startTime = System.nanoTime();
        App.main(new String[] { "2023-11-01", "https://ilp-rest.azurewebsites.net/" });

        long endTime = System.nanoTime();

        long duration = (endTime - startTime) / 1000000;

        assertTrue(duration < 60000);
    }
}
