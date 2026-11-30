package ru.mephi.shortener.cli;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class CommandRegistry {

  private final List<Command> commands = new ArrayList<>();
  private final Map<String, Command> byName = new LinkedHashMap<>();

  public CommandRegistry register(Command command) {
    commands.add(command);
    put(command.name(), command);
    return this;
  }

  private void put(String name, Command command) {
    if (byName.putIfAbsent(name.toLowerCase(Locale.ROOT), command) != null) {
      throw new IllegalArgumentException("Duplicate command name: " + name);
    }
  }

  public Optional<Command> find(String name) {
    return Optional.ofNullable(byName.get(name.toLowerCase(Locale.ROOT)));
  }

  public List<Command> all() {
    return List.copyOf(commands);
  }
}
