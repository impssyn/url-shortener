package ru.mephi.shortener.cli.command;

import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;

public final class LogoutCommand implements Command {

  @Override
  public String name() {
    return "logout";
  }

  @Override
  public String usage() {
    return "logout";
  }

  @Override
  public String description() {
    return "выйти из текущего пользователя (следующий shorten создаст нового)";
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    if (context.currentUser().isEmpty()) {
      context.out().println("Вы и так не вошли.");
      return;
    }
    context.out().println("Вы вышли. Чтобы вернуться: login " + context.requireCurrentUser());
    context.setCurrentUser(null);
  }
}
