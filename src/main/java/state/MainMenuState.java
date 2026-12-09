package state;

public final class MainMenuState extends StateIntRange{

    @Override
    protected int min() {
        return -1;
    }

    @Override
    protected int max() {
        return 2;
    }

    @Override
    protected BotState handleValidInt(int value, BotServices service) {
        BotState nextState = this;
        switch (value) {
            case -1 ->  nextState = new ExitState();
            case 0 -> service.view().showInfo();
            case 1 -> nextState = new SearchSelectDistrictState(service.model().getDistricts());
            case 2 -> nextState = new ReportSelectDistrictState(service.model().getDistricts());
        }
        return nextState;
    }

    @Override
    public void draw(BotServices service) {
        service.view().showMenu();
    }
}
