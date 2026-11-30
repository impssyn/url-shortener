package ru.mephi.shortener.service;

import java.util.UUID;

public interface UserRepository {

  boolean add(UUID userId);

  boolean exists(UUID userId);
}
