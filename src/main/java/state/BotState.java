package state;

public interface BotState {
    void draw(BotServices service);
    BotState handle(String userInput, BotServices service);
    default boolean isTerminal() {
        return false;
    }
}