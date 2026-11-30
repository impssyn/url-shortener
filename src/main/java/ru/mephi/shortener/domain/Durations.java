package ru.mephi.shortener.domain;

import java.time.Duration;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Durations {

  private static final Pattern FORMAT = Pattern.compile("(\\d{1,9})\\s*([smhd])");

  private Durations() {}

  public static Duration parse(String text) {
    if (text == null || text.isBlank()) {
      throw new InvalidInputException("Не указана длительность. Примеры: 30s, 15m, 2h, 1d.");
    }
    Matcher matcher = FORMAT.matcher(text.trim().toLowerCase(Locale.ROOT));
    if (!matcher.matches()) {
      throw new InvalidInputException(
          "Некорректная длительность '"
              + text.trim()
              + "'. Используйте число и единицу: s — секунды, m — минуты, h — часы, d — сутки"
              + " (например, 30s, 15m, 2h, 1d).");
    }
    long amount = Long.parseLong(matcher.group(1));
    if (amount <= 0) {
      throw new InvalidInputException("Длительность должна быть больше нуля: '" + text + "'.");
    }
    return switch (matcher.group(2)) {
      case "s" -> Duration.ofSeconds(amount);
      case "m" -> Duration.ofMinutes(amount);
      case "h" -> Duration.ofHours(amount);
      case "d" -> Duration.ofDays(amount);
      default -> throw new IllegalStateException("Unexpected unit: " + matcher.group(2));
    };
  }

  public static String format(Duration duration) {
    if (duration.isNegative() || duration.isZero()) {
      return "0 с";
    }
    StringBuilder result = new StringBuilder();
    append(result, duration.toDaysPart(), "д");
    append(result, duration.toHoursPart(), "ч");
    append(result, duration.toMinutesPart(), "мин");
    append(result, duration.toSecondsPart(), "с");
    return result.length() == 0 ? "менее 1 с" : result.toString();
  }

  private static void append(StringBuilder target, long value, String unit) {
    if (value > 0) {
      if (target.length() > 0) {
        target.append(' ');
      }
      target.append(value).append(' ').append(unit);
    }
  }
}
