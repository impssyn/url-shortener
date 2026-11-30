package ru.mephi.shortener.browser;

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Locale;

/** Сначала пробует системную команду (open, xdg-open, rundll32), потом java.awt.Desktop. */
public final class SystemBrowserOpener implements BrowserOpener {

  @Override
  public void open(URI uri) throws BrowserException {
    IOException commandError;
    try {
      new ProcessBuilder(command(uri)).inheritIO().start();
      return;
    } catch (IOException e) {
      commandError = e;
    }
    if (!GraphicsEnvironment.isHeadless()
        && Desktop.isDesktopSupported()
        && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
      try {
        Desktop.getDesktop().browse(uri);
        return;
      } catch (IOException | UnsupportedOperationException e) {
        throw new BrowserException(e.getMessage(), e);
      }
    }
    throw new BrowserException(commandError.getMessage(), commandError);
  }

  static List<String> command(URI uri) {
    String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    String url = uri.toString();
    if (os.contains("win")) {
      return List.of("rundll32", "url.dll,FileProtocolHandler", url);
    }
    if (os.contains("mac")) {
      return List.of("open", url);
    }
    return List.of("xdg-open", url);
  }
}
