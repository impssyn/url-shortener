package ru.mephi.shortener.cli.command;

import java.net.URI;
import java.util.List;
import ru.mephi.shortener.browser.BrowserException;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.Command;
import ru.mephi.shortener.cli.CommandArgs;
import ru.mephi.shortener.domain.ShortLink;

public final class OpenCommand implements Command {

  @Override
  public String name() {
    return "open";
  }

  @Override
  public String usage() {
    return "open <короткая ссылка>";
  }

  @Override
  public String description() {
    return "перейти по короткой ссылке (доступно любому, вход не нужен)";
  }

  @Override
  public List<String> details() {
    return List.of(
        "Короткую ссылку можно ввести и без команды open.",
        "Примеры:",
        "  open clck.ru/aB3dE9",
        "  clck.ru/aB3dE9",
        "  open aB3dE9");
  }

  @Override
  public void execute(CommandArgs args, CliContext context) {
    args.requireKnownOptions();
    String code = context.formatter().extractCode(args.requirePositional(0, "короткая ссылка"));
    ShortLink link = context.service().follow(code);
    context.out().println("Переход на " + link.originalUrl());
    if (context.browser().isPresent()) {
      try {
        context.browser().get().open(URI.create(link.originalUrl()));
      } catch (BrowserException | IllegalArgumentException e) {
        context
            .out()
            .println(
                "Не удалось открыть браузер ("
                    + e.getMessage()
                    + "). Откройте адрес вручную: "
                    + link.originalUrl());
      }
    } else {
      context.out().println("Открытие браузера отключено в конфигурации, откройте адрес вручную.");
    }
    context
        .out()
        .println(
            "Переход "
                + link.clicks()
                + " из "
                + link.clickLimit()
                + (link.isLimitReached()
                    ? ". Лимит исчерпан, ссылка заблокирована."
                    : ", осталось " + link.remainingClicks() + "."));
  }
}
