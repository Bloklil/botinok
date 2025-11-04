package pro.sky.telegrambot.service;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.model.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.slf4j.Logger;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotificationTaskService {

    private static final Logger logger = LoggerFactory.getLogger(NotificationTaskService.class);

    private final NotificationTaskRepository repository;
    private final TelegramBot telegramBot;

    private static final Pattern MESSAGE_PATTERN =
            Pattern.compile("(\\d{2}\\.\\d{2}\\.\\d{4}\\s\\d{2}:\\d{2})(\\s+)(.+)");

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public NotificationTaskService(NotificationTaskRepository repository, TelegramBot telegramBot) {
        this.repository = repository;
        this.telegramBot = telegramBot;
    }

    public NotificationTask processAndSaveMessage(Long chatId, String messageText) {
        Matcher matcher = MESSAGE_PATTERN.matcher(messageText);

        if (matcher.matches()) {
            String dateTimeString = matcher.group(1);
            String taskText = matcher.group(3);

            LocalDateTime notificationDateTime =
                    LocalDateTime.parse(dateTimeString, DATE_TIME_FORMATTER);

            NotificationTask task = new NotificationTask(chatId, taskText, notificationDateTime);
            return repository.save(task);
        } else {
            throw new IllegalArgumentException("Сообщение не соответствует формату: 'dd.MM.yyyy HH:mm текст'");
        }
    }

    @Scheduled(cron = "0 * * * * *")
    public void sendNotifications() {
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        List<NotificationTask> tasks = repository.findByNotificationDateTime(now);

        if (tasks.isEmpty()) {
            logger.debug("Нет задач на {}", now);
            return;
        }

        logger.info("Найдено {} задач для отправки на {}", tasks.size(), now);
        for (NotificationTask task : tasks) {
            logger.info("Пробую отправить сообщение в чат {}...", task.getChatID());
            telegramBot.execute(new SendMessage(task.getChatID(), "🔔 Напоминание\uD83E\uDD2A: " + task.getMessageText()));
            logger.info("Сообщение отправлено в чат {}: {}", task.getChatID(), task.getMessageText());

        }

    }

}