package com.pizzadronz.api.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pizzadronz.api.model.CreditCardInformation;
import com.pizzadronz.api.model.InRegionRequest;
import com.pizzadronz.api.model.LngLatRequest;
import com.pizzadronz.api.model.NextPosition;
import com.pizzadronz.api.model.Pizza;
import com.pizzadronz.api.model.Position;
import com.pizzadronz.api.model.Region;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.hamcrest.Matchers.closeTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for UserController REST API endpoints.
 * Uses standalone MockMvc for testing without Spring application context.
 */
@DisplayName("UserController REST API Tests")
class UserControllerTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        UserController userController = new UserController();
        mockMvc = MockMvcBuilders.standaloneSetup(userController).build();
        objectMapper = new ObjectMapper();
    }

    // ==================== GET /uuid Tests ====================

    @Nested
    @DisplayName("GET /uuid Endpoint Tests")
    class UuidEndpointTests {

        @Test
        @DisplayName("Should return student UUID")
        void getUuid_returnsStudentId() throws Exception {
            mockMvc.perform(get("/uuid"))
                    .andExpect(status().isOk())
                    .andExpect(content().string("s2169643"));
        }
    }

    // ==================== POST /distanceTo Tests ====================

    @Nested
    @DisplayName("POST /distanceTo Endpoint Tests")
    class DistanceToEndpointTests {

        @Test
        @DisplayName("Should calculate distance between two valid positions")
        void distanceTo_validPositions_returnsDistance() throws Exception {
            LngLatRequest request = createLngLatRequest(0.0, 0.0, 3.0, 4.0);

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("5.0")); // 3-4-5 triangle
        }

        @Test
        @DisplayName("Should return zero for same position")
        void distanceTo_samePosition_returnsZero() throws Exception {
            LngLatRequest request = createLngLatRequest(10.5, 20.5, 10.5, 20.5);

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("0.0"));
        }

        @Test
        @DisplayName("Should return BAD_REQUEST for null position1")
        void distanceTo_nullPosition1_returnsBadRequest() throws Exception {
            LngLatRequest request = new LngLatRequest();
            request.setPosition1(null);
            request.setPosition2(new Position(0.0, 0.0));

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should return BAD_REQUEST for invalid longitude >= 180")
        void distanceTo_invalidLongitude_returnsBadRequest() throws Exception {
            LngLatRequest request = createLngLatRequest(180.0, 0.0, 0.0, 0.0);

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should return BAD_REQUEST for invalid latitude > 90")
        void distanceTo_invalidLatitude_returnsBadRequest() throws Exception {
            LngLatRequest request = createLngLatRequest(0.0, 91.0, 0.0, 0.0);

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should handle negative coordinates")
        void distanceTo_negativeCoordinates_returnsDistance() throws Exception {
            LngLatRequest request = createLngLatRequest(-3.186874, 55.944494, -3.185, 55.945);

            MvcResult result = mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn();

            double distance = Double.parseDouble(result.getResponse().getContentAsString());
            assertThat(distance).isGreaterThan(0);
        }

        @Test
        @DisplayName("Should return BAD_REQUEST for longitude < -180")
        void distanceTo_longitudeTooSmall_returnsBadRequest() throws Exception {
            LngLatRequest request = createLngLatRequest(-181.0, 0.0, 0.0, 0.0);

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should return BAD_REQUEST for latitude < -90")
        void distanceTo_latitudeTooSmall_returnsBadRequest() throws Exception {
            LngLatRequest request = createLngLatRequest(0.0, -91.0, 0.0, 0.0);

            mockMvc.perform(post("/distanceTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ==================== POST /isCloseTo Tests ====================

    @Nested
    @DisplayName("POST /isCloseTo Endpoint Tests")
    class IsCloseToEndpointTests {

        @Test
        @DisplayName("Should return true for same position")
        void isCloseTo_samePosition_returnsTrue() throws Exception {
            LngLatRequest request = createLngLatRequest(55.944, -3.186, 55.944, -3.186);

            mockMvc.perform(post("/isCloseTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("true"));
        }

        @Test
        @DisplayName("Should return true for distance < 0.00015")
        void isCloseTo_veryClosePositions_returnsTrue() throws Exception {
            // Distance of 0.0001 (less than threshold 0.00015)
            LngLatRequest request = createLngLatRequest(0.0, 0.0, 0.0001, 0.0);

            mockMvc.perform(post("/isCloseTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("true"));
        }

        @Test
        @DisplayName("Should return false for distance >= 0.00015 (BVA)")
        void isCloseTo_exactlyAtThreshold_returnsFalse() throws Exception {
            // Distance of exactly 0.00015
            LngLatRequest request = createLngLatRequest(0.0, 0.0, 0.00015, 0.0);

            mockMvc.perform(post("/isCloseTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("false"));
        }

        @Test
        @DisplayName("Should return false for distant positions")
        void isCloseTo_distantPositions_returnsFalse() throws Exception {
            LngLatRequest request = createLngLatRequest(0.0, 0.0, 1.0, 1.0);

            mockMvc.perform(post("/isCloseTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("false"));
        }

        @Test
        @DisplayName("Should return BAD_REQUEST for null position")
        void isCloseTo_nullPosition_returnsBadRequest() throws Exception {
            LngLatRequest request = new LngLatRequest();
            request.setPosition1(new Position(0.0, 0.0));
            request.setPosition2(null);

            mockMvc.perform(post("/isCloseTo")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ==================== POST /nextPosition Tests ====================

    @Nested
    @DisplayName("POST /nextPosition Endpoint Tests")
    class NextPositionEndpointTests {

        @ParameterizedTest(name = "Angle {0}° should return valid position")
        @ValueSource(doubles = {0, 22.5, 45, 67.5, 90, 112.5, 135, 157.5, 180, 202.5, 225, 247.5, 270, 292.5, 315, 337.5, 360})
        void nextPosition_validAngles_returnsNewPosition(double angle) throws Exception {
            NextPosition request = createNextPositionRequest(0.0, 0.0, angle);

            mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lng").exists())
                    .andExpect(jsonPath("$.lat").exists());
        }

        @Test
        @DisplayName("Angle 0° should move East (positive lng)")
        void nextPosition_angle0_movesEast() throws Exception {
            NextPosition request = createNextPositionRequest(0.0, 0.0, 0.0);

            mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.lng").value(closeTo(0.00015, 0.0000001)))
                    .andExpect(jsonPath("$.lat").value(closeTo(0.0, 0.0000001)));
        }

        @Test
        @DisplayName("Angle 90° should move North (positive lat)")
        void nextPosition_angle90_movesNorth() throws Exception {
            NextPosition request = createNextPositionRequest(0.0, 0.0, 90.0);

            MvcResult result = mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn();

            Position pos = objectMapper.readValue(result.getResponse().getContentAsString(), Position.class);
            assertThat(Math.abs(pos.getLng())).isLessThan(0.00001); // Essentially zero
            assertThat(pos.getLat()).isCloseTo(0.00015, within(0.0000001));
        }

        @Test
        @DisplayName("Angle 180° should move West (negative lng)")
        void nextPosition_angle180_movesWest() throws Exception {
            NextPosition request = createNextPositionRequest(0.0, 0.0, 180.0);

            MvcResult result = mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn();

            Position pos = objectMapper.readValue(result.getResponse().getContentAsString(), Position.class);
            assertThat(pos.getLng()).isCloseTo(-0.00015, within(0.0000001));
            assertThat(Math.abs(pos.getLat())).isLessThan(0.00001); // Essentially zero
        }

        @Test
        @DisplayName("Angle 270° should move South (negative lat)")
        void nextPosition_angle270_movesSouth() throws Exception {
            NextPosition request = createNextPositionRequest(0.0, 0.0, 270.0);

            MvcResult result = mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andReturn();

            Position pos = objectMapper.readValue(result.getResponse().getContentAsString(), Position.class);
            assertThat(Math.abs(pos.getLng())).isLessThan(0.00001); // Essentially zero
            assertThat(pos.getLat()).isCloseTo(-0.00015, within(0.0000001));
        }

        @ParameterizedTest(name = "Invalid angle {0}° should return BAD_REQUEST")
        @ValueSource(doubles = {11.25, 33.75, 100, -45, 400})
        void nextPosition_invalidAngles_returnsBadRequest(double angle) throws Exception {
            NextPosition request = createNextPositionRequest(0.0, 0.0, angle);

            mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Null angle should return BAD_REQUEST")
        void nextPosition_nullAngle_returnsBadRequest() throws Exception {
            NextPosition request = new NextPosition();
            request.setStart(new Position(0.0, 0.0));
            request.setAngle(null);

            mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Null start position should return BAD_REQUEST")
        void nextPosition_nullStart_returnsBadRequest() throws Exception {
            NextPosition request = new NextPosition();
            request.setStart(null);
            request.setAngle(90.0);

            mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Invalid start coordinates should return BAD_REQUEST")
        void nextPosition_invalidStartCoordinates_returnsBadRequest() throws Exception {
            NextPosition request = createNextPositionRequest(200.0, 0.0, 90.0);

            mockMvc.perform(post("/nextPosition")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }
    }

    // ==================== POST /isInRegion Tests ====================

    @Nested
    @DisplayName("POST /isInRegion Endpoint Tests")
    class IsInRegionEndpointTests {

        @Test
        @DisplayName("Point inside rectangle should return true")
        void isInRegion_pointInsideRectangle_returnsTrue() throws Exception {
            InRegionRequest request = createRectangleRegionRequest(
                    5.0, 5.0,  // Point to test
                    0.0, 0.0, 10.0, 0.0, 10.0, 10.0, 0.0, 10.0  // Rectangle vertices
            );

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("true"));
        }

        @Test
        @DisplayName("Point outside rectangle should return false")
        void isInRegion_pointOutsideRectangle_returnsFalse() throws Exception {
            InRegionRequest request = createRectangleRegionRequest(
                    15.0, 15.0,  // Point outside
                    0.0, 0.0, 10.0, 0.0, 10.0, 10.0, 0.0, 10.0
            );

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("false"));
        }

        @Test
        @DisplayName("Point inside triangle should return true")
        void isInRegion_pointInsideTriangle_returnsTrue() throws Exception {
            InRegionRequest request = createTriangleRegionRequest(
                    5.0, 3.0,  // Point inside triangle
                    0.0, 0.0, 10.0, 0.0, 5.0, 10.0  // Triangle vertices
            );

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("true"));
        }

        @Test
        @DisplayName("Point outside triangle should return false")
        void isInRegion_pointOutsideTriangle_returnsFalse() throws Exception {
            InRegionRequest request = createTriangleRegionRequest(
                    0.0, 10.0,  // Point outside triangle
                    0.0, 0.0, 10.0, 0.0, 5.0, 10.0
            );

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("false"));
        }

        @Test
        @DisplayName("Region with less than 3 vertices should return BAD_REQUEST")
        void isInRegion_lessThan3Vertices_returnsBadRequest() throws Exception {
            InRegionRequest request = new InRegionRequest();
            request.setPosition(new Position(5.0, 5.0));
            Region region = new Region();
            region.setName("invalid");
            region.setVertices(Arrays.asList(new Position(0.0, 0.0), new Position(10.0, 0.0)));
            request.setRegion(region);

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Null position should return BAD_REQUEST")
        void isInRegion_nullPosition_returnsBadRequest() throws Exception {
            InRegionRequest request = new InRegionRequest();
            request.setPosition(null);
            Region region = new Region();
            region.setName("test");
            region.setVertices(Arrays.asList(
                    new Position(0.0, 0.0),
                    new Position(10.0, 0.0),
                    new Position(10.0, 10.0)
            ));
            request.setRegion(region);

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Region with null name should return BAD_REQUEST")
        void isInRegion_nullRegionName_returnsBadRequest() throws Exception {
            InRegionRequest request = new InRegionRequest();
            request.setPosition(new Position(5.0, 5.0));
            Region region = new Region();
            region.setName(null);
            region.setVertices(Arrays.asList(
                    new Position(0.0, 0.0),
                    new Position(10.0, 0.0),
                    new Position(10.0, 10.0)
            ));
            request.setRegion(region);

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Region with empty name should return BAD_REQUEST")
        void isInRegion_emptyRegionName_returnsBadRequest() throws Exception {
            InRegionRequest request = new InRegionRequest();
            request.setPosition(new Position(5.0, 5.0));
            Region region = new Region();
            region.setName("");
            region.setVertices(Arrays.asList(
                    new Position(0.0, 0.0),
                    new Position(10.0, 0.0),
                    new Position(10.0, 10.0)
            ));
            request.setRegion(region);

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Invalid vertex coordinates should return BAD_REQUEST")
        void isInRegion_invalidVertexCoordinates_returnsBadRequest() throws Exception {
            InRegionRequest request = new InRegionRequest();
            request.setPosition(new Position(5.0, 5.0));
            Region region = new Region();
            region.setName("test");
            region.setVertices(Arrays.asList(
                    new Position(0.0, 0.0),
                    new Position(200.0, 0.0),  // Invalid longitude
                    new Position(10.0, 10.0)
            ));
            request.setRegion(region);

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Edinburgh central area test - point inside")
        void isInRegion_edinburghCentralArea_pointInside() throws Exception {
            // Approximate Edinburgh central area
            InRegionRequest request = new InRegionRequest();
            request.setPosition(new Position(-3.186874, 55.944494)); // Appleton Tower
            Region region = new Region();
            region.setName("central");
            region.setVertices(Arrays.asList(
                    new Position(-3.192473, 55.946233),
                    new Position(-3.192473, 55.942617),
                    new Position(-3.184319, 55.942617),
                    new Position(-3.184319, 55.946233)
            ));
            request.setRegion(region);

            mockMvc.perform(post("/isInRegion")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(request)))
                    .andExpect(status().isOk())
                    .andExpect(content().string("true"));
        }
    }

    // ==================== POST /validateOrder Tests ====================

    @Nested
    @DisplayName("POST /validateOrder Endpoint Tests")
    class ValidateOrderEndpointTests {

        @Test
        @DisplayName("Order with invalid card number (too short) should be invalid")
        void validateOrder_shortCardNumber_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCreditCardNumber("123456789012345"); // 15 digits

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("CARD_NUMBER_INVALID"));
        }

        @Test
        @DisplayName("Order with invalid card number (too long) should be invalid")
        void validateOrder_longCardNumber_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCreditCardNumber("12345678901234567"); // 17 digits

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("CARD_NUMBER_INVALID"));
        }

        @Test
        @DisplayName("Order with invalid CVV (too short) should be invalid")
        void validateOrder_shortCvv_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCvv("12"); // 2 digits

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("CVV_INVALID"));
        }

        @Test
        @DisplayName("Order with invalid CVV (too long) should be invalid")
        void validateOrder_longCvv_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCvv("1234"); // 4 digits

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("CVV_INVALID"));
        }

        @Test
        @DisplayName("Order with non-numeric CVV should be invalid")
        void validateOrder_nonNumericCvv_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCvv("12a"); // Contains letter

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("CVV_INVALID"));
        }

        @Test
        @DisplayName("Order with invalid expiry format should be invalid")
        void validateOrder_invalidExpiryFormat_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCreditCardExpiry("2025-12"); // Wrong format

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("EXPIRY_DATE_INVALID"));
        }

        @Test
        @DisplayName("Order with expired card should be invalid")
        void validateOrder_expiredCard_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCreditCardExpiry("01/20"); // Expired

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("EXPIRY_DATE_INVALID"));
        }

        @Test
        @DisplayName("Order with invalid month in expiry should be invalid")
        void validateOrder_invalidMonth_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.getCreditCardInformation().setCreditCardExpiry("13/28"); // Invalid month

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("EXPIRY_DATE_INVALID"));
        }

        @Test
        @DisplayName("Order with empty pizza list should be invalid")
        void validateOrder_emptyPizzaList_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.setPizzasInOrder(Arrays.asList()); // Empty

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("EMPTY_ORDER"));
        }

        @Test
        @DisplayName("Order with null pizza list should be invalid")
        void validateOrder_nullPizzaList_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.setPizzasInOrder(null);

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("EMPTY_ORDER"));
        }

        @Test
        @DisplayName("Order with pizza without restaurant prefix should be invalid")
        void validateOrder_pizzaWithoutPrefix_returnsInvalid() throws Exception {
            com.pizzadronz.api.model.Order order = createBasicOrder();
            order.setPizzasInOrder(Arrays.asList(new Pizza("Margarita", 1000))); // No "R1: " prefix

            mockMvc.perform(post("/validateOrder")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(order)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.orderStatus").value("INVALID"))
                    .andExpect(jsonPath("$.orderValidationCode").value("PIZZA_NOT_DEFINED"));
        }
    }

    // ==================== Helper Methods ====================

    private LngLatRequest createLngLatRequest(double lng1, double lat1, double lng2, double lat2) {
        LngLatRequest request = new LngLatRequest();
        request.setPosition1(new Position(lng1, lat1));
        request.setPosition2(new Position(lng2, lat2));
        return request;
    }

    private NextPosition createNextPositionRequest(double lng, double lat, double angle) {
        NextPosition request = new NextPosition();
        request.setStart(new Position(lng, lat));
        request.setAngle(angle);
        return request;
    }

    private InRegionRequest createRectangleRegionRequest(double testLng, double testLat,
                                                          double v1Lng, double v1Lat,
                                                          double v2Lng, double v2Lat,
                                                          double v3Lng, double v3Lat,
                                                          double v4Lng, double v4Lat) {
        InRegionRequest request = new InRegionRequest();
        request.setPosition(new Position(testLng, testLat));
        Region region = new Region();
        region.setName("test-rectangle");
        region.setVertices(Arrays.asList(
                new Position(v1Lng, v1Lat),
                new Position(v2Lng, v2Lat),
                new Position(v3Lng, v3Lat),
                new Position(v4Lng, v4Lat)
        ));
        request.setRegion(region);
        return request;
    }

    private InRegionRequest createTriangleRegionRequest(double testLng, double testLat,
                                                         double v1Lng, double v1Lat,
                                                         double v2Lng, double v2Lat,
                                                         double v3Lng, double v3Lat) {
        InRegionRequest request = new InRegionRequest();
        request.setPosition(new Position(testLng, testLat));
        Region region = new Region();
        region.setName("test-triangle");
        region.setVertices(Arrays.asList(
                new Position(v1Lng, v1Lat),
                new Position(v2Lng, v2Lat),
                new Position(v3Lng, v3Lat)
        ));
        request.setRegion(region);
        return request;
    }

    private com.pizzadronz.api.model.Order createBasicOrder() {
        com.pizzadronz.api.model.Order order = new com.pizzadronz.api.model.Order();
        order.setOrderNo("ABC12345");
        order.setOrderDate("2024-11-15");
        order.setPriceTotalInPence(1100);

        CreditCardInformation cardInfo = new CreditCardInformation();
        cardInfo.setCreditCardNumber("1234567890123456");
        cardInfo.setCreditCardExpiry("12/28");
        cardInfo.setCvv("123");
        order.setCreditCardInformation(cardInfo);

        order.setPizzasInOrder(Arrays.asList(new Pizza("R1: Margarita", 1000)));

        return order;
    }
}
