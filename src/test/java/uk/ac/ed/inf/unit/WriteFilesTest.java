package uk.ac.ed.inf.unit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import uk.ac.ed.inf.restClient.DeliveriesJSON;
import uk.ac.ed.inf.restClient.FlightpathJSON;
import uk.ac.ed.inf.restClient.WriteFiles;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for WriteFiles class.
 * Tests file writing functionality for deliveries, flightpath, and drone GeoJSON.
 */
@DisplayName("WriteFiles Unit Tests")
class WriteFilesTest {

    private ObjectMapper objectMapper;
    private static final String TEST_ORDER_DATE = "2023-11-03";
    private String originalUserDir;

    @BeforeEach
    void setUp(@TempDir Path tempDir) throws Exception {
        objectMapper = new ObjectMapper();
        // Store original user.dir and change to temp directory
        originalUserDir = System.getProperty("user.dir");
        System.setProperty("user.dir", tempDir.toString());
    }

    @AfterEach
    void tearDown() {
        // Restore original user.dir
        if (originalUserDir != null) {
            System.setProperty("user.dir", originalUserDir);
        }
        // Clean up resultfiles directory in current directory
        File resultFiles = new File("resultfiles");
        if (resultFiles.exists()) {
            deleteDirectory(resultFiles);
        }
    }

