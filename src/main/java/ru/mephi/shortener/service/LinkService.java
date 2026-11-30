package ru.mephi.shortener.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;
import ru.mephi.shortener.domain.AccessDeniedException;
import ru.mephi.shortener.domain.ClickLimitExceededException;
import ru.mephi.shortener.domain.InvalidInputException;
import ru.mephi.shortener.domain.LinkExpiredException;
import ru.mephi.shortener.domain.LinkNotFoundException;
import ru.mephi.shortener.domain.Notification;
import ru.mephi.shortener.domain.NotificationType;
import ru.mephi.shortener.domain.ShortLink;
import ru.mephi.shortener.domain.UserNotFoundException;

/**
 * Все операции над ссылками идут под одной блокировкой: так счётчик переходов не теряет клики, а
 * фоновая очистка не мешает командам пользователя.
 */
public final class LinkService {

  private static final int MAX_CODE_ATTEMPTS = 100;

  private final LinkRepository links;
  private final UserRepository users;
  private final CodeGenerator codeGenerator;
  private final UrlValidator urlValidator;
  private final LinkPolicy policy;
  private final ShortUrlFormatter formatter;
  private final Notifier notifier;
  private final Clock clock;
  private final Object lock = new Object();

  public LinkService(
      LinkRepository links,
      UserRepository users,
      CodeGenerator codeGenerator,
      UrlValidator urlValidator,
      LinkPolicy policy,
      ShortUrlFormatter formatter,
      Notifier notifier,
      Clock clock) {
    this.links = Objects.requireNonNull(links);
    this.users = Objects.requireNonNull(users);
    this.codeGenerator = Objects.requireNonNull(codeGenerator);
    this.urlValidator = Objects.requireNonNull(urlValidator);
    this.policy = Objects.requireNonNull(policy);
    this.formatter = Objects.requireNonNull(formatter);
    this.notifier = Objects.requireNonNull(notifier);
    this.clock = Objects.requireNonNull(clock);
  }

  public UUID registerUser() {
    UUID userId;
    do {
      userId = UUID.randomUUID();
    } while (!users.add(userId));
    return userId;
  }

  public boolean userExists(UUID userId) {
    return users.exists(userId);
  }

  public ShortLink shorten(
      UUID ownerId, String url, Integer requestedLimit, Duration requestedTtl) {
    requireUser(ownerId);
    return create(() -> ownerId, url, requestedLimit, requestedTtl);
  }

  /** Пользователь регистрируется только если параметры ссылки прошли проверку. */
  public ShortLink shortenAsNewUser(String url, Integer requestedLimit, Duration requestedTtl) {
    return create(this::registerUser, url, requestedLimit, requestedTtl);
  }

  private ShortLink create(
      Supplier<UUID> owner, String url, Integer requestedLimit, Duration requestedTtl) {
    String validUrl = urlValidator.validate(url);
    int limit = policy.resolveClickLimit(requestedLimit);
    Duration ttl = policy.resolveTtl(requestedTtl);
    synchronized (lock) {
      Instant now = clock.instant();
      ShortLink link =
          new ShortLink(generateUniqueCode(), validUrl, owner.get(), now, now.plus(ttl), limit, 0);
      links.save(link);
      return link;
    }
  }

  public ShortLink follow(String code) {
    synchronized (lock) {
      ShortLink link = findActive(code);
      if (link.isLimitReached()) {
        throw new ClickLimitExceededException(code, link.clickLimit());
      }
      ShortLink updated = link.withClicks(link.clicks() + 1);
      links.save(updated);
      if (updated.isLimitReached()) {
        notify(
            updated,
            NotificationType.LIMIT_REACHED,
            "Ссылка "
                + formatter.format(code)
                + " исчерпала лимит переходов ("
                + updated.clickLimit()
                + ") и заблокирована. Увеличьте лимит командой edit или удалите ссылку.");
      }
      return updated;
    }
  }

  public List<ShortLink> listOwned(UUID ownerId) {
    requireUser(ownerId);
    synchronized (lock) {
      removeExpired();
      return links.findByOwner(ownerId);
    }
  }

  public ShortLink getOwned(UUID requesterId, String code) {
    synchronized (lock) {
      return findOwned(requesterId, code);
    }
  }

  /** null в newLimit или newTtl значит «не менять». Либо применяются оба значения, либо ни одно. */
  public ShortLink edit(UUID requesterId, String code, Integer newLimit, Duration newTtl) {
    synchronized (lock) {
      ShortLink updated = findOwned(requesterId, code);
      if (newLimit != null) {
        int limit = policy.resolveClickLimit(newLimit);
        if (limit <= updated.clicks()) {
          throw new InvalidInputException(
              "Новый лимит должен быть больше числа уже совершённых переходов ("
                  + updated.clicks()
                  + ").");
        }
        updated = updated.withClickLimit(limit);
      }
      if (newTtl != null) {
        updated = updated.withExpiresAt(clock.instant().plus(policy.resolveTtl(newTtl)));
      }
      links.save(updated);
      return updated;
    }
  }

  public void delete(UUID requesterId, String code) {
    synchronized (lock) {
      findOwned(requesterId, code);
      links.delete(code);
    }
  }

  public int removeExpired() {
    synchronized (lock) {
      Instant now = clock.instant();
      List<ShortLink> expired =
          links.findAll().stream().filter(link -> link.isExpiredAt(now)).toList();
      expired.forEach(this::expire);
      return expired.size();
    }
  }

  private ShortLink findActive(String code) {
    ShortLink link = links.findByCode(code).orElseThrow(() -> new LinkNotFoundException(code));
    if (link.isExpiredAt(clock.instant())) {
      expire(link);
      throw new LinkExpiredException(code);
    }
    return link;
  }

  private ShortLink findOwned(UUID requesterId, String code) {
    requireUser(requesterId);
    ShortLink link = findActive(code);
    if (!link.isOwnedBy(requesterId)) {
      throw new AccessDeniedException(code);
    }
    return link;
  }

  private void expire(ShortLink link) {
    links.delete(link.code());
    notify(
        link,
        NotificationType.EXPIRED,
        "Срок жизни ссылки "
            + formatter.format(link.code())
            + " ("
            + link.originalUrl()
            + ") истёк, ссылка удалена.");
  }

  private void notify(ShortLink link, NotificationType type, String message) {
    notifier.send(new Notification(link.ownerId(), type, link.code(), message, clock.instant()));
  }

  private void requireUser(UUID userId) {
    Objects.requireNonNull(userId, "userId");
    if (!users.exists(userId)) {
      throw new UserNotFoundException(userId);
    }
  }

  private String generateUniqueCode() {
    for (int attempt = 0; attempt < MAX_CODE_ATTEMPTS; attempt++) {
      String code = codeGenerator.next();
      if (!links.existsByCode(code)) {
        return code;
      }
    }
    throw new IllegalStateException(
        "Не удалось сгенерировать уникальный код за " + MAX_CODE_ATTEMPTS + " попыток");
  }
}
