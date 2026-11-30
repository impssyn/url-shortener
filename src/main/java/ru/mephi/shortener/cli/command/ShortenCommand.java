package ru.mephi.shortener.cli.command;

import java.time.Duration;
import java.util.List;
import java.util.UUID;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;
import ru.mephi.shortener.domain.Durations;
import ru.mephi.shortener.domain.InvalidInputException;
import ru.mephi.shortener.domain.ShortLink;

public final class ShortenCommand implements Command {

  @Override
  public String name() {
    return "shorten";
  }

  @Override
  public String usage() {
    return "shorten <url> [--limit N] [--ttl ДЛИТЕЛЬНОСТЬ]";
  }

  @Override
  public String description() {
    return "сократить ссылку (без входа создаётся новый пользователь)";
  }

  @Override
  public List<String> details() {
    return List.of(
        "--limit, -l   максимальное число переходов (по умолчанию из конфигурации)",
        "--ttl, -t     время жизни: 30s, 15m, 2h, 1d (по умолчанию из конфигурации)",
        "Примеры:",
        "  shorten https://www.baeldung.com/java-9-http-client",
        "  shorten https://example.com --limit 3 --ttl 2h");
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions("limit", "l", "ttl", "t");
    if (args.positionalCount() > 1) {
      throw new InvalidInputException(
          "Слишком много аргументов. URL не должен содержать пробелов. Формат: " + usage());
    }
    String url = args.requirePositional(0, "URL (например, shorten https://example.com)");
    Integer limit = args.intOption("limit", "l").orElse(null);
    Duration ttl = args.option("ttl", "t").map(Durations::parse).orElse(null);

    boolean newUser = context.currentUser().isEmpty();
    ShortLink link =
        newUser
            ? context.service().shortenAsNewUser(url, limit, ttl)
            : context.service().shorten(context.requireCurrentUser(), url, limit, ttl);
    UUID user = link.ownerId();
    context.setCurrentUser(user);
    if (newUser) {
      context.out().println("Создан новый пользователь. Ваш UUID: " + user);
      context
          .out()
          .println("Сохраните его: он нужен для входа (login <UUID>) и управления ссылками.");
    }
    context.out().println("Ссылка создана:");
    context.printLink(link);
    context.out().println("Перейти: open " + context.formatter().format(link.code()));
  }
}
