package ru.mephi.shortener.cli.command;

import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;

public final class WhoAmICommand implements Command {

  @Override
  public String name() {
    return "whoami";
  }

  @Override
  public String usage() {
    return "whoami";
  }

  @Override
  public String description() {
    return "показать мой UUID";
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    context
        .currentUser()
        .ifPresentOrElse(
            user -> context.out().println("Ваш UUID: " + user),
            () ->
                context
                    .out()
                    .println(
                        "Вы не вошли. Создайте ссылку (shorten <url>) или войдите (login <UUID>)."));
  }
}
