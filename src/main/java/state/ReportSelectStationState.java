package state;

import core.FuelStation;

import java.util.List;

public final class ReportSelectStationState extends StateIntRange {
    private final List<FuelStation> stations;

    public ReportSelectStationState(List<FuelStation> stations) {
        this.stations = List.copyOf(stations);
        if (stations.isEmpty()) {
            throw new IllegalArgumentException("Stations list must not be empty");
        }
    }

    @Override
    protected int min() {
        return 0;
    }

    @Override
    protected int max() {
        return stations.size() - 1;
    }

    @Override
    public void draw(BotServices service) {
        service.view().showMessage("Выберите АЗС: ");
        service.view().showStations(stations);
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        FuelStation station = stations.get(value);
        if (station.fuelTypes().isEmpty()) {
            service.view().showMessage("У выбранной АЗС не указаны виды топлива");
            return new MainMenuState(station.address().district().city());
        }
        return new ReportAnswerFuelState(station);
    }
}