package sync;

import com.google.gson.*;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class OSMDownloader {
    private static final String USER_AGENT = "OilBot/1.0";
    private static final String OSM_URL = "https://overpass.openstreetmap.fr/api/interpreter";

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public JsonObject downloadGeoJson(String cityName) throws IOException, InterruptedException {
        long osmId = findCityRelationId(cityName);
        Thread.sleep(1000);
        long areaId = 3_600_000_000L + osmId;
        String query = """
                [out:json][timeout:30];
                area(%d)->.searchArea;
                (
                  node["amenity"="fuel"](area.searchArea);
                  way["amenity"="fuel"](area.searchArea);
                );
                out center tags;
                """.formatted(areaId);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(OSM_URL))
                .timeout(Duration.ofSeconds(35))
                .header("User-Agent", USER_AGENT)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("data=" + URLEncoder.encode(query, StandardCharsets.UTF_8)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Overpass FR HTTP " + response.statusCode());
        }
        JsonObject overpassJson = JsonParser.parseString(response.body()).getAsJsonObject();
        return convertRawToGeoJson(overpassJson);
    }

    private long findCityRelationId(String cityName) throws IOException, InterruptedException {
        String url = "https://nominatim.openstreetmap.org/search?q="
                + URLEncoder.encode(cityName, StandardCharsets.UTF_8)
                + "&format=jsonv2&limit=5&accept-language=ru";

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("User-Agent", USER_AGENT)
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Nominatim HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonArray results = JsonParser.parseString(response.body()).getAsJsonArray();
        for (JsonElement element : results) {
            JsonObject obj = element.getAsJsonObject();
            if ("relation".equals(obj.get("osm_type").getAsString())) {
                long osmId = obj.get("osm_id").getAsLong();
                String displayName = obj.has("display_name") ? obj.get("display_name").getAsString() : cityName;
                System.out.println("Найден город: " + displayName + " (relation/" + osmId + ")");
                return osmId;
            }
        }
        throw new IOException("В Nominatim не найден relation для города: " + cityName);
    }

    private JsonObject convertRawToGeoJson(JsonObject overpassJson) {
        JsonArray features = new JsonArray();
        for (JsonElement el : overpassJson.getAsJsonArray("elements")) {
            JsonObject elem = el.getAsJsonObject();
            double lat;
            double lon;
            if (elem.has("lat") && elem.has("lon")) {
                lat = elem.get("lat").getAsDouble();
                lon = elem.get("lon").getAsDouble();
            }
            else if (elem.has("center")) {
                JsonObject center = elem.getAsJsonObject("center");
                lat = center.get("lat").getAsDouble();
                lon = center.get("lon").getAsDouble();
            }
            else {
                continue;
            }
            JsonArray coords = new JsonArray();
            coords.add(lon);
            coords.add(lat);
            JsonObject geometry = new JsonObject();
            geometry.addProperty("type", "Point");
            geometry.add("coordinates", coords);
            JsonObject properties = elem.has("tags") ?
                    elem.getAsJsonObject("tags").deepCopy() : new JsonObject();

            JsonObject feature = new JsonObject();
            feature.addProperty("type", "Feature");
            feature.addProperty("id", elem.get("type").getAsString() + "/" + elem.get("id").getAsLong());
            feature.add("properties", properties);
            feature.add("geometry", geometry);
            features.add(feature);
        }
        JsonObject collection = new JsonObject();
        collection.addProperty("type", "FeatureCollection");
        collection.add("features", features);
        return collection;
    }
}