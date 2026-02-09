package uk.ac.ed.inf.system;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.File;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

/**
 * Performance tests for the PizzaDronz system.
 * Tests that the system meets timing requirements.
 *
 * NOTE: Set environment variable RUN_SYSTEM_TESTS=true to enable.
 */
@DisplayName("Performance System Tests")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "RUN_SYSTEM_TESTS", matches = "true")
class PerformanceIT {

    private static final String BASE_URL = "https://ilp-rest.azurewebsites.net";
    private static final String RESULT_DIR = "resultfiles";

    @BeforeEach
    void cleanUp() {
        // Clean up result files before each test
        String[] dates = {"2023-09-01", "2023-09-02", "2023-09-03", "2023-09-04", "2023-09-05"};
        for (String date : dates) {
            new File(RESULT_DIR + "/deliveries-" + date + ".json").delete();
            new File(RESULT_DIR + "/flightpath-" + date + ".json").delete();
            new File(RESULT_DIR + "/drone-" + date + ".geojson").delete();
        }
    }

    @RepeatedTest(value = 3, name = "Run {currentRepetition} of {totalRepetitions}")
    @DisplayName("Full delivery run should complete within 60 seconds")
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void testFullRun_completesWithin60Seconds() throws Exception {
        String date = "2023-09-01";

        long startTime = System.currentTimeMillis();
        uk.ac.ed.inf.App.main(new String[]{date, BASE_URL});
        long endTime = System.currentTimeMillis();

        long duration = endTime - startTime;

        assertThat(duration)
                .as("Execution should complete within 60 seconds")
                .isLessThan(60000);

        // Verify output files were created
        assertThat(new File(RESULT_DIR + "/deliveries-" + date + ".json")).exists();
        assertThat(new File(RESULT_DIR + "/flightpath-" + date + ".json")).exists();
        assertThat(new File(RESULT_DIR + "/drone-" + date + ".geojson")).exists();
    }

    @Test
    @DisplayName("Multiple dates should process successfully")
    @Timeout(value = 300, unit = TimeUnit.SECONDS)
    void testMultipleDates_allComplete() throws Exception {
        String[] dates = {"2023-09-01", "2023-09-02", "2023-09-03"};

        for (String date : dates) {
            long startTime = System.currentTimeMillis();
            uk.ac.ed.inf.App.main(new String[]{date, BASE_URL});
            long endTime = System.currentTimeMillis();

            assertThat(endTime - startTime)
                    .as("Date %s should complete within 60 seconds", date)
                    .isLessThan(60000);

            assertThat(new File(RESULT_DIR + "/deliveries-" + date + ".json"))
                    .as("Deliveries file for %s should exist", date)
                    .exists();
        }
    }

    @Test
    @DisplayName("Memory usage should be reasonable")
    void testMemoryUsage_reasonable() throws Exception {
        String date = "2023-09-01";

        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        long memoryBefore = runtime.totalMemory() - runtime.freeMemory();

        uk.ac.ed.inf.App.main(new String[]{date, BASE_URL});

        runtime.gc();
        long memoryAfter = runtime.totalMemory() - runtime.freeMemory();

        long memoryUsed = memoryAfter - memoryBefore;

        // Memory usage should not exceed 500MB
        assertThat(memoryUsed)
                .as("Memory usage should be under 500MB")
                .isLessThan(500 * 1024 * 1024);
    }
}
