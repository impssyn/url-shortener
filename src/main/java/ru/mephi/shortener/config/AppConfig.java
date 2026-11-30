package ru.mephi.shortener.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Optional;
import java.util.Properties;
import ru.mephi.shortener.domain.Durations;
import ru.mephi.shortener.domain.InvalidInputException;

public record AppConfig(
    String baseUrl,
    int codeLength,
    Duration defaultTtl,
    Duration maxTtl,
    int defaultClickLimit,
    int maxClickLimit,
    Duration cleanupInterval,
    int maxUrlLength,
    boolean browserEnabled) {

  static final String DEFAULTS_RESOURCE = "/application.properties";

  public AppConfig {
    if (baseUrl == null || baseUrl.isBlank()) {
      throw new ConfigurationException("shortener.base-url не может быть пустым");
    }
    baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    requireRange("shortener.code-length", codeLength, 4, 32);
    if (defaultTtl.compareTo(maxTtl) > 0) {
      throw new ConfigurationException(
          "shortener.ttl.default не может превышать shortener.ttl.max");
    }
    if (maxTtl.toDays() > 3650) {
      throw new ConfigurationException("shortener.ttl.max не может превышать 3650d");
    }
    requireRange("shortener.limit.max", maxClickLimit, 1, Integer.MAX_VALUE);
    requireRange("shortener.limit.default", defaultClickLimit, 1, maxClickLimit);
    requireRange("shortener.url.max-length", maxUrlLength, 16, 65_536);
  }

  public static AppConfig defaults() {
    return fromProperties(loadDefaults());
  }

  public static AppConfig load(Optional<Path> overrideFile) {
    Properties properties = loadDefaults();
    if (overrideFile.isPresent()) {
      Path file = overrideFile.get();
      if (!Files.isRegularFile(file)) {
        throw new ConfigurationException("Файл конфигурации не найден: " + file.toAbsolutePath());
      }
      try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
        properties.load(reader);
      } catch (IOException e) {
        throw new ConfigurationException("Не удалось прочитать файл конфигурации " + file, e);
      }
    }
    return fromProperties(properties);
  }

  public static AppConfig fromProperties(Properties p) {
    return new AppConfig(
        required(p, "shortener.base-url"),
        integer(p, "shortener.code-length"),
        duration(p, "shortener.ttl.default"),
        duration(p, "shortener.ttl.max"),
        integer(p, "shortener.limit.default"),
        integer(p, "shortener.limit.max"),
        duration(p, "shortener.cleanup.interval"),
        integer(p, "shortener.url.max-length"),
        bool(p, "shortener.browser.enabled"));
  }

  private static Properties loadDefaults() {
    Properties properties = new Properties();
    try (InputStream in = AppConfig.class.getResourceAsStream(DEFAULTS_RESOURCE)) {
      if (in == null) {
        throw new ConfigurationException("Не найден ресурс " + DEFAULTS_RESOURCE);
      }
      properties.load(new java.io.InputStreamReader(in, StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new ConfigurationException("Не удалось прочитать " + DEFAULTS_RESOURCE, e);
    }
    return properties;
  }

  private static String required(Properties p, String key) {
    String value = p.getProperty(key);
    if (value == null) {
      throw new ConfigurationException("Не задан параметр " + key);
    }
    return value.trim();
  }

  private static int integer(Properties p, String key) {
    String value = required(p, key);
    try {
      return Integer.parseInt(value);
    } catch (NumberFormatException e) {
      throw new ConfigurationException(key + " должен быть целым числом, получено: " + value, e);
    }
  }

  private static Duration duration(Properties p, String key) {
    try {
      return Durations.parse(required(p, key));
    } catch (InvalidInputException e) {
      throw new ConfigurationException(key + ": " + e.getMessage(), e);
    }
  }

  private static boolean bool(Properties p, String key) {
    String value = required(p, key);
    if (!value.equalsIgnoreCase("true") && !value.equalsIgnoreCase("false")) {
      throw new ConfigurationException(key + " должен быть true или false, получено: " + value);
    }
    return Boolean.parseBoolean(value);
  }

  private static void requireRange(String key, int value, int min, int max) {
    if (value < min || value > max) {
      throw new ConfigurationException(
          key + " должен быть в диапазоне [" + min + ", " + max + "], получено: " + value);
    }
  }
}
