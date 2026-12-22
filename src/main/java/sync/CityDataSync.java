package sync;

import com.google.gson.*;
import core.City;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public final class CityDataSync {
    private final Path dataDir;
    private final Duration maxAge;
    private final OSMDownloader downloader;
    private final DataAppender appender;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public CityDataSync(Path dataDir, Duration maxAge) {
        this(dataDir, maxAge, new OSMDownloader(), new DataAppender());
    }

    public CityDataSync(Path dataDir, Duration maxAge, OSMDownloader downloader, DataAppender appender) {
        this.dataDir = Objects.requireNonNull(dataDir);
        this.maxAge = Objects.requireNonNull(maxAge);
        this.downloader = Objects.requireNonNull(downloader);
        this.appender = Objects.requireNonNull(appender);
    }

    public Path ensureFreshData(City city) {
        Objects.requireNonNull(city);
        Path rawFile = dataDir.resolve(city.id() + "_raw.geojson");
        Path filledFile = dataDir.resolve(city.id() + "_filled.geojson");
        if (!isUpdateNeeded(filledFile)) {
            return filledFile;
        }
        System.out.println("Данные для города " + city.name() + " отсутствуют или устарели. Обновляю...");
        try {
            Files.createDirectories(dataDir);

            JsonObject raw = downloader.downloadGeoJson(city.name());
            writeAtomically(rawFile, gson.toJson(raw));

            JsonObject filled = appender.fill(raw);
            writeAtomically(filledFile, gson.toJson(filled));

            System.out.println("Готово: " + filledFile);
            return filledFile;
        }
        catch (Exception e) {
            if (Files.exists(filledFile)) {
                System.err.println("Не удалось обновить " + city.name() + " (" + e.getMessage() + "). Беру старую версию.");
                return filledFile;
            }
            throw new RuntimeException("Не удалось подготовить данные для города " + city.name(), e);
        }
    }

    private boolean isUpdateNeeded(Path file) {
        if (Files.notExists(file)) {
            return true;
        }
        try {
            Instant lastModified = Files.getLastModifiedTime(file).toInstant();
            return Instant.now().isAfter(lastModified.plus(maxAge));
        }
        catch (IOException e) {
            return true;
        }
    }

    private void writeAtomically(Path target, String content) throws IOException {
        Path tempFile = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(tempFile, content, StandardCharsets.UTF_8);
        Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING);
    }
}