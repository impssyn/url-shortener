package ru.mephi.shortener.domain;

public enum LinkStatus {
  ACTIVE("активна"),
  LIMIT_REACHED("лимит исчерпан"),
  EXPIRED("срок истёк");

  private final String title;

  LinkStatus(String title) {
    this.title = title;
  }

  public String title() {
    return title;
  }
}
