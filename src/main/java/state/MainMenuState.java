package state;

import core.City;

import java.util.Objects;

public final class MainMenuState extends StateIntRange {

    private final City selectedCity;

    public MainMenuState(City currentCity) {
        this.selectedCity = Objects.requireNonNull(currentCity);
    }

    @Override
    protected int min() {
        return -1;
    }

    @Override
    protected int max() {
        return 3;
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        return switch (value) {
            case -1 -> new ExitState();
            case 0 -> {
                service.view().showInfo();
                yield this;
            }
            case 1 -> {
                var districts = service.model().getDistricts(selectedCity);
                if (districts.isEmpty()) {
                    service.view().showMessage("В городе " + selectedCity + " нет данных о районах.");
                    yield this;
                }
                yield new SearchSelectDistrictState(districts);
            }
            case 2 -> {
                var districts = service.model().getDistricts(selectedCity);
                if (districts.isEmpty()) {
                    service.view().showMessage("В городе " + selectedCity + " нет данных о районах.");
                    yield this;
                }
                yield new ReportSelectDistrictState(districts);
            }
            case 3 -> new SelectCityState(service.model().getCities());
            default -> this;
        };
    }

    @Override
    public void draw(BotServices service) {
        service.view().showMessage("Текущий город: " + selectedCity);
        service.view().showMenu();
    }
}
