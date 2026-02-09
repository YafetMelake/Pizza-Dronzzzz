package uk.ac.ed.inf.unit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import uk.ac.ed.inf.handler.OrderVal;
import uk.ac.ed.inf.ilp.constant.OrderStatus;
import uk.ac.ed.inf.ilp.constant.OrderValidationCode;
import uk.ac.ed.inf.ilp.data.CreditCardInformation;
import uk.ac.ed.inf.ilp.data.Order;
import uk.ac.ed.inf.ilp.data.Pizza;
import uk.ac.ed.inf.ilp.data.Restaurant;
import uk.ac.ed.inf.fixtures.TestDataFactory;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for OrderVal class.
 * Comprehensive testing of order validation logic.
 */
@DisplayName("OrderVal Unit Tests")
class OrderValTest {

    private OrderVal orderValidator;
    private Restaurant[] definedRestaurants;

    @BeforeEach
    void setUp() {
        orderValidator = new OrderVal();
        definedRestaurants = TestDataFactory.createDefinedRestaurants();
    }

    // ==================== Happy Path Tests ====================

    @Nested
    @DisplayName("Valid Order Tests (Happy Path)")
    class ValidOrderTests {

        @Test
        @DisplayName("Valid order with all correct fields should return NO_ERROR")
        void testValidateOrder_allValid_returnsNoError() {
            Order order = TestDataFactory.createValidOrder();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.NO_ERROR);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.VALID_BUT_NOT_DELIVERED);
        }

        @Test
        @DisplayName("Valid order with multiple pizzas from same restaurant")
        void testValidateOrder_multiplePizzasSameRestaurant_returnsNoError() {
            Order order = new Order(
                    "ABC12345",
                    LocalDate.of(2023, 11, 3), // Friday
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    2500, // 1000 + 1400 + 100 delivery
                    new Pizza[]{
                            new Pizza("Margarita", 1000),
                            new Pizza("Calzone", 1400)
                    },
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "12/28", "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.NO_ERROR);
        }

        @Test
        @DisplayName("Valid order with 4 pizzas (maximum allowed)")
        void testValidateOrder_maxPizzas_returnsNoError() {
            Order order = new Order(
                    "ABC12345",
                    LocalDate.of(2023, 11, 3), // Friday
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    4100, // 4 * 1000 + 100 delivery
                    new Pizza[]{
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000),
                            new Pizza("Margarita", 1000)
                    },
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "12/28", "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.NO_ERROR);
        }
    }

    // ==================== Credit Card Number Validation ====================

    @Nested
    @DisplayName("Credit Card Number Validation Tests")
    class CreditCardNumberTests {

        @Test
        @DisplayName("Card number with 15 digits should be invalid (BVA - below)")
        void testCardNumber_tooShort_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithShortCardNumber();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.CARD_NUMBER_INVALID);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.INVALID);
        }

        @Test
        @DisplayName("Card number with 17 digits should be invalid (BVA - above)")
        void testCardNumber_tooLong_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithLongCardNumber();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.CARD_NUMBER_INVALID);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.INVALID);
        }

        @ParameterizedTest(name = "Card number with special characters: {0}")
        @ValueSource(strings = {
                "!£$%^&*()_-+=?@",
                "1234abcd56789012",
                "1234-5678-9012-3456",
                "1234 5678 9012 3456",
                "123456789012345A"
        })
        @DisplayName("Card numbers with non-numeric characters should be invalid")
        void testCardNumber_nonNumeric_returnsInvalid(String cardNumber) {
            Order order = TestDataFactory.createValidOrder();
            order.setCreditCardInformation(new CreditCardInformation(
                    cardNumber, "12/28", "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.CARD_NUMBER_INVALID);
        }

        @ParameterizedTest(name = "Valid card number: {0}")
        @ValueSource(strings = {
                "1234567890123456",
                "0000000000000000",
                "9999999999999999"
        })
        @DisplayName("Valid 16-digit numeric card numbers should pass validation")
        void testCardNumber_valid16Digits_passes(String cardNumber) {
            Order order = TestDataFactory.createValidOrder();
            order.setCreditCardInformation(new CreditCardInformation(
                    cardNumber, "12/28", "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            // If card number is valid, check that validation code is not CARD_NUMBER_INVALID
            assertThat(validated.getOrderValidationCode()).isNotEqualTo(OrderValidationCode.CARD_NUMBER_INVALID);
        }
    }

    // ==================== Expiry Date Validation ====================

    @Nested
    @DisplayName("Expiry Date Validation Tests")
    class ExpiryDateTests {

        @Test
        @DisplayName("Expired card should be invalid")
        void testExpiryDate_expired_returnsInvalid() {
            Order order = new Order(
                    "ABC12345",
                    LocalDate.of(2023, 11, 3),
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    1100,
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "10/22", "123" // Expired
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.EXPIRY_DATE_INVALID);
        }

        @ParameterizedTest(name = "Invalid month format: {0}")
        @ValueSource(strings = {"13/28", "00/28", "34/28", "99/28"})
        @DisplayName("Invalid month in expiry date should be invalid")
        void testExpiryDate_invalidMonth_returnsInvalid(String expiry) {
            Order order = TestDataFactory.createValidOrder();
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", expiry, "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.EXPIRY_DATE_INVALID);
        }

        @ParameterizedTest(name = "Invalid format: {0}")
        @ValueSource(strings = {"1/28", "12/8", "12-28", "12.28", "2028/12", ""})
        @DisplayName("Invalid expiry date format should be invalid")
        void testExpiryDate_invalidFormat_returnsInvalid(String expiry) {
            Order order = TestDataFactory.createValidOrder();
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", expiry, "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.EXPIRY_DATE_INVALID);
        }

        @Test
        @DisplayName("Card expiring in same month as order should be valid (BVA)")
        void testExpiryDate_sameMonthAsOrder_returnsValid() {
            Order order = new Order(
                    "ABC12345",
                    LocalDate.of(2023, 11, 3), // November 2023
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    1100,
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "11/23", "123" // Same month
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            // Card expiring same month should be valid (expires end of month)
            assertThat(validated.getOrderValidationCode()).isNotEqualTo(OrderValidationCode.EXPIRY_DATE_INVALID);
        }
    }

    // ==================== CVV Validation ====================

    @Nested
    @DisplayName("CVV Validation Tests")
    class CvvTests {

        @Test
        @DisplayName("CVV with 2 digits should be invalid (BVA - below)")
        void testCvv_tooShort_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithShortCvv();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.CVV_INVALID);
        }

        @Test
        @DisplayName("CVV with 4 digits should be invalid (BVA - above)")
        void testCvv_tooLong_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithLongCvv();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.CVV_INVALID);
        }

        @ParameterizedTest(name = "Invalid CVV: {0}")
        @ValueSource(strings = {"!£$", "abc", "12a", "1 3", "12-"})
        @DisplayName("CVV with non-numeric characters should be invalid")
        void testCvv_nonNumeric_returnsInvalid(String cvv) {
            Order order = TestDataFactory.createValidOrder();
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "12/28", cvv
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.CVV_INVALID);
        }

        @ParameterizedTest(name = "Valid CVV: {0}")
        @ValueSource(strings = {"000", "123", "999"})
        @DisplayName("Valid 3-digit CVV should pass")
        void testCvv_valid3Digits_passes(String cvv) {
            Order order = TestDataFactory.createValidOrder();
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "12/28", cvv
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isNotEqualTo(OrderValidationCode.CVV_INVALID);
        }
    }

    // ==================== Total Validation ====================

    @Nested
    @DisplayName("Total Price Validation Tests")
    class TotalTests {

        @Test
        @DisplayName("Total missing delivery charge should be invalid")
        void testTotal_missingDeliveryCharge_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithIncorrectTotal();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.TOTAL_INCORRECT);
        }

        @Test
        @DisplayName("Total too high should be invalid")
        void testTotal_tooHigh_returnsInvalid() {
            Order order = new Order(
                    "ABC12345",
                    LocalDate.of(2023, 11, 3),
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    1500, // Should be 1100
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "12/28", "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.TOTAL_INCORRECT);
        }

        @Test
        @DisplayName("Total too low should be invalid")
        void testTotal_tooLow_returnsInvalid() {
            Order order = new Order(
                    "ABC12345",
                    LocalDate.of(2023, 11, 3),
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    900, // Should be 1100
                    new Pizza[]{new Pizza("Margarita", 1000)},
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(
                    "1234567890123456", "12/28", "123"
            ));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.TOTAL_INCORRECT);
        }
    }

    // ==================== Pizza Validation ====================

    @Nested
    @DisplayName("Pizza Validation Tests")
    class PizzaTests {

        @Test
        @DisplayName("Undefined pizza should be invalid")
        void testPizza_undefined_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithUndefinedPizza();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.PIZZA_NOT_DEFINED);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.INVALID);
        }

        @Test
        @DisplayName("5 pizzas should exceed maximum (BVA - above)")
        void testPizza_exceedsMax_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithTooManyPizzas();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.MAX_PIZZA_COUNT_EXCEEDED);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.INVALID);
        }

        @Test
        @DisplayName("Pizzas from multiple restaurants should be invalid")
        void testPizza_multipleRestaurants_returnsInvalid() {
            Order order = TestDataFactory.createOrderWithMultipleRestaurantPizzas();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.PIZZA_FROM_MULTIPLE_RESTAURANTS);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.INVALID);
        }

        @Test
        @DisplayName("Order when restaurant is closed should be invalid")
        void testPizza_restaurantClosed_returnsInvalid() {
            Order order = TestDataFactory.createOrderWhenRestaurantClosed();
            Order validated = orderValidator.validateOrder(order, definedRestaurants);

            assertThat(validated.getOrderValidationCode()).isEqualTo(OrderValidationCode.RESTAURANT_CLOSED);
            assertThat(validated.getOrderStatus()).isEqualTo(OrderStatus.INVALID);
        }
    }

    // ==================== Decision Table Testing ====================

    @Nested
    @DisplayName("Decision Table Tests")
    class DecisionTableTests {

        /**
         * Decision Table for Order Validation:
         * Tests the order of validation checks and ensures priority is correct.
         *
         * | Test Case | Card | Expiry | CVV | Total | Pizza | Restaurant | Expected Code |
         * |-----------|------|--------|-----|-------|-------|------------|---------------|
         * | TC1       | V    | V      | V   | V     | V     | Open       | NO_ERROR      |
         * | TC2       | I    | V      | V   | V     | V     | Open       | CARD_INVALID  |
         * | TC3       | V    | I      | V   | V     | V     | Open       | EXPIRY_INVALID|
         * | TC4       | V    | V      | I   | V     | V     | Open       | CVV_INVALID   |
         * | TC5       | V    | V      | V   | I     | V     | Open       | TOTAL_INCORRECT|
         * | TC6       | V    | V      | V   | V     | I     | Open       | PIZZA_NOT_DEF |
         * | TC7       | V    | V      | V   | V     | V     | Closed     | REST_CLOSED   |
         */
        @ParameterizedTest(name = "{6}")
        @MethodSource("decisionTableProvider")
        @DisplayName("Decision table: validation priority")
        void testDecisionTable(String cardNumber, String expiry, String cvv,
                               int total, String pizzaName, String orderDay,
                               String testDescription, OrderValidationCode expectedCode) {

            LocalDate orderDate = "Friday".equals(orderDay)
                    ? LocalDate.of(2023, 11, 3)  // Friday - Civerinos open
                    : LocalDate.of(2023, 11, 1); // Wednesday - Civerinos closed

            Order order = new Order(
                    "ABC12345",
                    orderDate,
                    OrderStatus.UNDEFINED,
                    OrderValidationCode.UNDEFINED,
                    total,
                    new Pizza[]{new Pizza(pizzaName, 1000)},
                    null
            );
            order.setCreditCardInformation(new CreditCardInformation(cardNumber, expiry, cvv));

            Order validated = orderValidator.validateOrder(order, definedRestaurants);
            assertThat(validated.getOrderValidationCode())
                    .as(testDescription)
                    .isEqualTo(expectedCode);
        }

        static Stream<Arguments> decisionTableProvider() {
            return Stream.of(
                    // All valid
                    Arguments.of("1234567890123456", "12/28", "123", 1100, "Margarita", "Friday",
                            "TC1: All valid", OrderValidationCode.NO_ERROR),
                    // Invalid card number (first check)
                    Arguments.of("12345", "12/28", "123", 1100, "Margarita", "Friday",
                            "TC2: Invalid card", OrderValidationCode.CARD_NUMBER_INVALID),
                    // Invalid expiry (second check)
                    Arguments.of("1234567890123456", "10/20", "123", 1100, "Margarita", "Friday",
                            "TC3: Invalid expiry", OrderValidationCode.EXPIRY_DATE_INVALID),
                    // Invalid CVV (third check)
                    Arguments.of("1234567890123456", "12/28", "12", 1100, "Margarita", "Friday",
                            "TC4: Invalid CVV", OrderValidationCode.CVV_INVALID),
                    // Invalid total (fourth check)
                    Arguments.of("1234567890123456", "12/28", "123", 1000, "Margarita", "Friday",
                            "TC5: Invalid total", OrderValidationCode.TOTAL_INCORRECT),
                    // Undefined pizza (fifth check)
                    Arguments.of("1234567890123456", "12/28", "123", 1100, "NonExistentPizza", "Friday",
                            "TC6: Undefined pizza", OrderValidationCode.PIZZA_NOT_DEFINED),
                    // Restaurant closed (sixth check)
                    Arguments.of("1234567890123456", "12/28", "123", 1100, "Margarita", "Wednesday",
                            "TC7: Restaurant closed", OrderValidationCode.RESTAURANT_CLOSED)
            );
        }
    }

    // ==================== getRestaurant Tests ====================

    @Nested
    @DisplayName("getRestaurant() Tests")
    class GetRestaurantTests {

        @Test
        @DisplayName("Should return correct restaurant for valid order")
        void testGetRestaurant_validOrder_returnsCorrectRestaurant() {
            Order order = TestDataFactory.createValidOrder();
            orderValidator.validateOrder(order, definedRestaurants);

            Restaurant restaurant = orderValidator.getRestaurant(order, definedRestaurants);

            assertThat(restaurant).isNotNull();
            assertThat(restaurant.name()).isEqualTo("Civerinos Slice");
        }

        @Test
        @DisplayName("Should return null for order with undefined pizza")
        void testGetRestaurant_undefinedPizza_returnsNull() {
            Order order = TestDataFactory.createOrderWithUndefinedPizza();

            Restaurant restaurant = orderValidator.getRestaurant(order, definedRestaurants);

            assertThat(restaurant).isNull();
        }
    }
}
