package ru.mephi.shortener.cli;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ru.mephi.shortener.domain.InvalidInputException;

public final class CommandArgs {

  private final List<String> positional;
  private final Map<String, String> options;

  private CommandArgs(List<String> positional, Map<String, String> options) {
    this.positional = List.copyOf(positional);
    this.options = Map.copyOf(options);
  }

  public static CommandArgs parse(List<String> tokens) {
    List<String> positional = new ArrayList<>();
    Map<String, String> options = new HashMap<>();
    for (int i = 0; i < tokens.size(); i++) {
      String token = tokens.get(i);
      if (isOption(token)) {
        String name = token.replaceFirst("^--?", "");
        String value;
        int eq = name.indexOf('=');
        if (eq >= 0) {
          value = name.substring(eq + 1);
          name = name.substring(0, eq);
        } else if (i + 1 < tokens.size()) {
          value = tokens.get(++i);
        } else {
          throw new InvalidInputException("Для опции " + token + " не указано значение.");
        }
        if (options.put(name, value) != null) {
          throw new InvalidInputException("Опция " + token + " указана несколько раз.");
        }
      } else {
        positional.add(token);
      }
    }
    return new CommandArgs(positional, options);
  }

  private static boolean isOption(String token) {
    return token.startsWith("-") && token.length() > 1 && !Character.isDigit(token.charAt(1));
  }

  public int positionalCount() {
    return positional.size();
  }

  public Optional<String> positional(int index) {
    return index < positional.size() ? Optional.of(positional.get(index)) : Optional.empty();
  }

  public String requirePositional(int index, String what) {
    return positional(index)
        .orElseThrow(() -> new InvalidInputException("Не указан аргумент: " + what + "."));
  }

  public Optional<String> option(String... names) {
    for (String name : names) {
      String value = options.get(name);
      if (value != null) {
        return Optional.of(value);
      }
    }
    return Optional.empty();
  }

  public Optional<Integer> intOption(String... names) {
    return option(names)
        .map(
            value -> {
              try {
                return Integer.parseInt(value.trim());
              } catch (NumberFormatException e) {
                throw new InvalidInputException(
                    "Значение опции --" + names[0] + " должно быть целым числом: '" + value + "'.");
              }
            });
  }

  // опечатка в имени опции должна давать ошибку, а не молча игнорироваться
  public void requireKnownOptions(String... known) {
    List<String> allowed = List.of(known);
    for (String name : options.keySet()) {
      if (!allowed.contains(name)) {
        throw new InvalidInputException("Неизвестная опция: " + name + ".");
      }
    }
  }
}
