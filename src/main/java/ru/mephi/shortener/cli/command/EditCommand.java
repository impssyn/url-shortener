package ru.mephi.shortener.cli.command;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;
import ru.mephi.shortener.domain.Durations;
import ru.mephi.shortener.domain.InvalidInputException;
import ru.mephi.shortener.domain.ShortLink;

public final class EditCommand implements Command {

  @Override
  public String name() {
    return "edit";
  }

  @Override
  public String usage() {
    return "edit <короткая ссылка> [--limit N] [--ttl ДЛИТЕЛЬНОСТЬ]";
  }

  @Override
  public String description() {
    return "изменить лимит переходов и/или срок жизни моей ссылки";
  }

  @Override
  public List<String> details() {
    return List.of(
        "--limit, -l   новый лимит переходов (больше числа уже совершённых переходов)",
        "--ttl, -t     новый срок жизни, отсчитывается от текущего момента",
        "Примеры:",
        "  edit clck.ru/aB3dE9 --limit 50",
        "  edit clck.ru/aB3dE9 --ttl 3d --limit 100");
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions("limit", "l", "ttl", "t");
    UUID user = context.requireCurrentUser();
    String code = context.formatter().extractCode(args.requirePositional(0, "короткая ссылка"));
    Optional<Integer> limit = args.intOption("limit", "l");
    Optional<Duration> ttl = args.option("ttl", "t").map(Durations::parse);
    if (limit.isEmpty() && ttl.isEmpty()) {
      throw new InvalidInputException("Укажите, что изменить: --limit N и/или --ttl ДЛИТЕЛЬНОСТЬ.");
    }
    ShortLink link = context.service().edit(user, code, limit.orElse(null), ttl.orElse(null));
    context.out().println("Ссылка обновлена:");
    context.printLink(link);
  }
}
