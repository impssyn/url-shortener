package ru.mephi.shortener.cli.command;

import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;

public final class ExitCommand implements Command {

  @Override
  public String name() {
    return "exit";
  }

  @Override
  public String usage() {
    return "exit";
  }

  @Override
  public String description() {
    return "выйти из приложения";
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    context.out().println("До свидания!");
    context.requestExit();
  }
}
