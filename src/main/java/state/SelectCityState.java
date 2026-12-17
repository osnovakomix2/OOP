package state;

import core.City;

import java.util.List;

public class SelectCityState extends StateIntRange {
    private final List<City> cities;

    public SelectCityState(List<City> cities) {
        if (cities.isEmpty()) {
            throw new IllegalArgumentException("Cities list must not be empty");
        }
        this.cities = List.copyOf(cities);
    }

    @Override
    protected int min() {
        return 0;
    }

    @Override
    protected int max() {
        return cities.size() - 1;
    }

    @Override
    public void draw(BotServices service) {
        service.view().showMessage("Выберите город: ");
        service.view().showCities(cities);
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        City chosenCity = cities.get(value);
        return new MainMenuState(chosenCity);
    }
}
