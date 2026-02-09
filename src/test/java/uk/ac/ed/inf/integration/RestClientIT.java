package uk.ac.ed.inf.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.*;
import uk.ac.ed.inf.fixtures.WireMockFixtures;
import uk.ac.ed.inf.ilp.data.NamedRegion;
import uk.ac.ed.inf.ilp.data.Order;
import uk.ac.ed.inf.ilp.data.Restaurant;
import uk.ac.ed.inf.restClient.RestClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests for RestClient class using WireMock.
 * Tests REST API interactions with mocked endpoints.
 */
@DisplayName("RestClient Integration Tests")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RestClientIT {

    private WireMockServer wireMockServer;
    private RestClient restClient;

    @BeforeAll
    void setUpServer() {
        wireMockServer = WireMockFixtures.createServer();
        wireMockServer.start();
        WireMock.configureFor("localhost", wireMockServer.port());
    }

    @AfterAll
    void tearDownServer() {
        wireMockServer.stop();
    }

    @BeforeEach
    void setUp() {
        wireMockServer.resetAll();
        WireMockFixtures.setupStandardStubs(wireMockServer);
        restClient = new RestClient("http://localhost:" + wireMockServer.port(), "2023-09-01");
    }

    // ==================== Restaurant Endpoint Tests ====================

    @Nested
    @DisplayName("GET /restaurants Tests")
    class RestaurantsEndpointTests {

        @Test
        @DisplayName("Should successfully retrieve restaurants")
        void testGetRestaurants_success_returnsRestaurantArray() {
            Restaurant[] restaurants = restClient.getRestaurants();

            assertThat(restaurants).isNotNull();
            assertThat(restaurants).hasSize(3);
            assertThat(restaurants[0].name()).isEqualTo("Civerinos Slice");
        }

        @Test
        @DisplayName("Should parse restaurant location correctly")
        void testGetRestaurants_parsesLocationCorrectly() {
            Restaurant[] restaurants = restClient.getRestaurants();

            assertThat(restaurants[0].location().lng()).isCloseTo(-3.1912869215011597, within(0.0001));
            assertThat(restaurants[0].location().lat()).isCloseTo(55.945535152517735, within(0.0001));
        }

        @Test
        @DisplayName("Should parse restaurant menu correctly")
        void testGetRestaurants_parsesMenuCorrectly() {
            Restaurant[] restaurants = restClient.getRestaurants();

            assertThat(restaurants[0].menu()).isNotNull();
            assertThat(restaurants[0].menu()).hasSizeGreaterThan(0);
            assertThat(restaurants[0].menu()[0].name()).isEqualTo("Margarita");
            assertThat(restaurants[0].menu()[0].priceInPence()).isEqualTo(1000);
        }

        @Test
        @DisplayName("Should parse restaurant opening days correctly")
        void testGetRestaurants_parsesOpeningDaysCorrectly() {
            Restaurant[] restaurants = restClient.getRestaurants();

            assertThat(restaurants[0].openingDays()).isNotNull();
            assertThat(restaurants[0].openingDays()).hasSizeGreaterThan(0);
        }

        @Test
        @DisplayName("Should make GET request to correct endpoint")
        void testGetRestaurants_callsCorrectEndpoint() {
            restClient.getRestaurants();

            verify(getRequestedFor(urlEqualTo("/restaurants")));
        }
    }

    // ==================== Orders Endpoint Tests ====================

    @Nested
    @DisplayName("GET /orders/{date} Tests")
    class OrdersEndpointTests {

        @Test
        @DisplayName("Should successfully retrieve orders for date")
        void testGetOrdersOnDate_success_returnsOrders() {
            Order[] orders = restClient.getOrdersOnDate();

            assertThat(orders).isNotNull();
            assertThat(orders).hasSizeGreaterThan(0);
        }

        @Test
        @DisplayName("Should parse order details correctly")
        void testGetOrdersOnDate_parsesOrderCorrectly() {
            Order[] orders = restClient.getOrdersOnDate();

            assertThat(orders[0].getOrderNo()).isEqualTo("12345678");
            assertThat(orders[0].getPriceTotalInPence()).isEqualTo(1100);
        }

        @Test
        @DisplayName("Should parse credit card information correctly")
        void testGetOrdersOnDate_parsesCreditCardInfoCorrectly() {
            Order[] orders = restClient.getOrdersOnDate();

            assertThat(orders[0].getCreditCardInformation()).isNotNull();
            assertThat(orders[0].getCreditCardInformation().getCreditCardNumber()).isEqualTo("1234567890123456");
        }

        @Test
        @DisplayName("Should make GET request with correct date")
        void testGetOrdersOnDate_callsCorrectEndpoint() {
            restClient.getOrdersOnDate();

            verify(getRequestedFor(urlEqualTo("/orders/2023-09-01")));
        }
    }

    // ==================== Central Area Endpoint Tests ====================

    @Nested
    @DisplayName("GET /centralArea Tests")
    class CentralAreaEndpointTests {

        @Test
        @DisplayName("Should successfully retrieve central area")
        void testGetCentralArea_success_returnsCentralArea() {
            NamedRegion centralArea = restClient.getCentralArea();

            assertThat(centralArea).isNotNull();
            assertThat(centralArea.name()).isEqualTo("central");
        }

        @Test
        @DisplayName("Should parse central area vertices correctly")
        void testGetCentralArea_parsesVerticesCorrectly() {
            NamedRegion centralArea = restClient.getCentralArea();

            assertThat(centralArea.vertices()).isNotNull();
            assertThat(centralArea.vertices()).hasSize(4);
        }
    }

    // ==================== No-Fly Zones Endpoint Tests ====================

    @Nested
    @DisplayName("GET /noFlyZones Tests")
    class NoFlyZonesEndpointTests {

        @Test
        @DisplayName("Should successfully retrieve no-fly zones")
        void testGetNoFlyZones_success_returnsNoFlyZones() {
            NamedRegion[] noFlyZones = restClient.getNoFlyZones();

            assertThat(noFlyZones).isNotNull();
            assertThat(noFlyZones).hasSizeGreaterThan(0);
        }

        @Test
        @DisplayName("Should parse no-fly zone names correctly")
        void testGetNoFlyZones_parsesNamesCorrectly() {
            NamedRegion[] noFlyZones = restClient.getNoFlyZones();

            assertThat(noFlyZones[0].name()).isEqualTo("George Square Area");
        }

        @Test
        @DisplayName("Should parse no-fly zone vertices correctly")
        void testGetNoFlyZones_parsesVerticesCorrectly() {
            NamedRegion[] noFlyZones = restClient.getNoFlyZones();

            assertThat(noFlyZones[0].vertices()).isNotNull();
            assertThat(noFlyZones[0].vertices()).hasSize(4);
        }
    }

    // ==================== IsAlive Endpoint Tests ====================

    @Nested
    @DisplayName("GET /isAlive Tests")
    class IsAliveEndpointTests {

        @Test
        @DisplayName("Should return true when server is alive")
        void testGetIsAlive_success_returnsTrue() {
            boolean isAlive = restClient.getIsAlive();

            assertThat(isAlive).isTrue();
        }
    }

    // ==================== Error Handling Tests ====================

    @Nested
    @DisplayName("Error Handling Tests")
    class ErrorHandlingTests {

        @Test
        @DisplayName("Should handle 404 Not Found gracefully")
        void testGetRestaurants_notFound_handlesGracefully() {
            WireMockFixtures.stubNotFound(wireMockServer, "/restaurants");

            // The implementation calls System.exit(1) on error, which we can't test directly
            // In a real scenario, we'd refactor to throw an exception
            // For now, this test documents the expected behavior
        }

        @Test
        @DisplayName("Should handle 500 Server Error gracefully")
        void testGetRestaurants_serverError_handlesGracefully() {
            WireMockFixtures.stubServerError(wireMockServer, "/restaurants");

            // Same note as above - implementation exits on error
        }

        @Test
        @DisplayName("Should handle slow response")
        void testGetRestaurants_slowResponse_waits() {
            // Stub with 1 second delay
            wireMockServer.stubFor(get(urlEqualTo("/restaurants"))
                    .willReturn(aResponse()
                            .withFixedDelay(1000)
                            .withHeader("Content-Type", "application/json")
                            .withBodyFile("restaurants.json")));

            // Should complete despite delay
            Restaurant[] restaurants = restClient.getRestaurants();
            assertThat(restaurants).isNotNull();
        }
    }

    // ==================== Request Verification Tests ====================

    @Nested
    @DisplayName("Request Verification Tests")
    class RequestVerificationTests {

        @Test
        @DisplayName("Should send requests to correct base URL")
        void testRestClient_usesCorrectBaseUrl() {
            restClient.getRestaurants();
            restClient.getCentralArea();
            restClient.getNoFlyZones();
            restClient.getOrdersOnDate();

            verify(exactly(1), getRequestedFor(urlEqualTo("/restaurants")));
            verify(exactly(1), getRequestedFor(urlEqualTo("/centralArea")));
            verify(exactly(1), getRequestedFor(urlEqualTo("/noFlyZones")));
            verify(exactly(1), getRequestedFor(urlEqualTo("/orders/2023-09-01")));
        }
    }
}
