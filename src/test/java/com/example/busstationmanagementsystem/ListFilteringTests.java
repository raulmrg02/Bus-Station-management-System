package com.example.busstationmanagementsystem;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("memory")
class ListFilteringTests {
    @LocalServerPort
    private int port;

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @Test
    void filtersEveryListPageAndKeepsFiltersWhenSorting() throws Exception {
        assertFiltered("/buses?model=Tourismo&capacityMin=49&capacityMax=49&sort=manufactureYear&direction=desc",
                "Mercedes-Benz Tourismo", "Setra S 515 HD");
        assertFiltered("/trips?startTimeFrom=2027-01-01T08%3A00&startTimeTo=2027-01-01T08%3A00",
                "2027-01-01T08:00", "2027-01-02T08:00");
        assertFiltered("/staff?type=driver", "Driver", "TripManager");
        assertFiltered("/passengers?currency=eur", ">EUR<", ">RON<");
        assertFiltered("/stations?city=" + encode("București"), "București", "Brașov");
        assertFiltered("/routes?distanceMin=170&distanceMax=170", ">170<", ">145<");
        assertFiltered("/tickets?seatNumber=01A&priceMin=42.5", ">01A<", ">02A<");
        assertFiltered("/duty-assignments?role=PRIMARY_DRIVER", "PRIMARY_DRIVER", "RESERVE_DRIVER");
    }

    private void assertFiltered(String path, String expected, String excluded) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode(), path);
        String tableBody = response.body().split("<tbody>", 2)[1].split("</tbody>", 2)[0];
        assertTrue(tableBody.contains(expected), path);
        assertFalse(tableBody.contains(excluded), path);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
