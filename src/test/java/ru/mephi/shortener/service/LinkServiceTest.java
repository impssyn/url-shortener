package ru.mephi.shortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.mephi.shortener.MutableClock;
import ru.mephi.shortener.domain.AccessDeniedException;
import ru.mephi.shortener.domain.ClickLimitExceededException;
import ru.mephi.shortener.domain.InvalidInputException;
import ru.mephi.shortener.domain.LinkExpiredException;
import ru.mephi.shortener.domain.LinkNotFoundException;
import ru.mephi.shortener.domain.Notification;
import ru.mephi.shortener.domain.NotificationType;
import ru.mephi.shortener.domain.ShortLink;
import ru.mephi.shortener.domain.UserNotFoundException;
import ru.mephi.shortener.notification.NotificationInbox;
import ru.mephi.shortener.storage.InMemoryLinkRepository;
import ru.mephi.shortener.storage.InMemoryUserRepository;

class LinkServiceTest {

  private static final String URL = "https://www.baeldung.com/java-9-http-client";

  private final MutableClock clock = new MutableClock();
  private final InMemoryLinkRepository links = new InMemoryLinkRepository();
  private final NotificationInbox inbox = new NotificationInbox();
  private LinkService service;
  private UUID alice;
  private UUID bob;

  @BeforeEach
  void setUp() {
    service = newService(new Base62CodeGenerator(6));
    alice = service.registerUser();
    bob = service.registerUser();
  }

  private LinkService newService(CodeGenerator generator) {
    return new LinkService(
        links,
        new InMemoryUserRepository(),
        generator,
        new UrlValidator(2048),
        new LinkPolicy(Duration.ofHours(24), Duration.ofDays(30), 10, 1000),
        new ShortUrlFormatter("clck.ru/"),
        inbox,
        clock);
  }

  @Test
  void appliesDefaultsFromPolicy() {
    ShortLink link = service.shorten(alice, URL, null, null);
    assertEquals(URL, link.originalUrl());
    assertEquals(alice, link.ownerId());
    assertEquals(10, link.clickLimit());
    assertEquals(0, link.clicks());
    assertEquals(clock.instant().plus(Duration.ofHours(24)), link.expiresAt());
    assertEquals(6, link.code().length());
  }

  @Test
  void differentUsersGetDifferentLinksForSameUrl() {
    ShortLink first = service.shorten(alice, URL, null, null);
    ShortLink second = service.shorten(bob, URL, null, null);
    assertNotEquals(first.code(), second.code());
  }

  @Test
  void sameUserGetsNewLinkEachTime() {
    ShortLink first = service.shorten(alice, URL, null, null);
    ShortLink second = service.shorten(alice, URL, null, null);
    assertNotEquals(first.code(), second.code());
    assertEquals(2, service.listOwned(alice).size());
  }

  @Test
  void retriesWhenGeneratedCodeCollides() {
    Queue<String> codes = new ArrayDeque<>(List.of("same01", "same01", "same01", "next02"));
    LinkService colliding = newService(codes::remove);
    UUID user = colliding.registerUser();
    assertEquals("same01", colliding.shorten(user, URL, null, null).code());
    assertEquals("next02", colliding.shorten(user, URL, null, null).code());
  }

  @Test
  void failsLoudlyWhenNoFreeCodeCanBeGenerated() {
    LinkService stuck = newService(() -> "always");
    UUID user = stuck.registerUser();
    stuck.shorten(user, URL, null, null);
    assertThrows(IllegalStateException.class, () -> stuck.shorten(user, URL, null, null));
  }

  @Test
  void manyLinksAllHaveUniqueCodes() {
    Set<String> codes = new HashSet<>();
    for (int i = 0; i < 2000; i++) {
      codes.add(service.shorten(i % 2 == 0 ? alice : bob, URL, null, null).code());
    }
    assertEquals(2000, codes.size());
  }

  @Test
  void rejectsInvalidInputAndUnknownUser() {
    assertThrows(
        InvalidInputException.class, () -> service.shorten(alice, "not a url", null, null));
    assertThrows(InvalidInputException.class, () -> service.shorten(alice, URL, 0, null));
    assertThrows(
        InvalidInputException.class, () -> service.shorten(alice, URL, null, Duration.ofDays(31)));
    assertThrows(
        UserNotFoundException.class, () -> service.shorten(UUID.randomUUID(), URL, null, null));
    assertTrue(service.listOwned(alice).isEmpty());
  }

