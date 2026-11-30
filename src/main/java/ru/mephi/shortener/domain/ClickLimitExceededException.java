package ru.mephi.shortener.domain;

public class ClickLimitExceededException extends ShortenerException {

  private static final long serialVersionUID = 1L;

  public ClickLimitExceededException(String code, int limit) {
    super(
        "Лимит переходов по ссылке '"
            + code
            + "' исчерпан ("
            + limit
            + " из "
            + limit
            + "), ссылка заблокирована. Владелец может увеличить лимит командой edit.");
  }
}
