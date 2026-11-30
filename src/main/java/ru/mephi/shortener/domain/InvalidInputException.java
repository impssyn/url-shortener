package ru.mephi.shortener.domain;

public class InvalidInputException extends ShortenerException {

  private static final long serialVersionUID = 1L;

  public InvalidInputException(String message) {
    super(message);
  }
}
