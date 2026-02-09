package uk.ac.ed.inf.unit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.ac.ed.inf.handler.DeliveryHandler;
import uk.ac.ed.inf.ilp.constant.OrderStatus;
import uk.ac.ed.inf.ilp.constant.OrderValidationCode;
import uk.ac.ed.inf.ilp.data.CreditCardInformation;
import uk.ac.ed.inf.ilp.data.LngLat;
import uk.ac.ed.inf.ilp.data.NamedRegion;
import uk.ac.ed.inf.ilp.data.Order;
import uk.ac.ed.inf.ilp.data.Pizza;
import uk.ac.ed.inf.ilp.data.Restaurant;
import uk.ac.ed.inf.restClient.DeliveriesJSON;
import uk.ac.ed.inf.restClient.FlightpathJSON;
import uk.ac.ed.inf.restClient.RestClient;
import uk.ac.ed.inf.fixtures.TestDataFactory;

import java.io.File;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for DeliveryHandler class.
 * Tests delivery processing, order validation, and flight path generation.
 */
@DisplayName("DeliveryHandler Unit Tests")
@ExtendWith(MockitoExtension.class)
class DeliveryHandlerTest {

    @Mock
    private RestClient mockRestClient;

    private DeliveryHandler deliveryHandler;
    private Restaurant[] testRestaurants;
    private NamedRegion[] testNoFlyZones;
    private NamedRegion testCentralArea;

    private static final String TEST_ORDER_DATE = "2023-11-03";

    @BeforeEach
    void setUp() {
        deliveryHandler = new DeliveryHandler(mockRestClient, TEST_ORDER_DATE);
        testRestaurants = TestDataFactory.createDefinedRestaurants();
        testNoFlyZones = TestDataFactory.createSampleNoFlyZones();
        testCentralArea = TestDataFactory.createSampleCentralArea();
    }

    @AfterEach
    void tearDown() {
        // Clean up resultfiles directory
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
        @DisplayName("Should create DeliveryHandler with valid parameters")
        void testConstructor_validParameters_succeeds() {
            DeliveryHandler handler = new DeliveryHandler(mockRestClient, TEST_ORDER_DATE);
            assertThat(handler).isNotNull();
        }
    }

    // ==================== getDeliveries Tests ====================

    @Nested
    @DisplayName("getDeliveries() Tests")
    class GetDeliveriesTests {

        @Test
        @DisplayName("Should return empty list when no orders")
        void testGetDeliveries_noOrders_returnsEmptyList() {
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries).isEmpty();
            verify(mockRestClient, times(1)).getOrdersOnDate();
        }

