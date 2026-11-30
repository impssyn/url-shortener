package ru.mephi.shortener.service;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;

public final class Base62CodeGenerator implements CodeGenerator {

  static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

  private final int length;
  private final RandomGenerator random;

  public Base62CodeGenerator(int length) {
    this(length, new SecureRandom());
  }

  public Base62CodeGenerator(int length, RandomGenerator random) {
    if (length <= 0) {
      throw new IllegalArgumentException("length must be positive: " + length);
    }
    this.length = length;
    this.random = random;
  }

  @Override
  public String next() {
    char[] code = new char[length];
    for (int i = 0; i < length; i++) {
      code[i] = ALPHABET.charAt(random.nextInt(ALPHABET.length()));
    }
    return new String(code);
  }
}
