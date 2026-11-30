package ru.mephi.shortener.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import ru.mephi.shortener.domain.InvalidInputException;

class CommandArgsTest {

  @Test
  void parsesPositionalAndOptionsInAnyOrder() {
    CommandArgs args = CommandArgs.parse(List.of("--limit", "5", "https://a.b", "-t=2h"));
    assertEquals(1, args.positionalCount());
    assertEquals(Optional.of("https://a.b"), args.positional(0));
    assertEquals(Optional.of(5), args.intOption("limit", "l"));
    assertEquals(Optional.of("2h"), args.option("ttl", "t"));
    assertTrue(args.option("missing").isEmpty());
  }

  @Test
  void negativeNumbersAreValuesNotOptions() {
    CommandArgs args = CommandArgs.parse(List.of("--limit", "-5"));
    assertEquals(Optional.of(-5), args.intOption("limit"));
  }

  @Test
  void reportsProblems() {
    assertThrows(InvalidInputException.class, () -> CommandArgs.parse(List.of("--limit")));
    assertThrows(
        InvalidInputException.class, () -> CommandArgs.parse(List.of("-l", "1", "-l", "2")));
    CommandArgs args = CommandArgs.parse(List.of("--limit", "abc", "--oops", "1"));
    assertThrows(InvalidInputException.class, () -> args.intOption("limit"));
    assertThrows(InvalidInputException.class, () -> args.requireKnownOptions("limit"));
    assertThrows(InvalidInputException.class, () -> args.requirePositional(0, "URL"));
  }
}
