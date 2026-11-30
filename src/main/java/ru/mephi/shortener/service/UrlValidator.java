package ru.mephi.shortener.service;

import java.net.IDN;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import ru.mephi.shortener.domain.InvalidInputException;

public final class UrlValidator {

  private final int maxLength;

  public UrlValidator(int maxLength) {
    this.maxLength = maxLength;
  }

  public String validate(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new InvalidInputException("URL не может быть пустым.");
    }
    String url = raw.trim();
    if (url.length() > maxLength) {
      throw new InvalidInputException(
          "URL слишком длинный: " + url.length() + " символов (максимум " + maxLength + ").");
    }
    URI uri;
    try {
      uri = new URI(url);
    } catch (URISyntaxException e) {
      throw new InvalidInputException(
          "Некорректный URL '" + url + "': недопустимый символ в позиции " + e.getIndex() + ".");
    }
    String scheme = uri.getScheme();
    if (scheme == null) {
      throw new InvalidInputException(
          "URL должен начинаться с http:// или https://, например: https://" + url);
    }
    String lowerScheme = scheme.toLowerCase(Locale.ROOT);
    if (!lowerScheme.equals("http") && !lowerScheme.equals("https")) {
      throw new InvalidInputException(
          "Поддерживаются только адреса http и https, получено: " + scheme + "://");
    }
    String host = hostOf(uri);
    if (host == null || host.isBlank()) {
      throw new InvalidInputException("В URL '" + url + "' не указан адрес сайта (хост).");
    }
    if (!isPlausibleHost(host)) {
      throw new InvalidInputException(
          "Некорректный адрес сайта '" + host + "'. Пример корректного URL: https://example.com");
    }
    return url;
  }

  // для кириллических доменов (.рф) URI.getHost() возвращает null, достаём хост вручную
  private static String hostOf(URI uri) {
    if (uri.getHost() != null) {
      return uri.getHost();
    }
    String authority = uri.getRawAuthority();
    if (authority == null) {
      return null;
    }
    String host = authority.substring(authority.indexOf('@') + 1);
    int port = host.lastIndexOf(':');
    if (port >= 0 && !host.endsWith("]")) {
      host = host.substring(0, port);
    }
    try {
      return IDN.toASCII(host, IDN.ALLOW_UNASSIGNED);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }

  private static boolean isIpv4(String host) {
    String[] octets = host.split("\\.", -1);
    if (octets.length != 4) {
      return false;
    }
    for (String octet : octets) {
      if (octet.isEmpty() || octet.length() > 3 || Integer.parseInt(octet) > 255) {
        return false;
      }
    }
    return true;
  }

  private static boolean isPlausibleHost(String host) {
    if (host.startsWith("[") || host.equalsIgnoreCase("localhost")) {
      return true; // IPv6 или локальный адрес
    }
    if (host.matches("[0-9.]+")) {
      return isIpv4(host);
    }
    return host.matches("(?i)([a-z0-9]([a-z0-9-]*[a-z0-9])?\\.)+[a-z0-9-]{2,63}\\.?");
  }
}
