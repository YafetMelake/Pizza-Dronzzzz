package com.pizzadronz.api.controller;
import java.time.*;
import java.time.format.*;
import java.util.*;


import com.pizzadronz.api.model.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import com.pizzadronz.api.enums.OrderValidationCode;
import com.pizzadronz.api.enums.OrderStatus;
import org.springframework.web.client.*;


@RestController
public class UserController {

    //Task 1: uuid (GET) in the correct plain format. e.g. s1234567
    @GetMapping("/uuid")
    public String getUUID() {
        return "s2169643";

    }

    //Task 2: Euclidean distance between position1 and position2
    @PostMapping("/distanceTo")
    public ResponseEntity<Double> getDistanceTo(@RequestBody LngLatRequest request) {

        if (isInvalidRequest(request)) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }

        double distance = distanceBetweenPos(request.getPosition1(), request.getPosition2());

        return ResponseEntity.ok(distance);
    }

    //Task 3: Checking if distance between 2 positions is < 0.00015

    @PostMapping("/isCloseTo")
    public ResponseEntity<Boolean> isCloseTo(@RequestBody LngLatRequest request) {

        if (isInvalidRequest(request)) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }

        double distance = distanceBetweenPos(request.getPosition1(), request.getPosition2());

        return ResponseEntity.ok(distance < 0.00015);
    }

    // Task 4: returning the next position for a start position and an angle
    @PostMapping("/nextPosition")
    public ResponseEntity<Position> nextPosition(@RequestBody NextPosition request) {

         Double angle = request.getAngle();
         Position startPosition = request.getStart();

        //divide by 22.5 as drone can only travel in the 16 major compass directions
        if (angle == null || startPosition == null || startPosition.getLng() == null ||
                startPosition.getLat() == null || !isValidCoordinate(startPosition) ||
                angle % 22.5 != 0 || angle > 360 || angle < 0) {
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }

        double angleInRadians = Math.toRadians(angle);
        double travelDistance = 0.00015;

        double nextLng = startPosition.getLng() + travelDistance * Math.cos(angleInRadians);
        double nextLat = startPosition.getLat() + travelDistance * Math.sin(angleInRadians);

        Position nextPosition = new Position(nextLng, nextLat);

        return ResponseEntity.ok(nextPosition);

    }

    //Task 5: check if position given is in the region of the polygon

    @PostMapping("/isInRegion")
    public ResponseEntity<Boolean> isInRegion(@RequestBody InRegionRequest request) {

        Position position = request.getPosition();
        Region region = request.getRegion();
        List<Position> vertices = region.getVertices();
        int sides = vertices.size();
        String name = region.getName();

        if (sides < 3 || position == null || vertices.isEmpty() || position.getLng() == null
                || position.getLat() == null || !isValidCoordinate(position) ||
                name == null || name.isEmpty() || vertices.isEmpty()){

            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }

        // Check if the borders are valid and ensure none of the border positions are null
        for (Position border : vertices) {
            if (!isValidCoordinate(border)) {
                return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
            }
        }

        // Ray-casting algorithm
        boolean isInside = false;
        for (int i = 0, j = sides - 1; i < sides; j = i++) {
            Position vertex1 = vertices.get(i);
            Position vertex2 = vertices.get(j);

            // Avoid division by zero if latitudes are the same
            if (vertex2.getLat().equals(vertex1.getLat())) {
                continue;
            }

            if ((vertex1.getLat() > position.getLat()) != (vertex2.getLat() > position.getLat()) &&
                    (position.getLng() < (vertex2.getLng() - vertex1.getLng()) * (position.getLat() - vertex1.getLat()) /
                            (vertex2.getLat() - vertex1.getLat()) + vertex1.getLng())) {
                isInside = !isInside;
            }
        }

        return ResponseEntity.ok(isInside);
    }

    //Task 6: Validate Orders
    @PostMapping("/validateOrder")
    public ResponseEntity<OrderValidationResult> validateOrder(@RequestBody Order order) {
        OrderValidationResult result = new OrderValidationResult();

        // Fetch restaurant data
        List<Restaurant> restaurants = fetchRestaurants();

        // Validate card number
        if (order.getCreditCardInformation().getCreditCardNumber().length() != 16) {
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.CARD_NUMBER_INVALID.name());
            return ResponseEntity.ok(result);
        }

        // Validate CVV
        if (!order.getCreditCardInformation().getCvv().matches("\\d{3}")) { // Ensure CVV is exactly 3 numeric digits
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.CVV_INVALID.name());
            return ResponseEntity.ok(result);
        }


        // Validate expiry date format and check if it's expired
        String expiry = order.getCreditCardInformation().getCreditCardExpiry();
        if (!expiry.matches("(0[1-9]|1[0-2])/\\d{2}")) { // Ensure MM/yy format
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.EXPIRY_DATE_INVALID.name());
            return ResponseEntity.ok(result);
        }

        // Parse expiry date
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/yy");
        YearMonth expiryDate = YearMonth.parse(expiry, formatter);
        YearMonth currentDate = YearMonth.now();

        if (expiryDate.isBefore(currentDate)) { // Check if the card is expired
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.EXPIRY_DATE_INVALID.name());
            return ResponseEntity.ok(result);
        }

        // Validate if the order is empty
        if (order.getPizzasInOrder() == null || order.getPizzasInOrder().isEmpty()) {
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.EMPTY_ORDER.name());
            return ResponseEntity.ok(result);
        }

        // Validate pizza prices and check restaurant prefix
        String restaurantPrefix = null;
        for (Pizza pizza : order.getPizzasInOrder()) {
            if (!pizza.getName().matches("R\\d+: .*")) { // Ensure pizza has a valid prefix
                result.setOrderStatus(OrderStatus.INVALID.name());
                result.setOrderValidationCode(OrderValidationCode.PIZZA_NOT_DEFINED.name());
                return ResponseEntity.ok(result);
            }

            // Validate pizza price with restaurant menu
            boolean priceValid = restaurants.stream()
                    .flatMap(restaurant -> restaurant.getMenu().stream())
                    .anyMatch(menuPizza -> menuPizza.getName().equals(pizza.getName()) &&
                            menuPizza.getPriceInPence() == pizza.getPriceInPence());

            if (!priceValid) {
                result.setOrderStatus(OrderStatus.INVALID.name());
                result.setOrderValidationCode(OrderValidationCode.PRICE_FOR_PIZZA_INVALID.name());
                return ResponseEntity.ok(result);
            }

            if (restaurantPrefix == null) {
                restaurantPrefix = pizza.getName().split(":")[0].trim();
            } else if (!pizza.getName().startsWith(restaurantPrefix + ":")) {
                result.setOrderStatus(OrderStatus.INVALID.name());
                result.setOrderValidationCode(OrderValidationCode.PIZZA_FROM_MULTIPLE_RESTAURANTS.name());
                return ResponseEntity.ok(result);
            }
        }

        // Validate if the restaurant is open on the order day
        DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String orderDay = LocalDate.parse(order.getOrderDate(), dateFormatter).getDayOfWeek().name();

        String finalRestaurantPrefix = restaurantPrefix;
        boolean isOpen = restaurants.stream()
                .filter(restaurant -> restaurant.getMenu().stream()
                        .anyMatch(pizza -> pizza.getName().startsWith(finalRestaurantPrefix + ":")))
                .anyMatch(restaurant -> restaurant.getOpeningDays().contains(orderDay));

        if (!isOpen) {
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.RESTAURANT_CLOSED.name());
            return ResponseEntity.ok(result);
        }

        // Validate total price (including delivery charge)
        int calculatedTotal = order.getPizzasInOrder().stream()
                .mapToInt(Pizza::getPriceInPence)
                .sum() + 100; // Add 100 pence delivery charge
        if (calculatedTotal != order.getPriceTotalInPence()) {
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.TOTAL_INCORRECT.name());
            return ResponseEntity.ok(result);
        }

        // Validate pizza count
        if (order.getPizzasInOrder().size() > 4) {
            result.setOrderStatus(OrderStatus.INVALID.name());
            result.setOrderValidationCode(OrderValidationCode.MAX_PIZZA_COUNT_EXCEEDED.name());
            return ResponseEntity.ok(result);
        }

        // If no errors, the order is valid
        result.setOrderStatus(OrderStatus.VALID.name());
        result.setOrderValidationCode(OrderValidationCode.NO_ERROR.name());
        return ResponseEntity.ok(result);
    }

