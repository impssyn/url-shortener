package ru.mephi.shortener.domain;

public class AccessDeniedException extends ShortenerException {

  private static final long serialVersionUID = 1L;

  public AccessDeniedException(String code) {
    super(
        "Ссылка '"
            + code
            + "' принадлежит другому пользователю: изменять и удалять её может только владелец.");
  }
}
