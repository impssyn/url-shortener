package ru.mephi.shortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import ru.mephi.shortener.domain.InvalidInputException;

class LinkPolicyTest {

  private final LinkPolicy policy =
      new LinkPolicy(Duration.ofHours(24), Duration.ofDays(7), 10, 100);

  @Test
  void usesDefaultsWhenNothingRequested() {
    assertEquals(10, policy.resolveClickLimit(null));
    assertEquals(Duration.ofHours(24), policy.resolveTtl(null));
  }

  @Test
  void acceptsValuesWithinBounds() {
    assertEquals(1, policy.resolveClickLimit(1));
    assertEquals(100, policy.resolveClickLimit(100));
    assertEquals(Duration.ofDays(7), policy.resolveTtl(Duration.ofDays(7)));
    assertEquals(Duration.ofSeconds(1), policy.resolveTtl(Duration.ofSeconds(1)));
  }

  @Test
  void rejectsLimitOutOfBounds() {
    assertThrows(InvalidInputException.class, () -> policy.resolveClickLimit(0));
    assertThrows(InvalidInputException.class, () -> policy.resolveClickLimit(-3));
    assertThrows(InvalidInputException.class, () -> policy.resolveClickLimit(101));
  }

  @Test
  void rejectsTtlOutOfBounds() {
    assertThrows(InvalidInputException.class, () -> policy.resolveTtl(Duration.ZERO));
    assertThrows(InvalidInputException.class, () -> policy.resolveTtl(Duration.ofSeconds(-1)));
    assertThrows(InvalidInputException.class, () -> policy.resolveTtl(Duration.ofDays(8)));
  }
}
