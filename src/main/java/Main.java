import controller.ConsoleController;
import controller.Controller;
import controller.TelegramBotController;
import core.City;
import core.FuelStation;
import model.Model;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import parser.JsonStationParser;
import parser.StationParser;
import storage.SqliteStorage;
import sync.CityDataSync;
import view.ConsoleView;
import view.View;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Main {
    public static void main(String[] args) throws Exception {
        List<City> cities = List.of(
                new City("ekb", "Екатеринбург"),
                new City("perm", "Пермь"),
                new City("kazan", "Казань"),
                new City("chelyab", "Челябинск"),
                new City("spb", "Санкт-Петербург"),
                new City("ufa", "Уфа"),
                new City("nvs", "Новосибирск"),
                new City("izhevsk", "Ижевск"),
                new City("krs", "Красноярск"),
                new City("krasnodar", "Краснодар"),
                new City("samara", "Самара"),
                new City("omsk", "Омск"),
                new City("rostov", "Ростов-на-Дону"),
                new City("voronezh", "Воронеж"),
                new City("volga", "Волгоград"),
                new City("tumen", "Тюмень"),
                new City("saratov", "Саратов"),
                new City("novgorod", "Нижний Новгород"),
                new City("msk", "Москва")
        );

        List<String> argList = Arrays.asList(args);
        boolean needSync = argList.contains("--sync");
        boolean useTelegram = argList.contains("--telegram") || argList.contains("--tg");

        List<FuelStation> allStations = new ArrayList<>();
        CityDataSync sync = new CityDataSync(Path.of("data/geojson"));

        for (City city : cities) {
            Path geoJsonPath = sync.ensureFreshData(city, needSync);
            StationParser parser = new JsonStationParser(city);
            allStations.addAll(parser.parse(geoJsonPath));
        }

        SqliteStorage storage = new SqliteStorage(Path.of("data/oilbot.db"));
        storage.syncStations(allStations);
        Model model = new Model(storage);

        if (useTelegram) {
            String token = System.getenv("TELEGRAM_BOT_TOKEN");
            if (token == null || token.isBlank()) {
                throw new IllegalStateException("Укажите токен бота в переменной окружения TELEGRAM_BOT_TOKEN");
            }
            try (TelegramBotsLongPollingApplication botsApplication = new TelegramBotsLongPollingApplication()) {
                botsApplication.registerBot(token, new TelegramBotController(model, token));
                System.out.println("Telegram бот запущен!");
                Thread.currentThread().join();
            }
        }
        else {
            View view = new ConsoleView();
            Controller controller = new ConsoleController(model, view);
            controller.start();
        }
    }
}
