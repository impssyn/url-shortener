package ru.mephi.shortener.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class Base62CodeGeneratorTest {

  @Test
  void producesCodesOfRequestedLengthFromAlphabet() {
    Base62CodeGenerator generator = new Base62CodeGenerator(8);
    for (int i = 0; i < 100; i++) {
      String code = generator.next();
      assertEquals(8, code.length());
      assertTrue(code.matches("[0-9a-zA-Z]+"), code);
    }
  }

  @Test
  void codesAreEffectivelyUnique() {
    Base62CodeGenerator generator = new Base62CodeGenerator(8);
    Set<String> codes = new HashSet<>();
    for (int i = 0; i < 10_000; i++) {
      codes.add(generator.next());
    }
    assertEquals(10_000, codes.size());
  }

  @Test
  void rejectsNonPositiveLength() {
    assertThrows(IllegalArgumentException.class, () -> new Base62CodeGenerator(0));
  }
}
