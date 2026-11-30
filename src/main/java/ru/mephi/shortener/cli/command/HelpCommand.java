package ru.mephi.shortener.cli.command;

import java.util.Optional;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;
import ru.mephi.shortener.cli.CommandRegistry;
import ru.mephi.shortener.domain.InvalidInputException;

public final class HelpCommand implements Command {

  private final CommandRegistry registry;

  public HelpCommand(CommandRegistry registry) {
    this.registry = registry;
  }

  @Override
  public String name() {
    return "help";
  }

  @Override
  public String usage() {
    return "help [команда]";
  }

  @Override
  public String description() {
    return "показать справку";
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    Optional<String> topic = args.positional(0);
    if (topic.isPresent()) {
      Command command =
          registry
              .find(topic.get())
              .orElseThrow(
                  () ->
                      new InvalidInputException(
                          "Неизвестная команда '" + topic.get() + "'. Введите help для списка."));
      printDetails(command, context);
      return;
    }
    context.out().println("Команды:");
    int width = registry.all().stream().mapToInt(c -> c.usage().length()).max().orElse(0);
    for (Command command : registry.all()) {
      context.out().println("  " + pad(command.usage(), width) + "  " + command.description());
    }
    context.out().println();
    context.out().println("Длительность: число и единица — 30s, 15m, 2h, 1d.");
    context.out().println("Подробности и примеры: help <команда>, например help shorten.");
    context.out().println("Быстрый старт:");
    context.out().println("  shorten https://example.com --limit 3 --ttl 1h");
    context.out().println("  open " + context.formatter().format("<код>"));
  }

  private static void printDetails(Command command, CliContext context) {
    context.out().println(command.usage() + " — " + command.description());
    command.details().forEach(context.out()::println);
  }

  private static String pad(String text, int width) {
    return text + " ".repeat(Math.max(0, width - text.length()));
  }
}
