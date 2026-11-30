package ru.mephi.shortener.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppConfigTest {

  @TempDir Path tempDir;

  private Path write(String content) throws IOException {
    Path file = tempDir.resolve("shortener.properties");
    Files.writeString(file, content);
    return file;
  }

  @Test
  void loadsBundledDefaults() {
    AppConfig config = AppConfig.defaults();
    assertEquals("clck.ru/", config.baseUrl());
    assertEquals(Duration.ofHours(24), config.defaultTtl());
    assertEquals(10, config.defaultClickLimit());
  }

  @Test
  void externalFileOverridesOnlyListedKeys() throws IOException {
    Path file =
        write(
            """
            shortener.ttl.default=5m
            shortener.limit.default=3
            shortener.base-url=sho.rt
            shortener.browser.enabled=false
            """);
    AppConfig config = AppConfig.load(Optional.of(file));
    assertEquals(Duration.ofMinutes(5), config.defaultTtl());
    assertEquals(3, config.defaultClickLimit());
    assertEquals("sho.rt/", config.baseUrl());
    assertFalse(config.browserEnabled());
    assertEquals(AppConfig.defaults().maxTtl(), config.maxTtl());
  }

  @Test
  void failsOnMissingFile() {
    Optional<Path> missing = Optional.of(tempDir.resolve("nope.properties"));
    assertThrows(ConfigurationException.class, () -> AppConfig.load(missing));
  }

  @Test
  void failsOnMalformedValues() throws IOException {
    assertInvalid("shortener.ttl.default=soon");
    assertInvalid("shortener.limit.default=many");
    assertInvalid("shortener.browser.enabled=maybe");
  }

  @Test
  void failsOnInconsistentValues() throws IOException {
    assertInvalid("shortener.limit.default=0");
    assertInvalid("shortener.limit.default=50\nshortener.limit.max=10");
    assertInvalid("shortener.ttl.default=10d\nshortener.ttl.max=1d");
    assertInvalid("shortener.code-length=1");
    assertInvalid("shortener.ttl.max=99999d");
    assertInvalid("shortener.base-url=");
  }

  private void assertInvalid(String content) throws IOException {
    Optional<Path> file = Optional.of(write(content));
    assertThrows(ConfigurationException.class, () -> AppConfig.load(file), content);
  }
}
