package state;

import core.District;

import java.util.List;

public final class SearchSelectDistrictState extends StateIntRange {
    private final List<District> districts;

    public SearchSelectDistrictState(List<District> districts) {
        this.districts = List.copyOf(districts);
        if (districts.isEmpty()) {
            throw new IllegalArgumentException("Districts list must not be empty");
        }
    }

    @Override
    protected int min() {
        return 0;
    }

    @Override
    protected int max() {
        return districts.size() - 1;
    }

    @Override
    public void draw(BotServices service) {
        service.view().showMessage("Выберите район: ");
        service.view().showDistricts(districts);
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        District chosenDistrict = districts.get(value);
        var fuelTypes = service.model().getFuelTypes();
        return new SearchSelectFuelState(chosenDistrict, fuelTypes);
    }
}
