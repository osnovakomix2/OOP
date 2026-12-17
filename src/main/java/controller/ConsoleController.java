package controller;

import model.Model;
import state.BotServices;
import state.BotState;
import state.SelectCityState;
import view.View;

import java.io.InputStream;
import java.util.Scanner;

public final class ConsoleController implements Controller{
    private final Model model;
    private final View view;
    private final Scanner scanner;

    public ConsoleController(Model md, View vm) {
        this(md, vm, System.in);
    }

    public ConsoleController(Model md, View vm, InputStream in) {
        model = md;
        view = vm;
        scanner = new Scanner(in);
    }

    @Override
    public void start() {
        BotServices services = new BotServices(model, view);
        view.showGreeting();
        var cities = model.getCities();
        if (cities.isEmpty()) {
            view.showMessage("Нет загруженных городов.");
            return;
        }
        BotState state = new SelectCityState(cities);
        state.draw(services);
        while (!state.isTerminal() && scanner.hasNextLine()) {
            String input = scanner.nextLine();
            BotState nextState = state.handle(input, services);
            if (nextState != state) {
                state = nextState;
                state.draw(services);
            }
        }
    }
}
