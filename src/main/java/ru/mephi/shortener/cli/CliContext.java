package ru.mephi.shortener.cli;

import java.io.PrintStream;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;
import ru.mephi.shortener.browser.BrowserOpener;
import ru.mephi.shortener.domain.Durations;
import ru.mephi.shortener.domain.NotLoggedInException;
import ru.mephi.shortener.domain.ShortLink;
import ru.mephi.shortener.service.LinkService;
import ru.mephi.shortener.service.ShortUrlFormatter;

public final class CliContext {

  private static final DateTimeFormatter DATE_TIME =
      DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss");

  private final PrintStream out;
  private final LinkService service;
  private final ShortUrlFormatter formatter;
  private final Optional<BrowserOpener> browser;
  private final Clock clock;
  private UUID currentUser;
  private boolean exitRequested;

  public CliContext(
      PrintStream out,
      LinkService service,
      ShortUrlFormatter formatter,
      Optional<BrowserOpener> browser,
      Clock clock) {
    this.out = out;
    this.service = service;
    this.formatter = formatter;
    this.browser = browser;
    this.clock = clock;
  }

  public PrintStream out() {
    return out;
  }

  public LinkService service() {
    return service;
  }

  public ShortUrlFormatter formatter() {
    return formatter;
  }

  public Optional<BrowserOpener> browser() {
    return browser;
  }

  public Optional<UUID> currentUser() {
    return Optional.ofNullable(currentUser);
  }

  public UUID requireCurrentUser() {
    if (currentUser == null) {
      throw new NotLoggedInException();
    }
    return currentUser;
  }

  public void setCurrentUser(UUID userId) {
    this.currentUser = userId;
  }

  public void requestExit() {
    this.exitRequested = true;
  }

  public boolean isExitRequested() {
    return exitRequested;
  }

  public String formatTime(java.time.Instant instant) {
    return DATE_TIME.format(instant.atZone(zone()));
  }

  public String timeLeft(ShortLink link) {
    return Durations.format(Duration.between(clock.instant(), link.expiresAt()));
  }

  public void printLink(ShortLink link) {
    out.println("  Короткая ссылка: " + formatter.format(link.code()));
    out.println("  Исходный URL:    " + link.originalUrl());
    out.println("  Статус:          " + link.statusAt(clock.instant()).title());
    out.println(
        "  Переходы:        "
            + link.clicks()
            + " из "
            + link.clickLimit()
            + " (осталось "
            + link.remainingClicks()
            + ")");
    out.println("  Создана:         " + formatTime(link.createdAt()));
    out.println(
        "  Действует до:    "
            + formatTime(link.expiresAt())
            + " (осталось "
            + timeLeft(link)
            + ")");
  }

  private ZoneId zone() {
    return clock.getZone();
  }
}
