package ru.mephi.shortener.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class DurationsTest {

  @Test
  void parsesAllUnits() {
    assertEquals(Duration.ofSeconds(30), Durations.parse("30s"));
    assertEquals(Duration.ofMinutes(15), Durations.parse("15m"));
    assertEquals(Duration.ofHours(2), Durations.parse("2h"));
    assertEquals(Duration.ofDays(1), Durations.parse("1d"));
  }

  @Test
  void ignoresCaseAndSpaces() {
    assertEquals(Duration.ofHours(2), Durations.parse(" 2 H "));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "  ", "abc", "10", "h", "-5m", "0s", "1.5h", "10w", "99999999999s"})
  void rejectsInvalidValues(String text) {
    assertThrows(InvalidInputException.class, () -> Durations.parse(text));
  }

  @Test
  void formatsForHumans() {
    assertEquals("1 д 2 ч 3 мин 4 с", Durations.format(Duration.parse("P1DT2H3M4S")));
    assertEquals("2 ч", Durations.format(Duration.ofHours(2)));
    assertEquals("0 с", Durations.format(Duration.ofSeconds(-5)));
    assertEquals("менее 1 с", Durations.format(Duration.ofMillis(300)));
  }
}
