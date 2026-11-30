package ru.mephi.shortener.domain;

public class UserNotFoundException extends ShortenerException {

  private static final long serialVersionUID = 1L;

  public UserNotFoundException(java.util.UUID userId) {
    super("Пользователь " + userId + " не найден.");
  }
}
