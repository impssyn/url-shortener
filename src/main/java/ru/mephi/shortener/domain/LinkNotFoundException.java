package ru.mephi.shortener.domain;

public class LinkNotFoundException extends ShortenerException {

  private static final long serialVersionUID = 1L;

  public LinkNotFoundException(String code) {
    super("Ссылка с кодом '" + code + "' не найдена (возможно, она удалена или её срок истёк).");
  }
}
