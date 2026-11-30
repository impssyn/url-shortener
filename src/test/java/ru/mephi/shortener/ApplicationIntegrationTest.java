package ru.mephi.shortener;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.mephi.shortener.browser.BrowserException;
import ru.mephi.shortener.config.AppConfig;
import ru.mephi.shortener.config.ConfigurationException;

class ApplicationIntegrationTest {

  private static final String URL = "https://www.baeldung.com/java-9-http-client";
  private static final Pattern SHORT_URL = Pattern.compile("clck\\.ru/([0-9A-Za-z]{6})");
  private static final Pattern UUID_PATTERN =
      Pattern.compile("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

  @TempDir Path tempDir;

  private final MutableClock clock = new MutableClock();
  private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
  private final List<URI> opened = new ArrayList<>();
  private Application.Assembly app;

  @BeforeEach
  void setUp() {
    app = start(config(""));
  }

  private AppConfig config(String overrides) {
    Properties properties = new Properties();
    properties.setProperty("shortener.base-url", "clck.ru/");
    properties.setProperty("shortener.code-length", "6");
    properties.setProperty("shortener.ttl.default", "24h");
    properties.setProperty("shortener.ttl.max", "30d");
    properties.setProperty("shortener.limit.default", "10");
    properties.setProperty("shortener.limit.max", "1000");
    properties.setProperty("shortener.cleanup.interval", "1s");
    properties.setProperty("shortener.url.max-length", "2048");
    properties.setProperty("shortener.browser.enabled", "true");
    try {
      properties.load(new StringReader(overrides));
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    return AppConfig.fromProperties(properties);
  }

  private Application.Assembly start(AppConfig config) {
    PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    return Application.assemble(
        config, new BufferedReader(new StringReader("")), out, clock, Optional.of(opened::add));
  }

  /** Выполняет команду и возвращает то, что она напечатала (включая уведомления после неё). */
  private String run(String line) {
    buffer.reset();
    app.console().execute(line);
    app.console().showNotifications();
    return buffer.toString(StandardCharsets.UTF_8);
  }

  private static String find(Pattern pattern, String text) {
    Matcher matcher = pattern.matcher(text);
    assertTrue(matcher.find(), "не найдено " + pattern + " в выводе:\n" + text);
    return matcher.group();
  }

  @Test
  void firstShortenCreatesUserAndRedirectOpensOriginalUrl() {
    String created = run("shorten " + URL);
    String uuid = find(UUID_PATTERN, created);
    String shortUrl = find(SHORT_URL, created);
    assertTrue(created.contains("Создан новый пользователь"));
    assertTrue(run("whoami").contains(uuid));

    String followed = run("open " + shortUrl);
    assertEquals(List.of(URI.create(URL)), opened);
    assertTrue(followed.contains("Переход 1 из 10"), followed);

    run(shortUrl); // короткую ссылку можно ввести и без команды
    assertEquals(2, opened.size());
  }

  @Test
  void sameUrlGivesDifferentLinksToDifferentUsers() {
    String first = run("shorten " + URL);
    run("logout");
    String second = run("shorten " + URL);
    assertNotEquals(find(UUID_PATTERN, first), find(UUID_PATTERN, second));
    assertNotEquals(find(SHORT_URL, first), find(SHORT_URL, second));
  }

  @Test
  void linkIsBlockedAndOwnerNotifiedWhenLimitIsExhausted() {
    String shortUrl = find(SHORT_URL, run("shorten " + URL + " --limit 2"));
    assertFalse(run("open " + shortUrl).contains("[Уведомление"));

    String last = run("open " + shortUrl);
    assertTrue(last.contains("[Уведомление"), last);
    assertTrue(last.contains("исчерпала лимит переходов"), last);

    String blocked = run("open " + shortUrl);
    assertTrue(blocked.contains("Ошибка: Лимит переходов"), blocked);
    assertEquals(2, opened.size());
    assertTrue(run("list").contains("2/2 (заблокирована)"));
  }

  @Test
  void expiredLinkIsRemovedAndOwnerNotified() {
    String shortUrl = find(SHORT_URL, run("shorten " + URL + " --ttl 10m"));
    clock.advance(Duration.ofMinutes(11));
    assertEquals(1, app.cleaner().runOnce());

    String afterCleanup = run("list");
    assertTrue(afterCleanup.contains("У вас пока нет ссылок"), afterCleanup);
    assertTrue(afterCleanup.contains("[Уведомление"), afterCleanup);
    assertTrue(afterCleanup.contains("истёк, ссылка удалена"), afterCleanup);
    assertTrue(run("open " + shortUrl).contains("не найдена"));
    assertTrue(opened.isEmpty());
  }

  @Test
  void expiredLinkCannotBeFollowedEvenBeforeCleanupRuns() {
    String shortUrl = find(SHORT_URL, run("shorten " + URL + " --ttl 30s"));
    clock.advance(Duration.ofSeconds(30));
    String result = run("open " + shortUrl);
    assertTrue(result.contains("Срок жизни ссылки"), result);
    assertTrue(result.contains("[Уведомление"), result);
    assertTrue(opened.isEmpty());
  }

  @Test
  void onlyOwnerCanEditAndDelete() {
    String created = run("shorten " + URL + " --limit 5");
    String owner = find(UUID_PATTERN, created);
    String shortUrl = find(SHORT_URL, created);

    run("logout");
    run("shorten https://example.org"); // второй пользователь
    assertTrue(run("edit " + shortUrl + " --limit 100").contains("принадлежит другому"));
    assertTrue(run("delete " + shortUrl).contains("принадлежит другому"));
    assertTrue(run("info " + shortUrl).contains("принадлежит другому"));
    assertFalse(run("list").contains(shortUrl));
    assertTrue(run("open " + shortUrl).contains("Переход 1 из 5"));

    run("logout");
    assertTrue(run("delete " + shortUrl).contains("Пользователь не выбран"));

    assertTrue(run("login " + owner).contains("Вы вошли"));
    assertTrue(run("edit " + shortUrl + " --limit 7 --ttl 2d").contains("1 из 7"));
    assertTrue(run("delete " + shortUrl).contains("удалена"));
    assertTrue(run("open " + shortUrl).contains("не найдена"));
  }

  @Test
  void ownerCanUnblockLinkByRaisingLimit() {
    String shortUrl = find(SHORT_URL, run("shorten " + URL + " -l 1"));
    run("open " + shortUrl);
    assertTrue(run("open " + shortUrl).contains("Ошибка"));
    assertTrue(run("edit " + shortUrl + " --limit 1").contains("должен быть больше"));
    run("edit " + shortUrl + " --limit 2");
    assertTrue(run("open " + shortUrl).contains("Переход 2 из 2"));
  }

  @Test
  void userCanHaveSeveralLinks() {
    String a = find(SHORT_URL, run("shorten https://example.com/a"));
    String b = find(SHORT_URL, run("shorten https://example.com/b"));
    String c = find(SHORT_URL, run("shorten https://example.com/a"));
    String list = run("list");
    assertTrue(list.contains("Ваши ссылки (3)"), list);
    assertTrue(list.contains(a) && list.contains(b) && list.contains(c));
  }

  @Test
  void invalidInputProducesFriendlyErrorsAndNeverCrashes() {
    assertTrue(run("shorten").contains("Не указан аргумент"));
    assertTrue(run("shorten example.com").contains("http:// или https://"));
    assertTrue(run("shorten ftp://example.com").contains("только адреса http и https"));
    assertTrue(run("shorten " + URL + " --limit 0").contains("от 1 до 1000"));
    assertTrue(run("shorten " + URL + " --limit abc").contains("целым числом"));
    assertTrue(run("shorten " + URL + " --ttl forever").contains("Некорректная длительность"));
    assertTrue(run("shorten " + URL + " --ttl 99d").contains("не может превышать"));
    assertTrue(run("shorten " + URL + " --speed 5").contains("Неизвестная опция"));
    assertTrue(run("shorten " + URL + " extra").contains("Слишком много аргументов"));
    assertTrue(
        run("whoami").contains("Вы не вошли"), "ошибочный ввод не должен создавать пользователя");
    assertTrue(run("list").contains("Пользователь не выбран"));
    assertTrue(run("login not-a-uuid").contains("не похоже на UUID"));
    assertTrue(run("login 1-1-1-1-1").contains("не похоже на UUID"));
    assertTrue(run("login 3f2b8c1e-5d47-4a9b-8e6f-0c1d2e3f4a5b").contains("не найден"));
    assertTrue(run("open clck.ru/zzzzzz").contains("не найдена"));
    assertTrue(run("open !!!").contains("Некорректная короткая ссылка"));
    assertTrue(run("frobnicate").contains("Неизвестная команда"));
    assertEquals("", run("   "));
  }

  @Test
  void helpListsEveryCommandAndShowsExamples() {
    String help = run("help");
    for (String command :
        List.of("shorten", "open", "list", "info", "edit", "delete", "login", "logout", "exit")) {
      assertTrue(help.contains(command), command);
    }
    assertTrue(run("help shorten").contains("Примеры:"));
    assertTrue(run("help nope").contains("Неизвестная команда"));
  }

  @Test
  void browserFailureIsReportedButClickIsCounted() {
    PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    app =
        Application.assemble(
            config(""),
            new BufferedReader(new StringReader("")),
            out,
            clock,
            Optional.of(
                uri -> {
                  throw new BrowserException("нет браузера");
                }));
    String shortUrl = find(SHORT_URL, run("shorten " + URL));
    String result = run("open " + shortUrl);
    assertTrue(result.contains("Откройте адрес вручную: " + URL), result);
    assertTrue(result.contains("Переход 1 из 10"), result);
  }

  @Test
  void fullSessionThroughStandardInput() {
    String script = "help\nshorten " + URL + " --limit 1\nlist\nexit\nshorten ignored\n";
    PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    Application.run(
        config("shortener.browser.enabled=false"),
        new BufferedReader(new StringReader(script)),
        out,
        clock);
    String output = buffer.toString(StandardCharsets.UTF_8);
    assertTrue(output.contains("Введите help"));
    assertTrue(output.contains("Ваши ссылки (1)"));
    assertTrue(output.contains("До свидания!"));
    assertEquals(1, SHORT_URL.matcher(output).results().map(r -> r.group()).distinct().count());
  }

  @Test
  void sessionEndsGracefullyOnEndOfInput() {
    PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    Application.run(config(""), new BufferedReader(new StringReader("whoami\n")), out, clock);
    assertTrue(buffer.toString(StandardCharsets.UTF_8).contains("Вы не вошли"));
  }

  @Test
  void configFileIsTakenFromArguments() throws IOException {
    Path file = tempDir.resolve("my.properties");
    Files.writeString(file, "shortener.limit.default=42\n");
    assertEquals(
        Optional.of(file), Application.configFile(new String[] {"--config", file.toString()}));
    assertEquals(Optional.of(file), Application.configFile(new String[] {"--config=" + file}));
    assertEquals(
        42,
        AppConfig.load(Application.configFile(new String[] {"-c", file.toString()}))
            .defaultClickLimit());
    org.junit.jupiter.api.Assertions.assertThrows(
        ConfigurationException.class, () -> Application.configFile(new String[] {"--config"}));
  }
}
