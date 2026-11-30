package ru.mephi.shortener.service;

import java.time.Duration;
import ru.mephi.shortener.config.AppConfig;
import ru.mephi.shortener.domain.Durations;
import ru.mephi.shortener.domain.InvalidInputException;

public final class LinkPolicy {

  private final Duration defaultTtl;
  private final Duration maxTtl;
  private final int defaultClickLimit;
  private final int maxClickLimit;

  public LinkPolicy(AppConfig config) {
    this(config.defaultTtl(), config.maxTtl(), config.defaultClickLimit(), config.maxClickLimit());
  }

  public LinkPolicy(Duration defaultTtl, Duration maxTtl, int defaultClickLimit, int maxLimit) {
    this.defaultTtl = defaultTtl;
    this.maxTtl = maxTtl;
    this.defaultClickLimit = defaultClickLimit;
    this.maxClickLimit = maxLimit;
  }

  public int resolveClickLimit(Integer requested) {
    if (requested == null) {
      return defaultClickLimit;
    }
    if (requested < 1 || requested > maxClickLimit) {
      throw new InvalidInputException(
          "Лимит переходов должен быть от 1 до "
              + maxClickLimit
              + ", получено: "
              + requested
              + ".");
    }
    return requested;
  }

  public Duration resolveTtl(Duration requested) {
    if (requested == null) {
      return defaultTtl;
    }
    if (requested.isNegative() || requested.isZero()) {
      throw new InvalidInputException("Время жизни должно быть больше нуля.");
    }
    if (requested.compareTo(maxTtl) > 0) {
      throw new InvalidInputException(
          "Время жизни не может превышать "
              + Durations.format(maxTtl)
              + ", получено: "
              + Durations.format(requested)
              + ".");
    }
    return requested;
  }
}
