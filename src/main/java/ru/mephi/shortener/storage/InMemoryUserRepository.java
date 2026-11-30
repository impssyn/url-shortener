package ru.mephi.shortener.storage;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ru.mephi.shortener.service.UserRepository;

public class InMemoryUserRepository implements UserRepository {

  private final Set<UUID> users = ConcurrentHashMap.newKeySet();

  @Override
  public boolean add(UUID userId) {
    return users.add(userId);
  }

  @Override
  public boolean exists(UUID userId) {
    return users.contains(userId);
  }
}