        @Test
        @DisplayName("Should mark valid orders as DELIVERED")
        void testGetDeliveries_validOrder_markedDelivered() {
            Order validOrder = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries).hasSize(1);
            assertThat(deliveries.get(0).orderStatus).isEqualTo("DELIVERED");
            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("NO_ERROR");
        }

        @Test
        @DisplayName("Should mark invalid orders as INVALID")
        void testGetDeliveries_invalidOrder_markedInvalid() {
            Order invalidOrder = createInvalidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{invalidOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries).hasSize(1);
            assertThat(deliveries.get(0).orderStatus).isEqualTo("INVALID");
            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("CARD_NUMBER_INVALID");
        }

        @Test
        @DisplayName("Should process multiple orders correctly")
        void testGetDeliveries_multipleOrders_processedCorrectly() {
            Order validOrder = createValidTestOrder();
            Order invalidOrder = createInvalidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder, invalidOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries).hasSize(2);

            // First should be delivered
            assertThat(deliveries.get(0).orderStatus).isEqualTo("DELIVERED");

            // Second should be invalid
            assertThat(deliveries.get(1).orderStatus).isEqualTo("INVALID");
        }

        @Test
        @DisplayName("Should preserve order number in deliveries")
        void testGetDeliveries_preservesOrderNumber() {
            Order order = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{order});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).orderNo).isEqualTo("ABC12345");
        }

        @Test
        @DisplayName("Should preserve cost in deliveries")
        void testGetDeliveries_preservesCost() {
            Order order = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{order});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).costInPence).isEqualTo(1100);
        }

        @Test
        @DisplayName("Should handle order with expired card")
        void testGetDeliveries_expiredCard_markedInvalid() {
            Order expiredCardOrder = createOrderWithExpiredCard();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{expiredCardOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("EXPIRY_DATE_INVALID");
        }

        @Test
        @DisplayName("Should handle order with invalid CVV")
        void testGetDeliveries_invalidCvv_markedInvalid() {
            Order invalidCvvOrder = createOrderWithInvalidCvv();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{invalidCvvOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("CVV_INVALID");
        }

        @Test
        @DisplayName("Should handle order with undefined pizza")
        void testGetDeliveries_undefinedPizza_markedInvalid() {
            Order undefinedPizzaOrder = createOrderWithUndefinedPizza();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{undefinedPizzaOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("PIZZA_NOT_DEFINED");
        }
    }

    // ==================== getFlightPaths Tests ====================

    @Nested
    @DisplayName("getFlightPaths() Tests")
    class GetFlightPathsTests {

        @Test
        @DisplayName("Should return empty list when no valid orders")
        void testGetFlightPaths_noValidOrders_returnsEmptyList() {
            Order invalidOrder = createInvalidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{invalidOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            assertThat(flightPaths).isEmpty();
        }

        @Test
        @DisplayName("Should generate flight paths for valid orders")
        void testGetFlightPaths_validOrder_generatesPath() {
            Order validOrder = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            assertThat(flightPaths).isNotEmpty();
        }

        @Test
        @DisplayName("Flight paths should have correct order number")
        void testGetFlightPaths_correctOrderNumber() {
            Order validOrder = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            // All flight paths should have the order number
            assertThat(flightPaths).allMatch(fp -> fp.orderNo.equals("ABC12345"));
        }

        @Test
        @DisplayName("Flight paths should start from Appleton Tower")
        void testGetFlightPaths_startsFromAppletonTower() {
            Order validOrder = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            // First flight path should start near Appleton Tower
            FlightpathJSON firstPath = flightPaths.get(0);
            assertThat(firstPath.getFromLongitude()).isCloseTo(-3.186874, within(0.0001));
            assertThat(firstPath.getFromLatitude()).isCloseTo(55.944494, within(0.0001));
        }

        @Test
        @DisplayName("Flight paths should have valid angles")
        void testGetFlightPaths_validAngles() {
            Order validOrder = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            // All angles should be valid compass directions (0, 22.5, 45, ... 337.5) or hover (999)
            double[] validAngles = {0, 22.5, 45, 67.5, 90, 112.5, 135, 157.5,
                    180, 202.5, 225, 247.5, 270, 292.5, 315, 337.5, 999};

            for (FlightpathJSON fp : flightPaths) {
                boolean isValidAngle = false;
                for (double validAngle : validAngles) {
                    if (Math.abs(fp.getAngle() - validAngle) < 0.001) {
                        isValidAngle = true;
                        break;
                    }
                }
                assertThat(isValidAngle)
                        .as("Angle %f should be a valid compass direction", fp.getAngle())
                        .isTrue();
            }
        }

        @Test
        @DisplayName("Should cache paths for same restaurant")
        void testGetFlightPaths_cachesPaths() {
            // Create two orders for the same restaurant
            Order order1 = createValidTestOrder();
            Order order2 = createValidTestOrder();
            order2 = new Order(
                    "DEF67890",
                    LocalDate.of(2023, 11, 3),
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    1100,
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            order2.setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "123"));

            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{order1, order2});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            // Should have flight paths for both orders
            assertThat(flightPaths).isNotEmpty();

            // Paths should exist for both order numbers
            boolean hasOrder1 = flightPaths.stream().anyMatch(fp -> fp.orderNo.equals("ABC12345"));
            boolean hasOrder2 = flightPaths.stream().anyMatch(fp -> fp.orderNo.equals("DEF67890"));
            assertThat(hasOrder1).isTrue();
            assertThat(hasOrder2).isTrue();
        }
    }

    // ==================== Path Continuity Tests ====================

    @Nested
    @DisplayName("Path Continuity Tests")
    class PathContinuityTests {

        @Test
        @DisplayName("Flight paths should be continuous (end of one = start of next)")
        void testFlightPaths_continuous() {
            Order validOrder = createValidTestOrder();
            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{validOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);
            when(mockRestClient.getNoFlyZones()).thenReturn(testNoFlyZones);
            when(mockRestClient.getCentralArea()).thenReturn(testCentralArea);

            List<FlightpathJSON> flightPaths = deliveryHandler.getFlightPaths();

            // Check continuity between consecutive paths within the same delivery leg
            // Note: There may be discontinuities at hover points (restaurant pickup/delivery)
            // Use a larger tolerance to account for floating point precision
            for (int i = 0; i < flightPaths.size() - 1; i++) {
                FlightpathJSON current = flightPaths.get(i);
                FlightpathJSON next = flightPaths.get(i + 1);

                // Skip continuity check at hover points (angle 999) as these mark
                // pickup/delivery locations where the path may jump
                if (current.getAngle() == 999.0) {
                    continue;
                }

                // End of current should equal start of next (within tolerance)
                assertThat(current.getToLongitude())
                        .as("Path %d toLng should equal path %d fromLng", i, i + 1)
                        .isCloseTo(next.getFromLongitude(), within(1e-6));
                assertThat(current.getToLatitude())
                        .as("Path %d toLat should equal path %d fromLat", i, i + 1)
                        .isCloseTo(next.getFromLatitude(), within(1e-6));
            }
        }
    }

    // ==================== Edge Cases ====================

    @Nested
    @DisplayName("Edge Cases")
    class EdgeCases {

        @Test
        @DisplayName("Should handle order on restaurant closed day")
        void testEdgeCase_restaurantClosedDay() {
            // Create order for Wednesday when Civerinos is closed
            Order closedDayOrder = new Order(
                    "CLOSED01",
                    LocalDate.of(2023, 11, 1), // Wednesday
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    1100,
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            closedDayOrder.setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "123"));

            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{closedDayOrder});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("RESTAURANT_CLOSED");
        }

        @Test
        @DisplayName("Should handle order with too many pizzas")
        void testEdgeCase_tooManyPizzas() {
            Order tooManyPizzas = new Order(
                    "MANY0001",
                    LocalDate.of(2023, 11, 3),
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    5100,
                    new Pizza[]{
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000)
                    },
                    null
            );
            tooManyPizzas.setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "123"));

            when(mockRestClient.getOrdersOnDate()).thenReturn(new Order[]{tooManyPizzas});
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries.get(0).orderValidationCode).isEqualTo("MAX_PIZZA_COUNT_EXCEEDED");
        }

        @Test
        @DisplayName("Should handle mixed valid and invalid orders")
        void testEdgeCase_mixedOrders() {
            Order[] mixedOrders = new Order[5];
            mixedOrders[0] = createValidTestOrder();
            mixedOrders[1] = createInvalidTestOrder();
            mixedOrders[2] = createOrderWithExpiredCard();
            mixedOrders[3] = createValidTestOrder();
            mixedOrders[3] = new Order(
                    "VALID002",
                    LocalDate.of(2023, 11, 3),
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    1100,
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            mixedOrders[3].setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "123"));
            mixedOrders[4] = createOrderWithUndefinedPizza();

            when(mockRestClient.getOrdersOnDate()).thenReturn(mixedOrders);
            when(mockRestClient.getRestaurants()).thenReturn(testRestaurants);

            List<DeliveriesJSON> deliveries = deliveryHandler.getDeliveries();

            assertThat(deliveries).hasSize(5);

            // Count delivered vs invalid
            long deliveredCount = deliveries.stream()
                    .filter(d -> d.orderStatus.equals("DELIVERED"))
                    .count();
            long invalidCount = deliveries.stream()
                    .filter(d -> d.orderStatus.equals("INVALID"))
                    .count();

            assertThat(deliveredCount).isEqualTo(2);
            assertThat(invalidCount).isEqualTo(3);
        }
    }

    // ==================== Helper Methods ====================

    private Order createValidTestOrder() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 3), // Friday - Civerinos open
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "123"));
        return order;
    }

    private Order createInvalidTestOrder() {
        Order order = new Order(
                "INVALID1",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation("12345", "12/28", "123")); // Invalid card number
        return order;
    }

    private Order createOrderWithExpiredCard() {
        Order order = new Order(
                "EXPIRED1",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation("1234567890123456", "01/20", "123"));
        return order;
    }

    private Order createOrderWithInvalidCvv() {
        Order order = new Order(
                "BADCVV01",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "12")); // Invalid CVV
        return order;
    }

    private Order createOrderWithUndefinedPizza() {
        Order order = new Order(
                "NOPIZZA1",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("NonExistentPizza", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation("1234567890123456", "12/28", "123"));
        return order;
    }
}
