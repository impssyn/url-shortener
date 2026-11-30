package ru.mephi.shortener.scheduling;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import ru.mephi.shortener.MutableClock;
import ru.mephi.shortener.notification.NotificationInbox;
import ru.mephi.shortener.service.Base62CodeGenerator;
import ru.mephi.shortener.service.LinkPolicy;
import ru.mephi.shortener.service.LinkService;
import ru.mephi.shortener.service.ShortUrlFormatter;
import ru.mephi.shortener.service.UrlValidator;
import ru.mephi.shortener.storage.InMemoryLinkRepository;
import ru.mephi.shortener.storage.InMemoryUserRepository;

class ExpiredLinkCleanerTest {

  private final MutableClock clock = new MutableClock();
  private final InMemoryLinkRepository links = new InMemoryLinkRepository();
  private final NotificationInbox inbox = new NotificationInbox();
  private final LinkService service =
      new LinkService(
          links,
          new InMemoryUserRepository(),
          new Base62CodeGenerator(6),
          new UrlValidator(2048),
          new LinkPolicy(Duration.ofHours(1), Duration.ofDays(1), 10, 100),
          new ShortUrlFormatter("clck.ru/"),
          inbox,
          clock);

  @Test
  void backgroundTaskDeletesExpiredLinkWithoutAnyUserAction() throws InterruptedException {
    UUID user = service.registerUser();
    String expiring =
        service.shorten(user, "https://example.com", null, Duration.ofMinutes(1)).code();
    String alive = service.shorten(user, "https://example.com", null, Duration.ofHours(5)).code();

    try (ExpiredLinkCleaner cleaner = new ExpiredLinkCleaner(service, Duration.ofMillis(20))) {
      cleaner.start();
      cleaner.start(); // повторный запуск безопасен
      Thread.sleep(100);
      assertTrue(links.existsByCode(expiring), "ссылка не должна удаляться раньше срока");

      clock.advance(Duration.ofMinutes(2));
      long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
      while (links.existsByCode(expiring) && System.nanoTime() < deadline) {
        Thread.sleep(10);
      }
    }
    assertFalse(links.existsByCode(expiring));
    assertTrue(links.existsByCode(alive));
    assertEquals(1, inbox.drain(user).size());
  }

  @Test
  void runOnceReportsNumberOfRemovedLinks() {
    UUID user = service.registerUser();
    service.shorten(user, "https://example.com", null, Duration.ofMinutes(1));
    ExpiredLinkCleaner cleaner = new ExpiredLinkCleaner(service, Duration.ofSeconds(1));
    assertEquals(0, cleaner.runOnce());
    clock.advance(Duration.ofMinutes(1));
    assertEquals(1, cleaner.runOnce());
    cleaner.close(); // закрытие незапущенной задачи безопасно
  }
}
