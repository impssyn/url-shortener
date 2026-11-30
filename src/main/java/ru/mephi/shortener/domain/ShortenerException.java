package ru.mephi.shortener.domain;

/** Сообщение такого исключения показывается пользователю как есть. */
public class ShortenerException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public ShortenerException(String message) {
    super(message);
  }
}
