package state;

import core.FuelStation;
import core.FuelType;

import java.util.HashMap;
import java.util.Map;

public final class ReportAnswerFuelState extends StateIntRange {
    private final FuelStation station;
    private final int fuelIndex;
    private final Map<FuelType, Boolean> answers;

    public ReportAnswerFuelState(FuelStation station) {
        this(station, 0, new HashMap<>());
    }

    private ReportAnswerFuelState(FuelStation station, int fuelIndex, Map<FuelType, Boolean> answers) {
        this.station = station;
        this.fuelIndex = fuelIndex;
        this.answers = new HashMap<>(answers);
    }

    @Override
    protected int min() {
        return 0;
    }

    @Override
    protected int max() {
        return 1;
    }

    @Override
    public void draw(BotServices service) {
        FuelType currentFuel = station.fuelTypes().get(fuelIndex);
        service.view().showMessage("В наличии ли на данной заправке " + currentFuel + " ? (1 - Да, 0 - Нет)");
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        FuelType currentFuel = station.fuelTypes().get(fuelIndex);
        answers.put(currentFuel, value == 1);
        int nextIndex = fuelIndex + 1;
        if (nextIndex < station.fuelTypes().size()) {
            return new ReportAnswerFuelState(station, nextIndex, answers);
        }
        service.model().createReport(station, answers);
        service.view().showMessage("Задача выполнена");
        return new MainMenuState(station.address().district().city());
    }
}