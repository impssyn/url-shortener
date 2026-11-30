package ru.mephi.shortener.scheduling;

import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import ru.mephi.shortener.service.LinkService;

/** Периодически удаляет просроченные ссылки в отдельном потоке. */
public final class ExpiredLinkCleaner implements AutoCloseable {

  private static final System.Logger LOG = System.getLogger(ExpiredLinkCleaner.class.getName());

  private final LinkService service;
  private final Duration interval;
  private ScheduledExecutorService executor;

  public ExpiredLinkCleaner(LinkService service, Duration interval) {
    this.service = service;
    this.interval = interval;
  }

  public synchronized void start() {
    if (executor != null) {
      return;
    }
    executor =
        Executors.newSingleThreadScheduledExecutor(
            runnable -> {
              Thread thread = new Thread(runnable, "expired-link-cleaner");
              thread.setDaemon(true);
              return thread;
            });
    long millis = interval.toMillis();
    executor.scheduleAtFixedRate(this::runOnce, millis, millis, TimeUnit.MILLISECONDS);
  }

  // исключение наружу не выпускаем, иначе executor перестанет запускать задачу
  public int runOnce() {
    try {
      return service.removeExpired();
    } catch (RuntimeException e) {
      LOG.log(System.Logger.Level.ERROR, "Ошибка фоновой очистки ссылок", e);
      return 0;
    }
  }

  @Override
  public synchronized void close() {
    if (executor != null) {
      executor.shutdownNow();
      executor = null;
    }
  }
}
