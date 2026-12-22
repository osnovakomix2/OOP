package controller;

import view.TelegramView;
import model.Model;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import state.BotServices;
import state.BotState;
import state.SelectCityState;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TelegramBotController implements LongPollingSingleThreadUpdateConsumer {

    private final Model model;
    private final TelegramClient telegramClient;
    private final Map<Long, BotState> sessions = new ConcurrentHashMap<>();

    public TelegramBotController(Model model, String botToken) {
        this.model = model;
        this.telegramClient = new OkHttpTelegramClient(botToken);
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        long chatId = update.getMessage().getChatId();
        String input = update.getMessage().getText().trim();
        TelegramView view = new TelegramView(telegramClient, chatId);
        BotServices services = new BotServices(model, view);

        if ("/start".equals(input)) {
            startSession(chatId, services, view);
            return;
        }

        BotState currentState = sessions.get(chatId);
        if (currentState == null) {
            startSession(chatId, services, view);
            return;
        }

        if (currentState.isTerminal()) {
            sendRawMessage(chatId, "Сессия завершена. Отправьте /start, чтобы начать заново.");
            return;
        }

        BotState nextState = currentState.handle(input, services);
        sessions.put(chatId, nextState);

        if (nextState != currentState || nextState.isTerminal()) {
            nextState.draw(services);
        }

        view.flush();
    }

    private void startSession(long chatId, BotServices services, TelegramView view) {
        view.showGreeting();
        var cities = model.getCities();
        if (cities.isEmpty()) {
            view.showMessage("Нет загруженных городов.");
            view.flush();
            return;
        }

        BotState initialState = new SelectCityState(cities);
        sessions.put(chatId, initialState);
        initialState.draw(services);
        view.flush();
    }

    private void sendRawMessage(long chatId, String text) {
        SendMessage msg = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .build();
        try {
            telegramClient.execute(msg);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }
}