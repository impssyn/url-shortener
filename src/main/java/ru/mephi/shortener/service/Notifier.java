package ru.mephi.shortener.service;

import ru.mephi.shortener.domain.Notification;

@FunctionalInterface
public interface Notifier {

  void send(Notification notification);
}
