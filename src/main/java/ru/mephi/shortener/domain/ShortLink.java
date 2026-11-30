package ru.mephi.shortener.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ShortLink(
    String code,
    String originalUrl,
    UUID ownerId,
    Instant createdAt,
    Instant expiresAt,
    int clickLimit,
    int clicks) {

  public ShortLink {
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(originalUrl, "originalUrl");
    Objects.requireNonNull(ownerId, "ownerId");
    Objects.requireNonNull(createdAt, "createdAt");
    Objects.requireNonNull(expiresAt, "expiresAt");
    if (clickLimit <= 0) {
      throw new IllegalArgumentException("clickLimit must be positive: " + clickLimit);
    }
    if (clicks < 0) {
      throw new IllegalArgumentException("clicks must not be negative: " + clicks);
    }
  }

  public boolean isExpiredAt(Instant now) {
    return !now.isBefore(expiresAt);
  }

  public boolean isLimitReached() {
    return clicks >= clickLimit;
  }

  public int remainingClicks() {
    return Math.max(0, clickLimit - clicks);
  }

  public boolean isOwnedBy(UUID userId) {
    return ownerId.equals(userId);
  }

  public LinkStatus statusAt(Instant now) {
    if (isExpiredAt(now)) {
      return LinkStatus.EXPIRED;
    }
    return isLimitReached() ? LinkStatus.LIMIT_REACHED : LinkStatus.ACTIVE;
  }

  public ShortLink withClicks(int newClicks) {
    return new ShortLink(code, originalUrl, ownerId, createdAt, expiresAt, clickLimit, newClicks);
  }

  public ShortLink withClickLimit(int newLimit) {
    return new ShortLink(code, originalUrl, ownerId, createdAt, expiresAt, newLimit, clicks);
  }

  public ShortLink withExpiresAt(Instant newExpiresAt) {
    return new ShortLink(code, originalUrl, ownerId, createdAt, newExpiresAt, clickLimit, clicks);
  }
}
