package state;

public abstract class StateIntRange implements BotState {
    protected abstract int min();
    protected abstract int max();
    protected abstract BotState handleValidInt(int value, BotServices service);

    @Override
    public final BotState handle(String input, BotServices service) {
        var parsed = InputHandler.tryGetInt(input);
        if (parsed.isEmpty()) {
            service.view().showMessage("Пожалуйста, введите число");
            return this;
        }
        int value = parsed.getAsInt();
        var min = min();
        var max = max();
        if (value > max || value < min) {
            service.view().showMessage(String.format("Пожалуйста, введите число от %d до %d", min, max));
            return this;
        }
        return handleValidInt(value, service);
    }
}