  @Test
  void newUserIsRegisteredOnlyWhenLinkIsValid() {
    assertThrows(InvalidInputException.class, () -> service.shortenAsNewUser("bad", null, null));
    ShortLink link = service.shortenAsNewUser(URL, 2, null);
    assertTrue(service.userExists(link.ownerId()));
    assertEquals(List.of(link), service.listOwned(link.ownerId()));
  }

  @Test
  void countsClicksAndBlocksAfterLimit() {
    String code = service.shorten(alice, URL, 3, null).code();
    assertEquals(1, service.follow(code).clicks());
    assertEquals(2, service.follow(code).clicks());
    assertEquals(3, service.follow(code).clicks());
    assertThrows(ClickLimitExceededException.class, () -> service.follow(code));
    assertThrows(ClickLimitExceededException.class, () -> service.follow(code));
    assertEquals(3, service.getOwned(alice, code).clicks());
  }

  @Test
  void notifiesOwnerOnceWhenLimitIsReached() {
    String code = service.shorten(alice, URL, 2, null).code();
    service.follow(code);
    assertTrue(inbox.drain(alice).isEmpty());
    service.follow(code);
    List<Notification> notifications = inbox.drain(alice);
    assertEquals(1, notifications.size());
    assertEquals(NotificationType.LIMIT_REACHED, notifications.get(0).type());
    assertEquals(code, notifications.get(0).code());
    assertThrows(ClickLimitExceededException.class, () -> service.follow(code));
    assertTrue(inbox.drain(alice).isEmpty());
    assertTrue(inbox.drain(bob).isEmpty());
  }

  @Test
  void concurrentClicksNeverExceedLimit() throws InterruptedException {
    int limit = 50;
    int attempts = 400;
    String code = service.shorten(alice, URL, limit, null).code();
    ExecutorService pool = Executors.newFixedThreadPool(16);
    CountDownLatch start = new CountDownLatch(1);
    AtomicInteger succeeded = new AtomicInteger();
    AtomicInteger blocked = new AtomicInteger();
    for (int i = 0; i < attempts; i++) {
      pool.submit(
          () -> {
            try {
              start.await();
              service.follow(code);
              succeeded.incrementAndGet();
            } catch (ClickLimitExceededException e) {
              blocked.incrementAndGet();
            } catch (InterruptedException e) {
              Thread.currentThread().interrupt();
            }
          });
    }
    start.countDown();
    pool.shutdown();
    assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
    assertEquals(limit, succeeded.get());
    assertEquals(attempts - limit, blocked.get());
    assertEquals(limit, service.getOwned(alice, code).clicks());
  }

  @Test
  void unknownLinkIsReportedAsNotFound() {
    assertThrows(LinkNotFoundException.class, () -> service.follow("nosuch"));
  }

  @Test
  void linkWorksUntilTtlAndIsRemovedAfter() {
    String code = service.shorten(alice, URL, null, Duration.ofMinutes(10)).code();
    clock.advance(Duration.ofMinutes(10).minusSeconds(1));
    assertEquals(1, service.follow(code).clicks());
    clock.advance(Duration.ofSeconds(1));
    assertThrows(LinkExpiredException.class, () -> service.follow(code));
    assertFalse(links.existsByCode(code));
    assertThrows(LinkNotFoundException.class, () -> service.follow(code));
  }

  @Test
  void cleanupRemovesOnlyExpiredLinksAndNotifiesOwners() {
    String shortLived = service.shorten(alice, URL, null, Duration.ofMinutes(1)).code();
    String longLived = service.shorten(alice, URL, null, Duration.ofHours(1)).code();
    String bobs = service.shorten(bob, URL, null, Duration.ofMinutes(2)).code();
    assertEquals(0, service.removeExpired());

    clock.advance(Duration.ofMinutes(5));
    assertEquals(2, service.removeExpired());
    assertEquals(0, service.removeExpired());

    assertFalse(links.existsByCode(shortLived));
    assertFalse(links.existsByCode(bobs));
    assertTrue(links.existsByCode(longLived));
    List<Notification> forAlice = inbox.drain(alice);
    assertEquals(1, forAlice.size());
    assertEquals(NotificationType.EXPIRED, forAlice.get(0).type());
    assertEquals(shortLived, forAlice.get(0).code());
    assertEquals(1, inbox.drain(bob).size());
  }

