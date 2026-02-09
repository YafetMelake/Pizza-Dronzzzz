package uk.ac.ed.inf.fixtures;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.github.tomakehurst.wiremock.http.Fault;

import static com.github.tomakehurst.wiremock.client.WireMock.*;

/**
 * Utility class for setting up WireMock server with predefined stubs.
 * Provides methods to configure mock responses for the REST API endpoints.
 */
public class WireMockFixtures {

    /**
     * Creates and configures a WireMock server with standard endpoint stubs.
     *
     * @return A configured WireMockServer instance (not started)
     */
    public static WireMockServer createServer() {
        WireMockServer server = new WireMockServer(WireMockConfiguration.options()
                .dynamicPort()
                .usingFilesUnderClasspath("wiremock"));
        return server;
    }

    /**
     * Creates a WireMock server on a specific port.
     *
     * @param port The port number to use
     * @return A configured WireMockServer instance
     */
    public static WireMockServer createServer(int port) {
        WireMockServer server = new WireMockServer(WireMockConfiguration.options()
                .port(port)
                .usingFilesUnderClasspath("wiremock"));
        return server;
    }

    /**
     * Sets up standard stubs for all REST API endpoints.
     *
     * @param server The WireMock server to configure
     */
    public static void setupStandardStubs(WireMockServer server) {
        setupRestaurantsStub(server);
        setupOrdersStub(server, "2023-09-01");
        setupCentralAreaStub(server);
        setupNoFlyZonesStub(server);
        setupIsAliveStub(server);
    }

    /**
     * Sets up the /restaurants endpoint stub.
     */
    public static void setupRestaurantsStub(WireMockServer server) {
        server.stubFor(get(urlEqualTo("/restaurants"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("restaurants.json")));
    }

    /**
     * Sets up the /orders/{date} endpoint stub.
     */
    public static void setupOrdersStub(WireMockServer server, String date) {
        server.stubFor(get(urlEqualTo("/orders/" + date))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("orders-" + date + ".json")));
    }

    /**
     * Sets up the /centralArea endpoint stub.
     */
    public static void setupCentralAreaStub(WireMockServer server) {
        server.stubFor(get(urlEqualTo("/centralArea"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("centralArea.json")));
    }

    /**
     * Sets up the /noFlyZones endpoint stub.
     */
    public static void setupNoFlyZonesStub(WireMockServer server) {
        server.stubFor(get(urlEqualTo("/noFlyZones"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("noFlyZones.json")));
    }

    /**
     * Sets up the /isAlive endpoint stub.
     */
    public static void setupIsAliveStub(WireMockServer server) {
        server.stubFor(get(urlEqualTo("/isAlive"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("true")));
    }

    /**
     * Configures a stub to return a 500 Internal Server Error.
     */
    public static void stubServerError(WireMockServer server, String endpoint) {
        server.stubFor(get(urlEqualTo(endpoint))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));
    }

    /**
     * Configures a stub to simulate a network error (connection reset).
     */
    public static void stubNetworkError(WireMockServer server, String endpoint) {
        server.stubFor(get(urlEqualTo(endpoint))
                .willReturn(aResponse()
                        .withFault(Fault.CONNECTION_RESET_BY_PEER)));
    }

    /**
     * Configures a stub to simulate a slow response.
     */
    public static void stubSlowResponse(WireMockServer server, String endpoint, int delayMs) {
        server.stubFor(get(urlEqualTo(endpoint))
                .willReturn(aResponse()
                        .withFixedDelay(delayMs)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{}")));
    }

    /**
     * Configures a stub to return a 404 Not Found.
     */
    public static void stubNotFound(WireMockServer server, String endpoint) {
        server.stubFor(get(urlEqualTo(endpoint))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withBody("Not Found")));
    }

    /**
     * Configures a stub to return malformed JSON.
     */
    public static void stubMalformedJson(WireMockServer server, String endpoint) {
        server.stubFor(get(urlEqualTo(endpoint))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{invalid json")));
    }

    /**
     * Resets all stubs on the server.
     */
    public static void resetStubs(WireMockServer server) {
        server.resetAll();
    }
}
