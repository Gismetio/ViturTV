package com.example

import java.util.regex.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun bracketAndMovieRegexesCompileCleanly() {
    val bracketRegex = Pattern.compile("""\([^)]*\)|\[[^\]]*\]|\{[^\}]*\}""")
    val cleaned =
      bracketRegex
        .matcher("Дюна: Часть вторая (2024) [4K] {HDR}")
        .replaceAll(" ")
        .replace(Regex("""\s+"""), " ")
        .trim()
    assertEquals("Дюна: Часть вторая", cleaned)
  }

  @Test
  fun cyrillicAndLatinNormalizationPatternsCompile() {
    val trailingYear =
      Regex("""^(.+?\p{L}.*?)\s*[,•\-–—]?\s*(19\d\d|20\d\d)\s*$""", RegexOption.IGNORE_CASE)
    val nonAlnum = Regex("""[^\p{L}\p{N}]+""")
    val raw = "Джон Уик 4 — 2023"
    val stripped =
      raw
        .replace(trailingYear, "$1")
        .lowercase()
        .replace(nonAlnum, " ")
        .trim()
    assertEquals("джон уик 4", stripped)
    assertTrue(stripped.contains("4"))
  }
}
