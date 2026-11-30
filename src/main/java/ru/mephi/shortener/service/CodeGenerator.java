package ru.mephi.shortener.service;

@FunctionalInterface
public interface CodeGenerator {

  String next();
}
