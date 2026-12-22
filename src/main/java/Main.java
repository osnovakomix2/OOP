import controller.ConsoleController;
import controller.Controller;
import core.City;
import core.FuelStation;
import model.Model;
import parser.JsonStationParser;
import parser.StationParser;
import storage.FuelStationStorage;
import storage.Storage;
import sync.CityDataSync;
import view.ConsoleView;
import view.View;

import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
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

        List<FuelStation> allStations = new ArrayList<>();
        // 1 month data is actual
        CityDataSync sync = new CityDataSync(Path.of("data/geojson"), Duration.ofDays(30));

        for (City city : cities) {
            Path geoJsonPath = sync.ensureFreshData(city);
            StationParser parser = new JsonStationParser(city);
            allStations.addAll(parser.parse(geoJsonPath));
        }

        Storage storage = new FuelStationStorage(allStations);
        Model model = new Model(storage);
        View view = new ConsoleView();
        Controller controller = new ConsoleController(model, view);

        controller.start();
    }
}
