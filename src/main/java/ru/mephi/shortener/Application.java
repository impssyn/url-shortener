package ru.mephi.shortener;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Optional;
import ru.mephi.shortener.browser.BrowserOpener;
import ru.mephi.shortener.browser.SystemBrowserOpener;
import ru.mephi.shortener.cli.CliContext;
import ru.mephi.shortener.cli.CommandRegistry;
import ru.mephi.shortener.cli.ConsoleApp;
import ru.mephi.shortener.cli.command.DeleteCommand;
import ru.mephi.shortener.cli.command.EditCommand;
import ru.mephi.shortener.cli.command.ExitCommand;
import ru.mephi.shortener.cli.command.HelpCommand;
import ru.mephi.shortener.cli.command.InfoCommand;
import ru.mephi.shortener.cli.command.ListCommand;
import ru.mephi.shortener.cli.command.LoginCommand;
import ru.mephi.shortener.cli.command.LogoutCommand;
import ru.mephi.shortener.cli.command.OpenCommand;
import ru.mephi.shortener.cli.command.ShortenCommand;
import ru.mephi.shortener.cli.command.WhoAmICommand;
import ru.mephi.shortener.config.AppConfig;
import ru.mephi.shortener.config.ConfigurationException;
import ru.mephi.shortener.notification.NotificationInbox;
import ru.mephi.shortener.scheduling.ExpiredLinkCleaner;
import ru.mephi.shortener.service.Base62CodeGenerator;
import ru.mephi.shortener.service.LinkPolicy;
import ru.mephi.shortener.service.LinkRepository;
import ru.mephi.shortener.service.LinkService;
import ru.mephi.shortener.service.ShortUrlFormatter;
import ru.mephi.shortener.service.UrlValidator;
import ru.mephi.shortener.service.UserRepository;
import ru.mephi.shortener.storage.InMemoryLinkRepository;
import ru.mephi.shortener.storage.InMemoryUserRepository;

public final class Application {

  static final Path DEFAULT_CONFIG_FILE = Path.of("shortener.properties");

  private Application() {}

  public static void main(String[] args) {
    PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
    try {
      AppConfig config = AppConfig.load(configFile(args));
      BufferedReader in =
          new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
      run(config, in, out, Clock.systemDefaultZone());
    } catch (ConfigurationException e) {
      out.println("Не удалось запустить приложение: " + e.getMessage());
      System.exit(1);
    }
  }

  static void run(AppConfig config, BufferedReader in, PrintStream out, Clock clock) {
    Optional<BrowserOpener> browser =
        config.browserEnabled() ? Optional.of(new SystemBrowserOpener()) : Optional.empty();
    Assembly app = assemble(config, in, out, clock, browser);
    try (ExpiredLinkCleaner cleaner = app.cleaner()) {
      cleaner.start();
      app.console().run();
    }
  }

  record Assembly(ConsoleApp console, LinkService service, ExpiredLinkCleaner cleaner) {}

  static Assembly assemble(
      AppConfig config,
      BufferedReader in,
      PrintStream out,
      Clock clock,
      Optional<BrowserOpener> browser) {
    LinkRepository links = new InMemoryLinkRepository();
    UserRepository users = new InMemoryUserRepository();
    NotificationInbox inbox = new NotificationInbox();
    ShortUrlFormatter formatter = new ShortUrlFormatter(config.baseUrl());
    LinkService service =
        new LinkService(
            links,
            users,
            new Base62CodeGenerator(config.codeLength()),
            new UrlValidator(config.maxUrlLength()),
            new LinkPolicy(config),
            formatter,
            inbox,
            clock);
    CliContext context = new CliContext(out, service, formatter, browser, clock);

    OpenCommand open = new OpenCommand();
    CommandRegistry registry = new CommandRegistry();
    registry
        .register(new ShortenCommand())
        .register(open)
        .register(new ListCommand())
        .register(new InfoCommand())
        .register(new EditCommand())
        .register(new DeleteCommand())
        .register(new LoginCommand())
        .register(new LogoutCommand())
        .register(new WhoAmICommand())
        .register(new HelpCommand(registry))
        .register(new ExitCommand());

    return new Assembly(
        new ConsoleApp(in, context, registry, inbox, open),
        service,
        new ExpiredLinkCleaner(service, config.cleanupInterval()));
  }

  static Optional<Path> configFile(String[] args) {
    for (int i = 0; i < args.length; i++) {
      if (args[i].equals("--config") || args[i].equals("-c")) {
        if (i + 1 >= args.length) {
          throw new ConfigurationException("После " + args[i] + " укажите путь к файлу");
        }
        return Optional.of(Path.of(args[i + 1]));
      }
      if (args[i].startsWith("--config=")) {
        return Optional.of(Path.of(args[i].substring("--config=".length())));
      }
    }
    return Files.isRegularFile(DEFAULT_CONFIG_FILE)
        ? Optional.of(DEFAULT_CONFIG_FILE)
        : Optional.empty();
  }
}
