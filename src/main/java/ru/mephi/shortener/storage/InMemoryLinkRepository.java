package ru.mephi.shortener.storage;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import ru.mephi.shortener.domain.ShortLink;
import ru.mephi.shortener.service.LinkRepository;

public class InMemoryLinkRepository implements LinkRepository {

  private static final Comparator<ShortLink> BY_CREATION =
      Comparator.comparing(ShortLink::createdAt).thenComparing(ShortLink::code);

  private final Map<String, ShortLink> byCode = new ConcurrentHashMap<>();

  @Override
  public void save(ShortLink link) {
    byCode.put(link.code(), link);
  }

  @Override
  public Optional<ShortLink> findByCode(String code) {
    return Optional.ofNullable(byCode.get(code));
  }

  @Override
  public List<ShortLink> findByOwner(UUID ownerId) {
    return byCode.values().stream().filter(l -> l.isOwnedBy(ownerId)).sorted(BY_CREATION).toList();
  }

  @Override
  public List<ShortLink> findAll() {
    return byCode.values().stream().sorted(BY_CREATION).toList();
  }

  @Override
  public boolean existsByCode(String code) {
    return byCode.containsKey(code);
  }

  @Override
  public void delete(String code) {
    byCode.remove(code);
  }
}
