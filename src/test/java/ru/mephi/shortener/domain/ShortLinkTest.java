package ru.mephi.shortener.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ShortLinkTest {

  private static final Instant CREATED = Instant.parse("2025-05-15T10:00:00Z");
  private static final Instant EXPIRES = CREATED.plusSeconds(3600);
  private static final UUID OWNER = UUID.randomUUID();

  private static ShortLink link(int limit, int clicks) {
    return new ShortLink("abc123", "https://example.com", OWNER, CREATED, EXPIRES, limit, clicks);
  }

  @Test
  void expiresExactlyAtExpirationMoment() {
    ShortLink link = link(5, 0);
    assertFalse(link.isExpiredAt(EXPIRES.minusMillis(1)));
    assertTrue(link.isExpiredAt(EXPIRES));
    assertTrue(link.isExpiredAt(EXPIRES.plusSeconds(1)));
  }

  @Test
  void tracksLimit() {
    assertFalse(link(3, 2).isLimitReached());
    assertTrue(link(3, 3).isLimitReached());
    assertEquals(1, link(3, 2).remainingClicks());
    assertEquals(0, link(3, 3).remainingClicks());
  }

  @Test
  void reportsStatus() {
    assertEquals(LinkStatus.ACTIVE, link(3, 0).statusAt(CREATED));
    assertEquals(LinkStatus.LIMIT_REACHED, link(3, 3).statusAt(CREATED));
    assertEquals(LinkStatus.EXPIRED, link(3, 3).statusAt(EXPIRES));
  }

  @Test
  void knowsItsOwner() {
    assertTrue(link(1, 0).isOwnedBy(OWNER));
    assertFalse(link(1, 0).isOwnedBy(UUID.randomUUID()));
  }

  @Test
  void rejectsInvalidCounters() {
    assertThrows(IllegalArgumentException.class, () -> link(0, 0));
    assertThrows(IllegalArgumentException.class, () -> link(1, -1));
  }

  @Test
  void copiesAreIndependent() {
    ShortLink original = link(3, 1);
    ShortLink changed =
        original.withClicks(2).withClickLimit(10).withExpiresAt(EXPIRES.plusSeconds(5));
    assertEquals(1, original.clicks());
    assertEquals(3, original.clickLimit());
    assertEquals(2, changed.clicks());
    assertEquals(10, changed.clickLimit());
    assertEquals(EXPIRES.plusSeconds(5), changed.expiresAt());
  }
}
