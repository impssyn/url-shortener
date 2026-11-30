package ru.mephi.shortener.cli.command;

import java.util.List;
import java.util.UUID;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;
import ru.mephi.shortener.domain.InvalidInputException;
import ru.mephi.shortener.domain.UserNotFoundException;

public final class LoginCommand implements Command {

  @Override
  public String name() {
    return "login";
  }

  @Override
  public String usage() {
    return "login <UUID>";
  }

  @Override
  public String description() {
    return "войти под существующим пользователем";
  }

  @Override
  public List<String> details() {
    return List.of("Пример:", "  login 3f2b8c1e-5d47-4a9b-8e6f-0c1d2e3f4a5b");
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    String raw = args.requirePositional(0, "UUID пользователя");
    // UUID.fromString принимает и сокращённые записи вроде 1-1-1-1-1, поэтому проверяем формат сами
    if (!raw.matches("(?i)[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}")) {
      throw new InvalidInputException(
          "'" + raw + "' не похоже на UUID. Пример: 3f2b8c1e-5d47-4a9b-8e6f-0c1d2e3f4a5b");
    }
    UUID userId = UUID.fromString(raw);
    if (!context.service().userExists(userId)) {
      throw new UserNotFoundException(userId);
    }
    context.setCurrentUser(userId);
    context.out().println("Вы вошли как " + userId);
  }
}
