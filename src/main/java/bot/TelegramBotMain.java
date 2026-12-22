package bot;

import controller.TelegramBotController;
import core.City;
import core.FuelStation;
import model.Model;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import parser.JsonStationParser;
import parser.StationParser;
import storage.FuelStationStorage;
import storage.Storage;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class TelegramBotMain {

    private record CitySource(City city, String path) {}

    public static void main(String[] args) throws Exception {
        //This is a legacy Main for telegram. In actual version uses --telegram / --tg.
        //Will be deleted after testing
        String token = System.getenv("TELEGRAM_BOT_TOKEN");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("Укажите токен бота в переменной окружения TELEGRAM_BOT_TOKEN");
        }
        List<CitySource> sources = List.of(
                new CitySource(new City("ekb", "Екатеринбург"), "src/main/resources/ekbFinal.geojson"),
                new CitySource(new City("perm", "Пермь"), "src/main/resources/permFinal.geojson"),
                new CitySource(new City("kazan", "Казань"), "src/main/resources/kazanFinal.geojson"),
                new CitySource(new City("chelyab", "Челябинск"), "src/main/resources/chelyabFinal.geojson"),
                new CitySource(new City("spb", "Санкт-Петербург"), "src/main/resources/spbFinal.geojson"),
                new CitySource(new City("ufa", "Уфа"), "src/main/resources/ufaFinal.geojson"),
                new CitySource(new City("nvs", "Новосибирск"), "src/main/resources/nvsFinal.geojson"),
                new CitySource(new City("izhevsk", "Ижевск"), "src/main/resources/izhevskFinal.geojson"),
                new CitySource(new City("krs", "Красноярск"), "src/main/resources/krsFinal.geojson"),
                new CitySource(new City("krasnodar", "Краснодар"), "src/main/resources/krasnodarFinal.geojson"),
                new CitySource(new City("samara", "Самара"), "src/main/resources/samaraFinal.geojson"),
                new CitySource(new City("omsk", "Омск"), "src/main/resources/omskFinal.geojson"),
                new CitySource(new City("rostov", "Ростов-на-Дону"), "src/main/resources/rostovFinal.geojson"),
                new CitySource(new City("voronezh", "Воронеж"), "src/main/resources/voronezhFinal.geojson"),
                new CitySource(new City("volga", "Волгоград"), "src/main/resources/volgaFinal.geojson"),
                new CitySource(new City("tumen", "Тюмень"), "src/main/resources/tumenFinal.geojson"),
                new CitySource(new City("saratov", "Саратов"), "src/main/resources/saratovFinal.geojson"),
                new CitySource(new City("novgorod", "Нижний Новгород"), "src/main/resources/novgorodFinal.geojson"),
                new CitySource(new City("msk", "Москва"), "src/main/resources/mskFinal.geojson")
        );

        List<FuelStation> allStations = new ArrayList<>();
        for (CitySource source : sources) {
            StationParser parser = new JsonStationParser(source.city());
            allStations.addAll(parser.parse(Path.of(source.path)));
        }
        Storage storage = new FuelStationStorage(allStations);
        Model model = new Model(storage);

        TelegramBotsLongPollingApplication botsApplication = new TelegramBotsLongPollingApplication();
        botsApplication.registerBot(token, new TelegramBotController(model, token));
    }
}