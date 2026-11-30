package ru.mephi.shortener.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Notification(
    UUID recipient, NotificationType type, String code, String message, Instant createdAt) {

  public Notification {
    Objects.requireNonNull(recipient, "recipient");
    Objects.requireNonNull(type, "type");
    Objects.requireNonNull(code, "code");
    Objects.requireNonNull(message, "message");
    Objects.requireNonNull(createdAt, "createdAt");
  }
}
