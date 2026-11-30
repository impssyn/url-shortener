package ru.mephi.shortener.service;

import java.util.Locale;
import ru.mephi.shortener.domain.InvalidInputException;

public final class ShortUrlFormatter {

  private final String baseUrl;
  private final String baseWithoutScheme;

  public ShortUrlFormatter(String baseUrl) {
    this.baseUrl = baseUrl;
    this.baseWithoutScheme = stripScheme(baseUrl).toLowerCase(Locale.ROOT);
  }

  public String format(String code) {
    return baseUrl + code;
  }

  public boolean isShortUrl(String input) {
    return input != null
        && stripScheme(input.trim()).toLowerCase(Locale.ROOT).startsWith(baseWithoutScheme);
  }

  /** Принимает clck.ru/abc, https://clck.ru/abc или просто abc. */
  public String extractCode(String input) {
    if (input == null || input.isBlank()) {
      throw new InvalidInputException("Не указана короткая ссылка.");
    }
    String value = stripScheme(input.trim());
    if (value.toLowerCase(Locale.ROOT).startsWith(baseWithoutScheme)) {
      value = value.substring(baseWithoutScheme.length());
    }
    while (value.endsWith("/")) {
      value = value.substring(0, value.length() - 1);
    }
    if (value.isEmpty() || !value.matches("[0-9A-Za-z]+")) {
      throw new InvalidInputException(
          "Некорректная короткая ссылка '" + input.trim() + "'. Пример: " + format("aB3dE9"));
    }
    return value;
  }

  private static String stripScheme(String value) {
    int idx = value.indexOf("://");
    return idx >= 0 ? value.substring(idx + 3) : value;
  }
}
