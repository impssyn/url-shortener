package ru.mephi.shortener.cli.command;

import java.util.List;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;

public final class DeleteCommand implements Command {

  @Override
  public String name() {
    return "delete";
  }

  @Override
  public String usage() {
    return "delete <короткая ссылка>";
  }

  @Override
  public String description() {
    return "удалить мою ссылку";
  }

  @Override
  public List<String> details() {
    return List.of("Пример:", "  delete clck.ru/aB3dE9");
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    String code = context.formatter().extractCode(args.requirePositional(0, "короткая ссылка"));
    context.service().delete(context.requireCurrentUser(), code);
    context.out().println("Ссылка " + context.formatter().format(code) + " удалена.");
  }
}
