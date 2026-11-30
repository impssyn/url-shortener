package ru.mephi.shortener.cli;

import java.util.List;

public interface Command {

  String name();

  String usage();

  String description();

  default List<String> details() {
    return List.of();
  }

  void execute(CommandArgs args, CliContext context);
}
