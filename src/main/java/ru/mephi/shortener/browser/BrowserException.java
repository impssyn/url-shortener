package ru.mephi.shortener.browser;

public class BrowserException extends Exception {

  private static final long serialVersionUID = 1L;

  public BrowserException(String message, Throwable cause) {
    super(message, cause);
  }

  public BrowserException(String message) {
    super(message);
  }
}
