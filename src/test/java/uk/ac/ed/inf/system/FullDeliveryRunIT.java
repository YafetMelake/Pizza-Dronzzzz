package uk.ac.ed.inf.system;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

/**
 * System-level integration tests for the complete PizzaDronz delivery run.
 * Tests the full end-to-end workflow including output file generation and validation.
 *
 * NOTE: Set environment variable RUN_SYSTEM_TESTS=true to enable.
 */
@DisplayName("Full Delivery Run System Tests")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
@EnabledIfEnvironmentVariable(named = "RUN_SYSTEM_TESTS", matches = "true")
class FullDeliveryRunIT {

    private static final String TEST_DATE = "2023-09-01";
    private static final String BASE_URL = "https://ilp-rest.azurewebsites.net";
    private static final String RESULT_DIR = "resultfiles";

    private static final Set<Double> VALID_ANGLES = new HashSet<>();

    static {
        for (int i = 0; i < 16; i++) {
            VALID_ANGLES.add(i * 22.5);
        }
        VALID_ANGLES.add(999.0); // Hover
    }

    private ObjectMapper objectMapper;
    private JsonSchemaFactory schemaFactory;

    @BeforeAll
    void setUp() {
        objectMapper = new ObjectMapper();
        schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);

        // Clean up any existing result files
        new File(RESULT_DIR + "/deliveries-" + TEST_DATE + ".json").delete();
        new File(RESULT_DIR + "/flightpath-" + TEST_DATE + ".json").delete();
        new File(RESULT_DIR + "/drone-" + TEST_DATE + ".geojson").delete();
    }

    @Test
    @DisplayName("Full delivery run completes within 60 seconds")
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void testFullRun_completesWithinTimeLimit() throws Exception {
        // Run the application
        uk.ac.ed.inf.App.main(new String[]{TEST_DATE, BASE_URL});

        // Verify output files exist
        assertThat(new File(RESULT_DIR + "/deliveries-" + TEST_DATE + ".json")).exists();
        assertThat(new File(RESULT_DIR + "/flightpath-" + TEST_DATE + ".json")).exists();
        assertThat(new File(RESULT_DIR + "/drone-" + TEST_DATE + ".geojson")).exists();
    }

    // ==================== Output File Existence Tests ====================

    @Nested
    @DisplayName("Output File Existence Tests")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class OutputFileExistenceTests {

        @BeforeAll
        void runApp() throws Exception {
            uk.ac.ed.inf.App.main(new String[]{TEST_DATE, BASE_URL});
        }

        @Test
        @Order(1)
        @DisplayName("Deliveries JSON file should exist")
        void testDeliveriesFileExists() {
            File deliveriesFile = new File(RESULT_DIR + "/deliveries-" + TEST_DATE + ".json");
            assertThat(deliveriesFile)
                    .exists()
                    .isFile()
                    .canRead();
        }

        @Test
        @Order(2)
        @DisplayName("Flightpath JSON file should exist")
        void testFlightpathFileExists() {
            File flightpathFile = new File(RESULT_DIR + "/flightpath-" + TEST_DATE + ".json");
            assertThat(flightpathFile)
                    .exists()
                    .isFile()
                    .canRead();
        }

        @Test
        @Order(3)
        @DisplayName("Drone GeoJSON file should exist")
        void testDroneFileExists() {
            File droneFile = new File(RESULT_DIR + "/drone-" + TEST_DATE + ".geojson");
            assertThat(droneFile)
                    .exists()
                    .isFile()
                    .canRead();
        }
    }

    // ==================== JSON Schema Validation Tests ====================

    @Nested
    @DisplayName("JSON Schema Validation Tests")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class JsonSchemaValidationTests {

        @BeforeAll
        void runApp() throws Exception {
            uk.ac.ed.inf.App.main(new String[]{TEST_DATE, BASE_URL});
        }

        @Test
        @Order(1)
        @DisplayName("Deliveries JSON should match schema")
        void testDeliveriesJsonSchema() throws Exception {
            JsonSchema schema = schemaFactory.getSchema(
                    getClass().getResourceAsStream("/schemas/deliveries-schema.json"));
            JsonNode deliveries = objectMapper.readTree(
                    new File(RESULT_DIR + "/deliveries-" + TEST_DATE + ".json"));

            Set<ValidationMessage> errors = schema.validate(deliveries);

            assertThat(errors)
                    .as("Deliveries JSON should validate against schema")
                    .isEmpty();
        }

        @Test
        @Order(2)
        @DisplayName("Flightpath JSON should match schema")
        void testFlightpathJsonSchema() throws Exception {
            JsonSchema schema = schemaFactory.getSchema(
                    getClass().getResourceAsStream("/schemas/flightpath-schema.json"));
            JsonNode flightpath = objectMapper.readTree(
                    new File(RESULT_DIR + "/flightpath-" + TEST_DATE + ".json"));

            Set<ValidationMessage> errors = schema.validate(flightpath);

            assertThat(errors)
                    .as("Flightpath JSON should validate against schema")
                    .isEmpty();
        }

        @Test
        @Order(3)
        @DisplayName("Drone GeoJSON should match schema")
        void testDroneGeoJsonSchema() throws Exception {
            JsonSchema schema = schemaFactory.getSchema(
                    getClass().getResourceAsStream("/schemas/drone-schema.json"));
            JsonNode drone = objectMapper.readTree(
                    new File(RESULT_DIR + "/drone-" + TEST_DATE + ".geojson"));

            Set<ValidationMessage> errors = schema.validate(drone);

            assertThat(errors)
                    .as("Drone GeoJSON should validate against schema")
                    .isEmpty();
        }
    }

    // ==================== Flightpath Content Validation Tests ====================

    @Nested
    @DisplayName("Flightpath Content Validation Tests")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class FlightpathContentTests {

        private JsonNode flightpath;

        @BeforeAll
        void loadFlightpath() throws Exception {
            uk.ac.ed.inf.App.main(new String[]{TEST_DATE, BASE_URL});
            flightpath = objectMapper.readTree(
                    new File(RESULT_DIR + "/flightpath-" + TEST_DATE + ".json"));
        }

        @Test
        @Order(1)
        @DisplayName("All angles should be valid compass directions")
        void testAllAnglesValid() {
            for (JsonNode move : flightpath) {
                double angle = move.get("angle").asDouble();
                assertThat(VALID_ANGLES)
                        .as("Angle %f should be valid", angle)
                        .contains(angle);
            }
        }

        @Test
        @Order(2)
        @DisplayName("Flightpath should have coordinate continuity")
        void testCoordinateContinuity() {
            for (int i = 0; i < flightpath.size() - 1; i++) {
                JsonNode current = flightpath.get(i);
                JsonNode next = flightpath.get(i + 1);

                double currentToLng = current.get("toLongitude").asDouble();
                double currentToLat = current.get("toLatitude").asDouble();
                double nextFromLng = next.get("fromLongitude").asDouble();
                double nextFromLat = next.get("fromLatitude").asDouble();

                assertThat(currentToLng)
                        .as("Move %d toLng should equal move %d fromLng", i, i + 1)
                        .isCloseTo(nextFromLng, within(1e-10));
                assertThat(currentToLat)
                        .as("Move %d toLat should equal move %d fromLat", i, i + 1)
                        .isCloseTo(nextFromLat, within(1e-10));
            }
        }

        @Test
        @Order(3)
        @DisplayName("Flightpath should not be empty")
        void testFlightpathNotEmpty() {
            assertThat(flightpath.size()).isGreaterThan(0);
        }
    }

    // ==================== Deliveries Content Validation Tests ====================

    @Nested
    @DisplayName("Deliveries Content Validation Tests")
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    class DeliveriesContentTests {

        private JsonNode deliveries;

        @BeforeAll
        void loadDeliveries() throws Exception {
            uk.ac.ed.inf.App.main(new String[]{TEST_DATE, BASE_URL});
            deliveries = objectMapper.readTree(
                    new File(RESULT_DIR + "/deliveries-" + TEST_DATE + ".json"));
        }

        @Test
        @Order(1)
        @DisplayName("All orders should have valid status")
        void testAllOrdersHaveValidStatus() {
            Set<String> validStatuses = Set.of("DELIVERED", "INVALID", "VALID_BUT_NOT_DELIVERED");

            for (JsonNode delivery : deliveries) {
                String status = delivery.get("orderStatus").asText();
                assertThat(validStatuses)
                        .as("Status '%s' should be valid", status)
                        .contains(status);
            }
        }

        @Test
        @Order(2)
        @DisplayName("All orders should have valid validation codes")
        void testAllOrdersHaveValidCodes() {
            Set<String> validCodes = Set.of(
                    "NO_ERROR", "CARD_NUMBER_INVALID", "EXPIRY_DATE_INVALID",
                    "CVV_INVALID", "TOTAL_INCORRECT", "PIZZA_NOT_DEFINED",
                    "MAX_PIZZA_COUNT_EXCEEDED", "PIZZA_FROM_MULTIPLE_RESTAURANTS",
                    "RESTAURANT_CLOSED"
            );

            for (JsonNode delivery : deliveries) {
                String code = delivery.get("orderValidationCode").asText();
                assertThat(validCodes)
                        .as("Validation code '%s' should be valid", code)
                        .contains(code);
            }
        }

        @Test
        @Order(3)
        @DisplayName("Delivered orders should have NO_ERROR code")
        void testDeliveredOrdersHaveNoError() {
            for (JsonNode delivery : deliveries) {
                String status = delivery.get("orderStatus").asText();
                String code = delivery.get("orderValidationCode").asText();

                if ("DELIVERED".equals(status)) {
                    assertThat(code)
                            .as("Delivered order should have NO_ERROR code")
                            .isEqualTo("NO_ERROR");
                }
            }
        }

        @Test
        @Order(4)
        @DisplayName("Invalid orders should have error code")
        void testInvalidOrdersHaveErrorCode() {
            for (JsonNode delivery : deliveries) {
                String status = delivery.get("orderStatus").asText();
                String code = delivery.get("orderValidationCode").asText();

                if ("INVALID".equals(status)) {
                    assertThat(code)
                            .as("Invalid order should not have NO_ERROR code")
                            .isNotEqualTo("NO_ERROR");
                }
            }
        }

        @Test
        @Order(5)
        @DisplayName("All costs should be non-negative")
        void testAllCostsNonNegative() {
            for (JsonNode delivery : deliveries) {
                int cost = delivery.get("costInPence").asInt();
                assertThat(cost)
                        .as("Cost should be non-negative")
                        .isGreaterThanOrEqualTo(0);
            }
        }
    }
}