    private void deleteDirectory(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isDirectory()) {
                    deleteDirectory(file);
                } else {
                    file.delete();
                }
            }
        }
        dir.delete();
    }

    // ==================== Constructor Tests ====================

    @Nested
    @DisplayName("Constructor Tests")
    class ConstructorTests {

        @Test
        @DisplayName("Should create resultfiles directory if it doesn't exist")
        void testConstructor_createsResultfilesDirectory() {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);

            File resultDir = new File("resultfiles");
            assertThat(resultDir.exists()).isTrue();
            assertThat(resultDir.isDirectory()).isTrue();
        }

        @Test
        @DisplayName("Should handle empty lists")
        void testConstructor_emptyLists_succeeds() {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            assertThatCode(() -> new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Should handle non-empty lists")
        void testConstructor_nonEmptyLists_succeeds() {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            assertThatCode(() -> new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths))
                    .doesNotThrowAnyException();
        }
    }

    // ==================== writeDeliveries Tests ====================

    @Nested
    @DisplayName("writeDeliveries() Tests")
    class WriteDeliveriesTests {

        @Test
        @DisplayName("Should create deliveries JSON file with correct name")
        void testWriteDeliveries_createsFile() {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDeliveries();

            File deliveriesFile = new File("resultfiles/deliveries-" + TEST_ORDER_DATE + ".json");
            assertThat(deliveriesFile.exists()).isTrue();
        }

        @Test
        @DisplayName("Should write valid JSON content")
        void testWriteDeliveries_validJsonContent() throws IOException {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDeliveries();

            File deliveriesFile = new File("resultfiles/deliveries-" + TEST_ORDER_DATE + ".json");
            String content = Files.readString(deliveriesFile.toPath());

            // Should be valid JSON
            assertThatCode(() -> objectMapper.readTree(content)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Should write correct delivery data")
        void testWriteDeliveries_correctData() throws IOException {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDeliveries();

            File deliveriesFile = new File("resultfiles/deliveries-" + TEST_ORDER_DATE + ".json");
            JsonNode jsonArray = objectMapper.readTree(deliveriesFile);

            assertThat(jsonArray.isArray()).isTrue();
            assertThat(jsonArray.size()).isEqualTo(2);

            // Check first delivery
            JsonNode first = jsonArray.get(0);
            assertThat(first.get("orderNo").asText()).isEqualTo("ABC12345");
            assertThat(first.get("orderStatus").asText()).isEqualTo("DELIVERED");
            assertThat(first.get("orderValidationCode").asText()).isEqualTo("NO_ERROR");
            assertThat(first.get("costInPence").asInt()).isEqualTo(1100);
        }

        @Test
        @DisplayName("Should write empty array for empty deliveries list")
        void testWriteDeliveries_emptyList_writesEmptyArray() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDeliveries();

            File deliveriesFile = new File("resultfiles/deliveries-" + TEST_ORDER_DATE + ".json");
            JsonNode jsonArray = objectMapper.readTree(deliveriesFile);

            assertThat(jsonArray.isArray()).isTrue();
            assertThat(jsonArray.size()).isEqualTo(0);
        }
    }

    // ==================== writeFlightPath Tests ====================

    @Nested
    @DisplayName("writeFlightPath() Tests")
    class WriteFlightPathTests {

        @Test
        @DisplayName("Should create flightpath JSON file with correct name")
        void testWriteFlightPath_createsFile() {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeFlightPath();

            File flightpathFile = new File("resultfiles/flightpath-" + TEST_ORDER_DATE + ".json");
            assertThat(flightpathFile.exists()).isTrue();
        }

        @Test
        @DisplayName("Should write valid JSON content")
        void testWriteFlightPath_validJsonContent() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeFlightPath();

            File flightpathFile = new File("resultfiles/flightpath-" + TEST_ORDER_DATE + ".json");
            String content = Files.readString(flightpathFile.toPath());

            assertThatCode(() -> objectMapper.readTree(content)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Should write correct flightpath data")
        void testWriteFlightPath_correctData() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeFlightPath();

            File flightpathFile = new File("resultfiles/flightpath-" + TEST_ORDER_DATE + ".json");
            JsonNode jsonArray = objectMapper.readTree(flightpathFile);

            assertThat(jsonArray.isArray()).isTrue();
            assertThat(jsonArray.size()).isEqualTo(3);

            // Check first flightpath entry
            JsonNode first = jsonArray.get(0);
            assertThat(first.get("orderNo").asText()).isEqualTo("ABC12345");
            assertThat(first.get("fromLongitude").asDouble()).isEqualTo(-3.186874);
            assertThat(first.get("fromLatitude").asDouble()).isEqualTo(55.944494);
            assertThat(first.get("angle").asDouble()).isEqualTo(45.0);
        }

        @Test
        @DisplayName("Should preserve coordinate precision")
        void testWriteFlightPath_coordinatePrecision() throws IOException {
            List<FlightpathJSON> flightpaths = List.of(
                    new FlightpathJSON("TEST001", -3.1868741234567, 55.9444941234567,
                            22.5, -3.1867891234567, 55.9445991234567)
            );

            WriteFiles writeFiles = new WriteFiles(new ArrayList<>(), TEST_ORDER_DATE, flightpaths);
            writeFiles.writeFlightPath();

            File flightpathFile = new File("resultfiles/flightpath-" + TEST_ORDER_DATE + ".json");
            JsonNode jsonArray = objectMapper.readTree(flightpathFile);

            JsonNode first = jsonArray.get(0);
            // Verify precision is maintained (at least 6 decimal places)
            assertThat(first.get("fromLongitude").asDouble()).isCloseTo(-3.1868741234567, within(1e-10));
        }
    }

    // ==================== writeDrone Tests ====================

    @Nested
    @DisplayName("writeDrone() Tests")
    class WriteDroneTests {

        @Test
        @DisplayName("Should create drone GeoJSON file with correct name")
        void testWriteDrone_createsFile() {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDrone();

            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");
            assertThat(droneFile.exists()).isTrue();
        }

        @Test
        @DisplayName("Should write valid GeoJSON FeatureCollection")
        void testWriteDrone_validGeoJsonStructure() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDrone();

            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");
            JsonNode geojson = objectMapper.readTree(droneFile);

            // Validate GeoJSON structure
            assertThat(geojson.get("type").asText()).isEqualTo("FeatureCollection");
            assertThat(geojson.has("features")).isTrue();
            assertThat(geojson.get("features").isArray()).isTrue();
        }

        @Test
        @DisplayName("Should write LineString geometry type")
        void testWriteDrone_lineStringGeometry() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDrone();

            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");
            JsonNode geojson = objectMapper.readTree(droneFile);

            JsonNode feature = geojson.get("features").get(0);
            assertThat(feature.get("type").asText()).isEqualTo("Feature");
            assertThat(feature.get("geometry").get("type").asText()).isEqualTo("LineString");
        }

        @Test
        @DisplayName("Should include correct coordinates from flightpaths")
        void testWriteDrone_correctCoordinates() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDrone();

            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");
            JsonNode geojson = objectMapper.readTree(droneFile);

            JsonNode coordinates = geojson.get("features").get(0).get("geometry").get("coordinates");

            assertThat(coordinates.isArray()).isTrue();
            // Should have one coordinate pair per flightpath
            assertThat(coordinates.size()).isEqualTo(flightpaths.size());

            // Check first coordinate [lng, lat]
            JsonNode firstCoord = coordinates.get(0);
            assertThat(firstCoord.get(0).asDouble()).isEqualTo(-3.186874);
            assertThat(firstCoord.get(1).asDouble()).isEqualTo(55.944494);
        }

        @Test
        @DisplayName("Should include properties object")
        void testWriteDrone_hasProperties() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDrone();

            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");
            JsonNode geojson = objectMapper.readTree(droneFile);

            JsonNode feature = geojson.get("features").get(0);
            assertThat(feature.has("properties")).isTrue();
        }

        @Test
        @DisplayName("Should handle empty flightpaths")
        void testWriteDrone_emptyFlightpaths_writesEmptyCoordinates() throws IOException {
            List<DeliveriesJSON> deliveries = new ArrayList<>();
            List<FlightpathJSON> flightpaths = new ArrayList<>();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDrone();

            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");
            JsonNode geojson = objectMapper.readTree(droneFile);

            JsonNode coordinates = geojson.get("features").get(0).get("geometry").get("coordinates");
            assertThat(coordinates.size()).isEqualTo(0);
        }
    }

    // ==================== Integration Tests ====================

    @Nested
    @DisplayName("Integration Tests")
    class IntegrationTests {

        @Test
        @DisplayName("Should write all three files successfully")
        void testAllFilesWritten() {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDeliveries();
            writeFiles.writeFlightPath();
            writeFiles.writeDrone();

            assertThat(new File("resultfiles/deliveries-" + TEST_ORDER_DATE + ".json").exists()).isTrue();
            assertThat(new File("resultfiles/flightpath-" + TEST_ORDER_DATE + ".json").exists()).isTrue();
            assertThat(new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson").exists()).isTrue();
        }

        @Test
        @DisplayName("Files should be readable after writing")
        void testFilesReadable() throws IOException {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            WriteFiles writeFiles = new WriteFiles(deliveries, TEST_ORDER_DATE, flightpaths);
            writeFiles.writeDeliveries();
            writeFiles.writeFlightPath();
            writeFiles.writeDrone();

            // All files should be readable
            File deliveriesFile = new File("resultfiles/deliveries-" + TEST_ORDER_DATE + ".json");
            File flightpathFile = new File("resultfiles/flightpath-" + TEST_ORDER_DATE + ".json");
            File droneFile = new File("resultfiles/drone-" + TEST_ORDER_DATE + ".geojson");

            assertThat(Files.readString(deliveriesFile.toPath())).isNotEmpty();
            assertThat(Files.readString(flightpathFile.toPath())).isNotEmpty();
            assertThat(Files.readString(droneFile.toPath())).isNotEmpty();
        }

        @Test
        @DisplayName("Should handle different order dates")
        void testDifferentOrderDates() {
            List<DeliveriesJSON> deliveries = createSampleDeliveries();
            List<FlightpathJSON> flightpaths = createSampleFlightpaths();

            String date1 = "2023-01-15";
            String date2 = "2023-12-25";

            WriteFiles writeFiles1 = new WriteFiles(deliveries, date1, flightpaths);
            WriteFiles writeFiles2 = new WriteFiles(deliveries, date2, flightpaths);

            writeFiles1.writeDeliveries();
            writeFiles2.writeDeliveries();

            assertThat(new File("resultfiles/deliveries-" + date1 + ".json").exists()).isTrue();
            assertThat(new File("resultfiles/deliveries-" + date2 + ".json").exists()).isTrue();
        }
    }

    // ==================== Helper Methods ====================

    private List<DeliveriesJSON> createSampleDeliveries() {
        List<DeliveriesJSON> deliveries = new ArrayList<>();
        deliveries.add(new DeliveriesJSON("ABC12345", "DELIVERED", "NO_ERROR", 1100));
        deliveries.add(new DeliveriesJSON("DEF67890", "INVALID", "CARD_NUMBER_INVALID", 2300));
        return deliveries;
    }

    private List<FlightpathJSON> createSampleFlightpaths() {
        List<FlightpathJSON> flightpaths = new ArrayList<>();
        flightpaths.add(new FlightpathJSON("ABC12345", -3.186874, 55.944494, 45.0, -3.185874, 55.945494));
        flightpaths.add(new FlightpathJSON("ABC12345", -3.185874, 55.945494, 45.0, -3.184874, 55.946494));
        flightpaths.add(new FlightpathJSON("ABC12345", -3.184874, 55.946494, 999.0, -3.184874, 55.946494));
        return flightpaths;
    }
}
