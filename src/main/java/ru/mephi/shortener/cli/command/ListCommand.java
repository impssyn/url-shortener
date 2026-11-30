package ru.mephi.shortener.cli.command;

import java.util.List;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;
import ru.mephi.shortener.domain.ShortLink;

public final class ListCommand implements Command {

  @Override
  public String name() {
    return "list";
  }

  @Override
  public String usage() {
    return "list";
  }

  @Override
  public String description() {
    return "показать мои ссылки";
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    List<ShortLink> links = context.service().listOwned(context.requireCurrentUser());
    if (links.isEmpty()) {
      context.out().println("У вас пока нет ссылок. Создайте первую: shorten https://example.com");
      return;
    }
    context.out().println("Ваши ссылки (" + links.size() + "):");
    for (ShortLink link : links) {
      context
          .out()
          .println(
              "  "
                  + context.formatter().format(link.code())
                  + " -> "
                  + link.originalUrl()
                  + " | переходы "
                  + link.clicks()
                  + "/"
                  + link.clickLimit()
                  + (link.isLimitReached() ? " (заблокирована)" : "")
                  + " | осталось "
                  + context.timeLeft(link));
    }
  }
}
