package ru.mephi.shortener.browser;

import java.net.URI;

@FunctionalInterface
public interface BrowserOpener {

  void open(URI uri) throws BrowserException;
}
