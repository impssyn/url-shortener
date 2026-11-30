package ru.mephi.shortener.cli;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import ru.mephi.shortener.cli.command.OpenCommand;
import ru.mephi.shortener.domain.Notification;
import ru.mephi.shortener.domain.ShortenerException;
import ru.mephi.shortener.notification.NotificationInbox;

public final class ConsoleApp {

  private static final System.Logger LOG = System.getLogger(ConsoleApp.class.getName());

  private final BufferedReader in;
  private final CliContext context;
  private final CommandRegistry registry;
  private final NotificationInbox inbox;
  private final OpenCommand openCommand;

  public ConsoleApp(
      BufferedReader in,
      CliContext context,
      CommandRegistry registry,
      NotificationInbox inbox,
      OpenCommand openCommand) {
    this.in = in;
    this.context = context;
    this.registry = registry;
    this.inbox = inbox;
    this.openCommand = openCommand;
  }

  public void run() {
    context.out().println("Сервис сокращения ссылок. Введите help для списка команд.");
    while (!context.isExitRequested()) {
      showNotifications();
      context.out().print(prompt());
      context.out().flush();
      String line;
      try {
        line = in.readLine();
      } catch (IOException e) {
        context.out().println("Ошибка чтения ввода: " + e.getMessage());
        return;
      }
      if (line == null) {
        context.out().println();
        return;
      }
      execute(line);
    }
  }

  public void execute(String line) {
    List<String> tokens = tokenize(line);
    if (tokens.isEmpty()) {
      return;
    }
    String name = tokens.get(0);
    CommandArgs args;
    try {
      args = CommandArgs.parse(tokens.subList(1, tokens.size()));
      var command = registry.find(name);
      if (command.isPresent()) {
        command.get().execute(args, context);
      } else if (context.formatter().isShortUrl(name)) {
        openCommand.execute(CommandArgs.parse(tokens), context);
      } else {
        context
            .out()
            .println("Неизвестная команда '" + name + "'. Введите help для списка команд.");
      }
    } catch (ShortenerException e) {
      context.out().println("Ошибка: " + e.getMessage());
    } catch (RuntimeException e) {
      LOG.log(System.Logger.Level.ERROR, "Непредвиденная ошибка при выполнении: " + line, e);
      context.out().println("Внутренняя ошибка: " + e + ". Попробуйте ещё раз.");
    }
  }

  public void showNotifications() {
    context
        .currentUser()
        .ifPresent(
            user -> {
              for (Notification n : inbox.drain(user)) {
                context
                    .out()
                    .println(
                        "[Уведомление " + context.formatTime(n.createdAt()) + "] " + n.message());
              }
            });
  }

  private String prompt() {
    return context
        .currentUser()
        .map(user -> "[" + user.toString().substring(0, 8) + "]> ")
        .orElse("> ");
  }

  static List<String> tokenize(String line) {
    String trimmed = line.strip();
    return trimmed.isEmpty() ? List.of() : Arrays.asList(trimmed.split("\\s+"));
  }
}