//////////////////////////////////////////////////////////////////////////////////////////////////////////////
    // Helper methods to calculate distances between positions to reduce duplication
    // and check validity of the json parameters for testing

    private double distanceBetweenPos(Position position1, Position position2){
        return Math.sqrt(Math.pow(position1.getLng() - position2.getLng(), 2) +
                Math.pow(position1.getLat() - position2.getLat(), 2));
    }

    //valid coordinate checker in order to return 200 (Ok) or 400 (Bad) Http Request
    private boolean isValidCoordinate(Position position){
        if (position == null || position.getLng() == null || position.getLat() == null) {
            return false;
        }

        if (position.getLng() >= 180 || position.getLng() < -180) {
            return false;
        }
        return !(position.getLat() > 90) && !(position.getLat() < -90);
    }

    private boolean isInvalidRequest(LngLatRequest request) {
        return request == null ||
                request.getPosition1() == null ||
                request.getPosition2() == null ||
                !isValidCoordinate(request.getPosition1()) ||
                !isValidCoordinate(request.getPosition2());
    }

    //to fetch the restaurant data
    private List<Restaurant> fetchRestaurants() {
        RestTemplate restTemplate = new RestTemplate();
        String url = "https://ilp-rest-2024.azurewebsites.net/restaurants";

        try {
            ResponseEntity<Restaurant[]> response = restTemplate.getForEntity(url, Restaurant[].class);
            return Arrays.asList(response.getBody());
        } catch (Exception e) {
            throw new RuntimeException("Failed to fetch restaurant data", e);
        }
    }

    private boolean isRestaurantOpen(String restaurantPrefix, String orderDate, List<Restaurant> restaurants) {
        // Parse the order date in yyyy-MM-dd format
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        String orderDay = LocalDate.parse(orderDate, formatter).getDayOfWeek().name(); // Extract day of the week

        // Check if the restaurant serving the pizza is open on the given day
        return restaurants.stream()
                .filter(restaurant -> restaurant.getMenu().stream()
                        .anyMatch(pizza -> pizza.getName().startsWith(restaurantPrefix + ":")))
                .anyMatch(restaurant -> restaurant.getOpeningDays().contains(orderDay));
    }

    private boolean isValidOrder(Order order) {
        // Check if the order is null or missing required fields
        if (order == null || order.getPizzasInOrder() == null || order.getPizzasInOrder().isEmpty()) {
            return false;
        }

        // Additional validation logic (reuse existing validateOrder logic if needed)
        return true;
    }

    private List<Region> fetchNoFlyZones() {
        RestTemplate restTemplate = new RestTemplate();
        String url = "https://ilp-rest-2024.azurewebsites.net/noFlyZones";

        ResponseEntity<Region[]> response = restTemplate.getForEntity(url, Region[].class);
        return Arrays.asList(response.getBody());
    }

    private Region fetchCentralArea() {
        RestTemplate restTemplate = new RestTemplate();
        String url = "https://ilp-rest-2024.azurewebsites.net/centralArea";

        ResponseEntity<Region> response = restTemplate.getForEntity(url, Region.class);
        return response.getBody();
    }

    private Position getRestaurantLocation(Order order) {
        String restaurantPrefix = order.getPizzasInOrder().get(0).getName().split(":")[0].trim();

        List<Restaurant> restaurants = fetchRestaurants();
        for (Restaurant restaurant : restaurants) {
            if (restaurant.getMenu().stream()
                    .anyMatch(pizza -> pizza.getName().startsWith(restaurantPrefix + ":"))) {
                return new Position(
                        restaurant.getLocation().getLng(),
                        restaurant.getLocation().getLat()
                );
            }
        }

        throw new RuntimeException("Restaurant not found for order");
    }

}


