package state;

import java.util.OptionalInt;

public final class InputHandler {
    private InputHandler() {}
    public static OptionalInt tryGetInt(String userInput) {
        if (userInput == null) {
            return OptionalInt.empty();
        }
        try {
            int value = Integer.parseInt(userInput.trim());
            return OptionalInt.of(value);
        } catch (NumberFormatException e) {
            return OptionalInt.empty();
        }
    }
}
