package ru.mephi.shortener.notification;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import ru.mephi.shortener.domain.Notification;
import ru.mephi.shortener.service.Notifier;

/**
 * Уведомления копятся отдельно для каждого пользователя и показываются, когда он активен в консоли:
 * событие может случиться, пока работает другой пользователь или фоновая очистка.
 */
public final class NotificationInbox implements Notifier {

  private final Map<UUID, Queue<Notification>> inboxes = new ConcurrentHashMap<>();

  @Override
  public void send(Notification notification) {
    inboxes
        .computeIfAbsent(notification.recipient(), id -> new ConcurrentLinkedQueue<>())
        .add(notification);
  }

  public List<Notification> drain(UUID userId) {
    Queue<Notification> queue = inboxes.get(userId);
    List<Notification> result = new ArrayList<>();
    if (queue != null) {
      Notification next;
      while ((next = queue.poll()) != null) {
        result.add(next);
      }
    }
    return result;
  }
}