  @Test
  void expiredLinksDisappearFromOwnersList() {
    service.shorten(alice, URL, null, Duration.ofMinutes(1));
    ShortLink kept = service.shorten(alice, URL, null, Duration.ofHours(1));
    clock.advance(Duration.ofMinutes(2));
    assertEquals(List.of(kept), service.listOwned(alice));
  }

  @Test
  void expiredLinkWithExhaustedLimitIsReportedAsExpired() {
    String code = service.shorten(alice, URL, 1, Duration.ofMinutes(1)).code();
    service.follow(code);
    clock.advance(Duration.ofMinutes(1));
    assertThrows(LinkExpiredException.class, () -> service.follow(code));
  }

  @Test
  void onlyOwnerCanEdit() {
    String code = service.shorten(alice, URL, 5, null).code();
    assertThrows(AccessDeniedException.class, () -> service.edit(bob, code, 99, null));
    assertThrows(
        AccessDeniedException.class, () -> service.edit(bob, code, null, Duration.ofDays(1)));
    assertThrows(
        UserNotFoundException.class, () -> service.edit(UUID.randomUUID(), code, 99, null));
    assertEquals(5, service.getOwned(alice, code).clickLimit());
  }

  @Test
  void onlyOwnerCanDelete() {
    String code = service.shorten(alice, URL, null, null).code();
    assertThrows(AccessDeniedException.class, () -> service.delete(bob, code));
    assertTrue(links.existsByCode(code));
    service.delete(alice, code);
    assertFalse(links.existsByCode(code));
    assertThrows(LinkNotFoundException.class, () -> service.follow(code));
  }

  @Test
  void onlyOwnerCanSeeDetails() {
    String code = service.shorten(alice, URL, null, null).code();
    assertThrows(AccessDeniedException.class, () -> service.getOwned(bob, code));
    assertTrue(service.listOwned(bob).isEmpty());
  }

  @Test
  void anyoneCanFollowSomeoneElsesLink() {
    String code = service.shorten(alice, URL, null, null).code();
    assertEquals(URL, service.follow(code).originalUrl());
  }

  @Test
  void raisingLimitUnblocksLink() {
    String code = service.shorten(alice, URL, 1, null).code();
    service.follow(code);
    assertThrows(ClickLimitExceededException.class, () -> service.follow(code));
    service.edit(alice, code, 3, null);
    assertEquals(2, service.follow(code).clicks());
  }

  @Test
  void newLimitMustExceedClicksAndStayWithinBounds() {
    String code = service.shorten(alice, URL, 5, null).code();
    service.follow(code);
    service.follow(code);
    assertThrows(InvalidInputException.class, () -> service.edit(alice, code, 2, null));
    assertThrows(InvalidInputException.class, () -> service.edit(alice, code, 0, null));
    assertThrows(InvalidInputException.class, () -> service.edit(alice, code, 1001, null));
    assertEquals(3, service.edit(alice, code, 3, null).clickLimit());
  }

  @Test
  void newTtlCountsFromNow() {
    String code = service.shorten(alice, URL, null, Duration.ofMinutes(10)).code();
    clock.advance(Duration.ofMinutes(9));
    ShortLink updated = service.edit(alice, code, null, Duration.ofHours(1));
    assertEquals(clock.instant().plus(Duration.ofHours(1)), updated.expiresAt());
    clock.advance(Duration.ofMinutes(30));
    assertEquals(1, service.follow(code).clicks());
  }

  @Test
  void editIsAtomic() {
    ShortLink original = service.shorten(alice, URL, 5, null);
    assertThrows(
        InvalidInputException.class,
        () -> service.edit(alice, original.code(), 50, Duration.ofDays(365)));
    assertEquals(original, service.getOwned(alice, original.code()));
  }

  @Test
  void expiredLinkCannotBeEdited() {
    String code = service.shorten(alice, URL, null, Duration.ofMinutes(1)).code();
    clock.advance(Duration.ofMinutes(1));
    assertThrows(
        LinkExpiredException.class, () -> service.edit(alice, code, null, Duration.ofHours(1)));
  }
}
