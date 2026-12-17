package state;

import core.District;
import core.FuelType;

import java.util.List;

public final class SearchSelectFuelState extends StateIntRange {
    private final District district;
    private final List<FuelType> fuelTypes;

    public SearchSelectFuelState(District district, List<FuelType> fuelTypes) {
        this.district = district;
        this.fuelTypes = List.copyOf(fuelTypes);
    }

    @Override
    protected int min() {
        return 0;
    }

    @Override
    protected int max() {
        return fuelTypes.size() - 1;
    }

    @Override
    public void draw(BotServices service) {
        service.view().showMessage("Выберите тип топлива: ");
        service.view().showFuelTypes(fuelTypes);
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        FuelType fuel = fuelTypes.get(value);
        var searchedStations = service.model().findFuelInDistrict(district, fuel);
        if (searchedStations.isEmpty()) {
            service.view().showMessage("К сожалению, в районе " + district + " заправки с топливом " + fuel + " не найдены.");
            service.view().showMessage("Возможно, топливо отсутствует или нет актуальной информации");
        }
        else {
            service.view().showMessage("В районе " + district + " найдены заправки с топливом " + fuel);
            service.view().showStations(searchedStations);
        }
        service.view().showMessage("Задача выполнена");
        return new MainMenuState(district.city());
    }
}