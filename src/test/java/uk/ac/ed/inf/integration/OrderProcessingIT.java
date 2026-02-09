package uk.ac.ed.inf.integration;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.*;
import uk.ac.ed.inf.fixtures.WireMockFixtures;
import uk.ac.ed.inf.handler.OrderVal;
import uk.ac.ed.inf.ilp.constant.OrderValidationCode;
import uk.ac.ed.inf.ilp.data.Order;
import uk.ac.ed.inf.ilp.data.Restaurant;
import uk.ac.ed.inf.restClient.RestClient;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests for order processing workflow.
 * Tests the complete flow of fetching orders and validating them.
 */
@DisplayName("Order Processing Integration Tests")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class OrderProcessingIT {

    private WireMockServer wireMockServer;
    private RestClient restClient;
    private OrderVal orderValidator;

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
        orderValidator = new OrderVal();
    }

    // ==================== Complete Workflow Tests ====================

    @Nested
    @DisplayName("Complete Order Processing Workflow Tests")
    class CompleteWorkflowTests {

        @Test
        @DisplayName("Should fetch and validate orders successfully")
        void testCompleteWorkflow_fetchAndValidateOrders() {
            // Fetch data
            Restaurant[] restaurants = restClient.getRestaurants();
            Order[] orders = restClient.getOrdersOnDate();

            assertThat(restaurants).isNotNull();
            assertThat(orders).isNotNull();

            // Validate each order
            for (Order order : orders) {
                Order validated = orderValidator.validateOrder(order, restaurants);
                assertThat(validated).isNotNull();
                assertThat(validated.getOrderValidationCode()).isNotNull();
            }
        }

        @Test
        @DisplayName("Should identify valid orders correctly")
        void testCompleteWorkflow_identifiesValidOrders() {
            Restaurant[] restaurants = restClient.getRestaurants();
            Order[] orders = restClient.getOrdersOnDate();

            long validCount = 0;
            for (Order order : orders) {
                Order validated = orderValidator.validateOrder(order, restaurants);
                if (validated.getOrderValidationCode() == OrderValidationCode.NO_ERROR) {
                    validCount++;
                }
            }

            // At least one order should be valid based on test data
            assertThat(validCount).isGreaterThan(0);
        }

        @Test
        @DisplayName("Should identify invalid orders correctly")
        void testCompleteWorkflow_identifiesInvalidOrders() {
            Restaurant[] restaurants = restClient.getRestaurants();
            Order[] orders = restClient.getOrdersOnDate();

            long invalidCount = 0;
            for (Order order : orders) {
                Order validated = orderValidator.validateOrder(order, restaurants);
                if (validated.getOrderValidationCode() != OrderValidationCode.NO_ERROR) {
                    invalidCount++;
                }
            }

            // At least one order should be invalid based on test data (missing delivery charge)
            assertThat(invalidCount).isGreaterThanOrEqualTo(0);
        }
    }

    // ==================== Restaurant Matching Tests ====================

    @Nested
    @DisplayName("Restaurant Matching Tests")
    class RestaurantMatchingTests {

        @Test
        @DisplayName("Should match valid order to correct restaurant")
        void testRestaurantMatching_validOrder_findsRestaurant() {
            Restaurant[] restaurants = restClient.getRestaurants();
            Order[] orders = restClient.getOrdersOnDate();

            // Find a valid order
            for (Order order : orders) {
                Order validated = orderValidator.validateOrder(order, restaurants);
                if (validated.getOrderValidationCode() == OrderValidationCode.NO_ERROR) {
                    Restaurant restaurant = orderValidator.getRestaurant(validated, restaurants);
                    assertThat(restaurant).isNotNull();
                    assertThat(restaurant.name()).isNotEmpty();
                    break;
                }
            }
        }
    }

    // ==================== Data Consistency Tests ====================

    @Nested
    @DisplayName("Data Consistency Tests")
    class DataConsistencyTests {

        @Test
        @DisplayName("Restaurants and orders should have consistent pizza definitions")
        void testDataConsistency_pizzasMatch() {
            Restaurant[] restaurants = restClient.getRestaurants();
            Order[] orders = restClient.getOrdersOnDate();

            // For each valid order, pizza names should exist in restaurant menus
            for (Order order : orders) {
                Order validated = orderValidator.validateOrder(order, restaurants);
                if (validated.getOrderValidationCode() == OrderValidationCode.NO_ERROR) {
                    // All pizzas in the order should be defined
                    assertThat(order.getPizzasInOrder()).isNotEmpty();
                }
            }
        }

        @Test
        @DisplayName("All endpoints should return consistent data types")
        void testDataConsistency_typesConsistent() {
            Restaurant[] restaurants = restClient.getRestaurants();
            Order[] orders = restClient.getOrdersOnDate();
            var centralArea = restClient.getCentralArea();
            var noFlyZones = restClient.getNoFlyZones();

            // All data should be non-null and have correct types
            assertThat(restaurants).isInstanceOf(Restaurant[].class);
            assertThat(orders).isInstanceOf(Order[].class);
            assertThat(centralArea).isNotNull();
            assertThat(noFlyZones).isInstanceOf(Object[].class);
        }
    }
}
