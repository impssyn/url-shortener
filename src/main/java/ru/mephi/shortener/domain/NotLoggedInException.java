package ru.mephi.shortener.domain;

public class NotLoggedInException extends ShortenerException {

  private static final long serialVersionUID = 1L;

  public NotLoggedInException() {
    super(
        "Пользователь не выбран. Создайте ссылку командой shorten (будет создан новый пользователь)"
            + " или войдите командой login <UUID>.");
  }
}
