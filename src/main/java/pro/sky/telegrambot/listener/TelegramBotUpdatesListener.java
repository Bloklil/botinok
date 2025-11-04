package pro.sky.telegrambot.listener;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.service.NotificationTaskService;

import javax.annotation.PostConstruct;
import java.util.List;

@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    @Autowired
    private TelegramBot telegramBot;
    private final NotificationTaskService notificationTaskService;

    public TelegramBotUpdatesListener(TelegramBot telegramBot, NotificationTaskService notificationTaskService) {
        this.notificationTaskService = notificationTaskService;
        this.telegramBot = telegramBot;
    }

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        updates.forEach(update -> {
            logger.info("Processing update: {}", update);
            if (update.message() == null || update.message().text() == null) {
                return;
            }

            Long chatID = update.message().chat().id();
            String messageText = update.message().text();
            logger.info("Получено сообщение от {}: {}", chatID, messageText);

            if (messageText.equals("/start")) {
                telegramBot.execute(new SendMessage(chatID, "👋 Привет! Я бот-напоминалка.\n\n" +
                        "Чтобы создать напоминание, отправь сообщение в формате:\n" +
                        "📅 02.11.2025 14:30 купить молоко\n\n" +
                        "Я пришлю тебе напоминание в указанное время."));
                return;
            }

            try {
                notificationTaskService.processAndSaveMessage(chatID, messageText);
                telegramBot.execute(new SendMessage(chatID, "✅ Напоминание сохранено!"));
                logger.info("Задача сохранена для чата {}", chatID);

            } catch (IllegalArgumentException e) {
                telegramBot.execute(new SendMessage(chatID, "⚠\uFE0F Формат должен быть: 01.01.2025 12:00 текст напоминания"));
                logger.warn("Неверный формат сообщения: {}", messageText);

            } catch (Exception e) {
                telegramBot.execute(new SendMessage(chatID, "❌ Произошла ошибка при сохранении напоминания"));
                logger.error("Ошибка при обработке сообщения: {}", e.getMessage(), e);
            }
        });
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

}
