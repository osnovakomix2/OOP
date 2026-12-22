package sync;

import com.google.gson.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;

public final class DataAppender {
    private static final String USER_AGENT = "OilBot/1.0";
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private record Address(String district, String street, String house) {}

    public JsonObject fill(JsonObject data) throws InterruptedException {
        JsonArray jsonStations = data.getAsJsonArray("features");
        System.out.println("Заправок в выгрузке: " + jsonStations.size());

        for (int i = 0; i < jsonStations.size(); ++i) {
            JsonObject jsonStation = jsonStations.get(i).getAsJsonObject();
            JsonObject jsonProperties = jsonStation.getAsJsonObject("properties");
            JsonObject jsonPoint = jsonStation.getAsJsonObject("geometry");
            boolean hasStreet = jsonProperties.has("addr:street");
            boolean hasHouse = jsonProperties.has("addr:housenumber");
            boolean hasDistrict = jsonProperties.has("addr:district");

            if (hasStreet && hasHouse && hasDistrict) {
                continue;
            }

            JsonArray coords = jsonPoint.getAsJsonArray("coordinates");
            double lon = coords.get(0).getAsDouble();
            double lat = coords.get(1).getAsDouble();
            var addressByPoint = requestAddress(lon, lat);
            if (!hasDistrict && addressByPoint.district() != null) {
                jsonProperties.addProperty("addr:district", addressByPoint.district());
            }
            if (!hasStreet && addressByPoint.street() != null) {
                jsonProperties.addProperty("addr:street", addressByPoint.street());
            }
            if (!hasHouse && addressByPoint.house() != null) {
                jsonProperties.addProperty("addr:housenumber", addressByPoint.house());
            }
            String name = jsonProperties.has("name") ? jsonProperties.get("name").getAsString() : "АЗС";
            System.out.printf("[%d/%d] %s -> %s, %s (%s)%n",
                    (i + 1), jsonStations.size(), name,
                    jsonProperties.get("addr:street"),
                    jsonProperties.get("addr:housenumber"),
                    jsonProperties.get("addr:district"));
            Thread.sleep(1000);
        }
        return data;
    }

    private Address requestAddress(double lon, double lat) {
        String url = String.format(Locale.US,
                "https://nominatim.openstreetmap.org/reverse?lat=%.6f&lon=%.6f&format=jsonv2&accept-language=ru",
                lat, lon);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(10))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
                if (json.has("address")) {
                    JsonObject addr = json.getAsJsonObject("address");
                    String district = getField(addr, "city_district",
                            getField(addr, "suburb",
                                    getField(addr, "borough",
                                            getField(addr, "district", "Не указан"))));
                    String street = getField(addr, "road", "Не указана");
                    String house = getField(addr, "house_number", "-");
                    return new Address(district, street, house);
                }
            }
            else {
                System.err.println("Nominatim reverse HTTP " + response.statusCode() + " для " + lat + "," + lon);
            }
        }
        catch (Exception e) {
            System.err.println("Ошибка запроса адреса (" + lat + "," + lon + "): " + e.getMessage());
        }
        return new Address("Не указан", "Не указана", "-");
    }

    private String getField(JsonObject obj, String key, String defaultVal) {
        if (obj.has(key) && !obj.get(key).isJsonNull()) {
            return obj.get(key).getAsString();
        }
        return defaultVal;
    }
}