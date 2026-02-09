package uk.ac.ed.inf.restClient;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import uk.ac.ed.inf.ilp.data.Order;
import uk.ac.ed.inf.ilp.data.Restaurant;
import uk.ac.ed.inf.ilp.data.NamedRegion;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URL;

/**
 * RestClient class to get essential data from Rest Service.
 */
public class RestClient {

    private static final Logger logger = LoggerFactory.getLogger(RestClient.class);

    /**
     * String representing base URL for the Rest Service.
     */
    private final String baseURL;

    /**
     * String representing the order date.
     */
    private final String orderDate;

    /**
     * ObjectMapper for converting JSON to Java objects.
     */
    private ObjectMapper mapper = new ObjectMapper();

    /**
     * Constructor for RestClient
     *
     * @param baseURL   String representing base URL for the Rest Service.
     * @param orderDate String representing the order date.
     */
    public RestClient(String baseURL, String orderDate) {
        this.baseURL = baseURL;
        this.orderDate = orderDate;
    }

    /**
     * Retrieves a list of Restaurants from the given base URL.
     * Sends a request to the given base URL to get a list of Restaurants.
     *
     * @return An array of Restaurant records representing the retrieved Restaurants.
     * @throws RuntimeException if an IOException occurs during the process.
     */
    public Restaurant[] getRestaurants(){
        long startTime = System.currentTimeMillis();
        logger.debug("Fetching restaurants from {}/restaurants", baseURL);

        Restaurant[] restaurant_list = {};

        // read in restaurants.
        try {

            restaurant_list = mapper.readValue(new URL(baseURL + "/restaurants"), Restaurant[].class);
            long duration = System.currentTimeMillis() - startTime;
            logger.info("Successfully fetched {} restaurants in {}ms", restaurant_list.length, duration);

        } catch (IOException e) {
            logger.error("Failed to fetch restaurants from {}: {}", baseURL, e.getMessage());
            System.err.println("Cannot get restaurants from the Rest Service. Please enter the correct base URL.");
            System.exit(1);
        }

        return restaurant_list;
    }

    /**
     * Retrieves a list of Orders from the given base URL and orderDate.
     * Sends a request to the given base URL to get a list of Orders on a specific date.
     *
     * @return An array of Order classes representing the retrieved Orders for that date.
     * @throws RuntimeException if an IOException occurs during the process.
     */
    public Order[] getOrdersOnDate(){
        long startTime = System.currentTimeMillis();
        logger.debug("Fetching orders for date {} from {}", orderDate, baseURL);

        // needed for reading in orders on a given date.
        mapper.registerModule(new JavaTimeModule());
        Order[] ordersOnDate = {};

        // read in orders on the given date.
        try {
            ordersOnDate = mapper.readValue(new URL(baseURL + "/orders" + "/" + orderDate), Order[].class);
            long duration = System.currentTimeMillis() - startTime;
            logger.info("Successfully fetched {} orders for date {} in {}ms", ordersOnDate.length, orderDate, duration);

        } catch (IOException e) {
            logger.error("Failed to fetch orders for date {}: {}", orderDate, e.getMessage());
            System.err.println("Cannot get orders on the given date from the Rest Service. Please enter the correct base URL.");
            System.exit(1);


        }

        return ordersOnDate;

    }

    /**
     * Retrieves the NamedRegion central area from the given base URL.
     * Sends a request to the given base URL to get a NamedRegion record for central area.
     * The NamedRegion record holds the LngLat coordinates of the centralArea.
     *
     * @return A NamedRegion record that includes the LngLat coordinates of the central area.
     * @throws RuntimeException if an IOException occurs during the process.
     */
    public NamedRegion getCentralArea(){
        long startTime = System.currentTimeMillis();
        logger.debug("Fetching central area from {}/centralArea", baseURL);

        NamedRegion centralArea = null;

        // read in centralArea on the given date.
        try {
            centralArea = mapper.readValue(new URL(baseURL + "/centralArea"), NamedRegion.class);
            long duration = System.currentTimeMillis() - startTime;
            logger.info("Successfully fetched central area in {}ms", duration);

        } catch (IOException e) {
            logger.error("Failed to fetch central area: {}", e.getMessage());
            System.err.println("Cannot get central area from the Rest Service. Please enter the correct base URL.");
            System.exit(1);
        }

        return centralArea;
    }

    /**
     * Retrieves NamedRegion no-fly-zones from the given base URL.
     * Sends a request to the given base URL to get an array of NamedRegion records for the zones the drone is not
     * allowed to fly in. The NamedRegion records hold the LngLat coordinates of each of these areas.
     *
     * @return An array of NamedRegion records that includes LngLat coordinates of each no-fly-zone.
     * @throws RuntimeException if an IOException occurs during the process.
     */
    public NamedRegion[] getNoFlyZones(){
        long startTime = System.currentTimeMillis();
        logger.debug("Fetching no-fly zones from {}/noFlyZones", baseURL);

        NamedRegion[] noFlyZones = {};

        // read in no-fly zones.
        try {
            noFlyZones = mapper.readValue(new URL(baseURL + "/noFlyZones"), NamedRegion[].class);
            long duration = System.currentTimeMillis() - startTime;
            logger.info("Successfully fetched {} no-fly zones in {}ms", noFlyZones.length, duration);

        } catch (IOException e) {
            logger.error("Failed to fetch no-fly zones: {}", e.getMessage());
            System.err.println("Cannot get the no-fly zones from the Rest Service. Please enter the correct base URL.");
            System.exit(1);
        }

        return noFlyZones;
    }

    public boolean getIsAlive(){

        try {
            return mapper.readValue(new URL(baseURL + "/isAlive"), boolean.class);

        } catch (IOException e) {

            System.err.println("Cannot get the no-fly zones from the Rest Service. Please enter the correct base URL.");
            System.exit(1);
        }

        return false;

    }
}
