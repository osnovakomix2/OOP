package bot;

import core.City;
import core.District;
import core.FuelStation;
import core.FuelType;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import view.View;

import java.util.ArrayList;
import java.util.List;

public final class TelegramView implements View {

    private static final int MAX_MESSAGE_LENGTH = 4000;

    private final TelegramClient telegramClient;
    private final long chatId;
    private final StringBuilder buffer = new StringBuilder();

    public TelegramView(TelegramClient telegramClient, long chatId) {
        this.telegramClient = telegramClient;
        this.chatId = chatId;
    }

    private <T> void appendCollectionWithBlankLines(List<T> collection) {
        for (int i = 0; i < collection.size(); i++) {
            buffer.append(i).append(") ").append(collection.get(i)).append("\n\n");
        }
    }

    private <T> void appendCollectionCompact(List<T> collection) {
        for (int i = 0; i < collection.size(); i++) {
            buffer.append(i).append(") ").append(collection.get(i)).append('\n');
        }
        buffer.append('\n');
    }

    @Override
    public void showMessage(String data) {
        buffer.append(data).append('\n');
    }

    @Override
    public void showStations(List<FuelStation> stations) {
        appendCollectionWithBlankLines(stations);
    }

    @Override
    public void showDistricts(List<District> districts) {
        appendCollectionCompact(districts);
    }

    @Override
    public void showCities(List<City> cities) {
        appendCollectionCompact(cities);
    }

    @Override
    public void showFuelTypes(List<FuelType> fuel) {
        appendCollectionCompact(fuel);
    }

    @Override
    public void showInfo() {
        String info = """
                Бот умеет находить заправки по району с топливом в наличии.
                Для этого выберите 1.
                Затем выберите нужный район и вид топлива. Бот выведет заправки, где люди сообщили о наличии топлива.

                Бот умеет фиксировать сообщения о конкретных АЗС.
                Для этого выберите 2. Затем выберите нужный район и заправку.
                Ответьте "1", если данный вид топлива в наличии, "0" — если нет.

                Изменить город можно, выбрав 3.

                -1 для выхода
                """;
        buffer.append(info).append('\n');
    }

    @Override
    public void showMenu() {
        String menu = """
                Введите цифру нужного действия:
                 0 Вызвать справку
                 1 Проверить наличие топлива в районе
                 2 Сообщить о ситуации на АЗС
                 3 Сменить город
                -1 Выйти
                """;
        buffer.append(menu).append('\n');
    }

    @Override
    public void showGreeting() {
        buffer.append("Добро пожаловать в OilBot!\n");
    }

    public void flush() {
        if (buffer.isEmpty()) {
            return;
        }
        String text = buffer.toString().trim();
        buffer.setLength(0);

        for (String chunk : splitByLength(text, MAX_MESSAGE_LENGTH)) {
            SendMessage message = SendMessage.builder()
                    .chatId(chatId)
                    .text(chunk)
                    .build();
            try {
                telegramClient.execute(message);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }

    private List<String> splitByLength(String text, int maxLen) {
        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            int end = Math.min(start + maxLen, text.length());
            if (end < text.length()) {
                int lastNewline = text.lastIndexOf('\n', end);
                if (lastNewline > start) {
                    end = lastNewline + 1;
                }
            }
            chunks.add(text.substring(start, end).trim());
            start = end;
        }
        return chunks;
    }
}