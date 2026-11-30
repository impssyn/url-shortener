package ru.mephi.shortener.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.mephi.shortener.domain.ShortLink;

/** Реализации должны быть потокобезопасными. */
public interface LinkRepository {

  void save(ShortLink link);

  Optional<ShortLink> findByCode(String code);

  /** Ссылки пользователя в порядке создания. */
  List<ShortLink> findByOwner(UUID ownerId);

  List<ShortLink> findAll();

  boolean existsByCode(String code);

  void delete(String code);
}
