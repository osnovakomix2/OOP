package state;

public final class ExitState implements BotState{
    @Override
    public void draw(BotServices service) {
        service.view().showMessage("Счастливого пути!");
    }

    @Override
    public BotState handle(String userInput, BotServices service) {
        return this;
    }

    @Override
    public boolean isTerminal() {
        return true;
    }
}
