package ru.mephi.shortener.cli.command;

import java.util.List;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;

public final class InfoCommand implements Command {

  @Override
  public String name() {
    return "info";
  }

  @Override
  public String usage() {
    return "info <короткая ссылка>";
  }

  @Override
  public String description() {
    return "подробности о моей ссылке";
  }

  @Override
  public List<String> details() {
    return List.of("Пример:", "  info clck.ru/aB3dE9");
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    String code = context.formatter().extractCode(args.requirePositional(0, "короткая ссылка"));
    context.printLink(context.service().getOwned(context.requireCurrentUser(), code));
  }
}
