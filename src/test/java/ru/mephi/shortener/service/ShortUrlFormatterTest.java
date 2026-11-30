package ru.mephi.shortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.mephi.shortener.domain.InvalidInputException;

class ShortUrlFormatterTest {

  private final ShortUrlFormatter formatter = new ShortUrlFormatter("clck.ru/");

  @Test
  void formatsCode() {
    assertEquals("clck.ru/aB3dE9", formatter.format("aB3dE9"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {"clck.ru/aB3dE9", "https://clck.ru/aB3dE9", "CLCK.RU/aB3dE9/", " aB3dE9 "})
  void extractsCodeFromAnyForm(String input) {
    assertEquals("aB3dE9", formatter.extractCode(input));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "clck.ru/", "clck.ru/a b", "other.site/abc", "abc!", "../etc"})
  void rejectsInvalidShortUrls(String input) {
    assertThrows(InvalidInputException.class, () -> formatter.extractCode(input));
  }

  @Test
  void recognisesOwnShortUrls() {
    assertTrue(formatter.isShortUrl("clck.ru/abc"));
    assertTrue(formatter.isShortUrl("http://clck.ru/abc"));
    assertFalse(formatter.isShortUrl("shorten"));
    assertFalse(formatter.isShortUrl(null));
  }
}
