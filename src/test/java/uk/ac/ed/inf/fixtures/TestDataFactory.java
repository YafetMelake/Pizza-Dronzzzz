package uk.ac.ed.inf.fixtures;

import uk.ac.ed.inf.ilp.constant.OrderStatus;
import uk.ac.ed.inf.ilp.constant.OrderValidationCode;
import uk.ac.ed.inf.ilp.data.*;

import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * Factory class for creating test data objects.
 * Provides valid and invalid test objects for use in unit and integration tests.
 */
public class TestDataFactory {

    // Constants for Appleton Tower location
    public static final double APPLETON_TOWER_LNG = -3.186874;
    public static final double APPLETON_TOWER_LAT = 55.944494;

    // Valid credit card test data
    public static final String VALID_CARD_NUMBER = "1234567890123456";
    public static final String VALID_CVV = "123";
    public static final String VALID_EXPIRY = "12/28";

    /**
     * Creates a valid test restaurant with standard menu items.
     */
    public static Restaurant createValidRestaurant() {
        return new Restaurant(
                "Test Restaurant",
                new LngLat(-3.1912869215011597, 55.945535152517735),
                new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                new Pizza[]{
                        new Pizza("Margarita", 1000),
                        new Pizza("Pepperoni", 1200),
                        new Pizza("Hawaiian", 1100),
                        new Pizza("Vegetarian", 1000)
                }
        );
    }

    /**
     * Creates the standard test restaurant array used in tests.
     */
    public static Restaurant[] createDefinedRestaurants() {
        return new Restaurant[]{
                new Restaurant("Civerinos Slice",
                        new LngLat(-3.1912869215011597, 55.945535152517735),
                        new DayOfWeek[]{DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.FRIDAY,
                                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                        new Pizza[]{new Pizza("Margarita", 1000), new Pizza("Calzone", 1400)}),

                new Restaurant("Soderberg Pavillion",
                        new LngLat(-3.1940174102783203, 55.94390696616939),
                        new DayOfWeek[]{DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY},
                        new Pizza[]{new Pizza("Proper Pizza", 1400),
                                new Pizza("Pineapple & Ham & Cheese", 900)})
        };
    }

    /**
     * Creates a valid order with all correct fields.
     * Order date is Friday (Civerinos is open), price includes delivery charge.
     */
    public static Order createValidOrder() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 3), // Friday
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100, // 1000 (Margarita) + 100 (delivery)
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with an invalid credit card number (too short).
     */
    public static Order createOrderWithShortCardNumber() {
        Order order = createValidOrder();
        order.setCreditCardInformation(new CreditCardInformation(
                "123456789012345", // 15 digits - too short
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with an invalid credit card number (too long).
     */
    public static Order createOrderWithLongCardNumber() {
        Order order = createValidOrder();
        order.setCreditCardInformation(new CreditCardInformation(
                "12345678901234567", // 17 digits - too long
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with non-numeric characters in card number.
     */
    public static Order createOrderWithInvalidCardCharacters() {
        Order order = createValidOrder();
        order.setCreditCardInformation(new CreditCardInformation(
                "1234abcd56789012",
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with an expired card.
     */
    public static Order createOrderWithExpiredCard() {
        Order order = createValidOrder();
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                "10/22", // Expired
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with invalid CVV (too short).
     */
    public static Order createOrderWithShortCvv() {
        Order order = createValidOrder();
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                "12" // 2 digits - too short
        ));
        return order;
    }

    /**
     * Creates an order with invalid CVV (too long).
     */
    public static Order createOrderWithLongCvv() {
        Order order = createValidOrder();
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                "1234" // 4 digits - too long
        ));
        return order;
    }

    /**
     * Creates an order with incorrect total (missing delivery charge).
     */
    public static Order createOrderWithIncorrectTotal() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1000, // Missing delivery charge
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with an undefined pizza.
     */
    public static Order createOrderWithUndefinedPizza() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("NonExistentPizza", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with too many pizzas (exceeds maximum).
     */
    public static Order createOrderWithTooManyPizzas() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                5100, // 5 pizzas + delivery
                new Pizza[]{
                        new Pizza("Margarita", 1000),
                        new Pizza("Margarita", 1000),
                        new Pizza("Margarita", 1000),
                        new Pizza("Margarita", 1000),
                        new Pizza("Margarita", 1000)
                },
                null
        );
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order with pizzas from multiple restaurants.
     */
    public static Order createOrderWithMultipleRestaurantPizzas() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 3),
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                2500, // Combined price + delivery
                new Pizza[]{
                        new Pizza("Margarita", 1000),     // From Civerinos
                        new Pizza("Proper Pizza", 1400)   // From Soderberg
                },
                null
        );
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                VALID_EXPIRY,
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates an order for when the restaurant is closed.
     * Wednesday - Civerinos is closed.
     */
    public static Order createOrderWhenRestaurantClosed() {
        Order order = new Order(
                "ABC12345",
                LocalDate.of(2023, 11, 1), // Wednesday - Civerinos closed
                OrderStatus.UNDEFINED,
                OrderValidationCode.UNDEFINED,
                1100,
                new Pizza[]{new Pizza("Margarita", 1000)},
                null
        );
        order.setCreditCardInformation(new CreditCardInformation(
                VALID_CARD_NUMBER,
                "12/25",
                VALID_CVV
        ));
        return order;
    }

    /**
     * Creates a sample rectangle region for testing isInRegion.
     */
    public static NamedRegion createTestRectangleRegion() {
        LngLat[] vertices = new LngLat[]{
                new LngLat(55.943067559235686, -3.1893342007830086),
                new LngLat(55.94219537835775, -3.1893342007830086),
                new LngLat(55.94219537835775, -3.1853658189387204),
                new LngLat(55.943067559235686, -3.1853658189387204)
        };
        return new NamedRegion("test-rectangle", vertices);
    }

    /**
     * Creates a LngLat position at Appleton Tower.
     */
    public static LngLat createAppletonTowerPosition() {
        return new LngLat(APPLETON_TOWER_LNG, APPLETON_TOWER_LAT);
    }

    /**
     * Creates a sample no-fly zone for testing path finding.
     * Note: The no-fly zone is placed NORTHEAST of Appleton Tower (-3.186874, 55.944494)
     * to ensure:
     * - Appleton Tower is outside (start point)
     * - Test destinations are outside (reachable)
     * - Zone exists for pathfinding algorithm testing
     */
    public static NamedRegion[] createSampleNoFlyZones() {
        // No-fly zone in northeast quadrant - not blocking main test paths
        // Appleton Tower at (-3.186874, 55.944494) is WEST of -3.1850 and SOUTH of 55.9455
        // Test destinations are also outside this zone
        LngLat[] vertices = new LngLat[]{
                new LngLat(-3.1850, 55.9470),
                new LngLat(-3.1850, 55.9455),
                new LngLat(-3.1830, 55.9455),
                new LngLat(-3.1830, 55.9470)
        };
        return new NamedRegion[]{new NamedRegion("test-nofly", vertices)};
    }

    /**
     * Creates a sample central area for testing.
     */
    public static NamedRegion createSampleCentralArea() {
        LngLat[] vertices = new LngLat[]{
                new LngLat(-3.192473, 55.946233),
                new LngLat(-3.192473, 55.942617),
                new LngLat(-3.184319, 55.942617),
                new LngLat(-3.184319, 55.946233)
        };
        return new NamedRegion("central", vertices);
    }
}
