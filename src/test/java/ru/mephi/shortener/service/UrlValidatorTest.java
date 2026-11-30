package ru.mephi.shortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import ru.mephi.shortener.domain.InvalidInputException;

class UrlValidatorTest {

  private final UrlValidator validator = new UrlValidator(100);

  @ParameterizedTest
  @ValueSource(
      strings = {
        "https://www.baeldung.com/java-9-http-client",
        "http://example.com",
        "HTTPS://Example.COM/path?q=1&x=2#frag",
        "http://localhost:8080/api",
        "http://192.168.0.1/",
        "http://[::1]:8080/",
        "https://user@example.com:8443/a",
        "https://пример.рф/страница"
      })
  void acceptsValidUrls(String url) {
    assertEquals(url, validator.validate(url));
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(
      strings = {
        "",
        "   ",
        "example.com",
        "www.example.com/page",
        "ftp://example.com/file",
        "javascript:alert(1)",
        "file:///etc/passwd",
        "http://",
        "https:///path",
        "http://exa mple.com",
        "http://example",
        "http://-bad-.com",
        "http://999.1.1.1/",
        "http://1.2.3/",
        "https://example.com/%zz",
        "https://example.com/a\tb",
        "mailto:user@example.com"
      })
  void rejectsInvalidUrls(String url) {
    assertThrows(InvalidInputException.class, () -> validator.validate(url));
  }

  @Test
  void trimsSurroundingSpaces() {
    assertEquals("https://example.com", validator.validate("  https://example.com  "));
  }

  @Test
  void enforcesMaxLength() {
    String tooLong = "https://example.com/" + "a".repeat(100);
    assertThrows(InvalidInputException.class, () -> validator.validate(tooLong));
  }
}
