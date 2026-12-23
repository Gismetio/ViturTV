package com.example

import com.example.model.MacOsRandomWallpaperCategory
import com.example.model.RandomWallpaperCatalog
import java.util.regex.Pattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

  @Test
  fun randomWallpaperPoolsHaveZeroDuplicatesAcrossAllCategories() {
    val pools = RandomWallpaperCatalog.normalizedPools()
    val allUrls = pools.values.flatten()
    assertEquals(4, pools.size)
    assertEquals(160, allUrls.size)
    assertEquals(allUrls.size, allUrls.toSet().size)
    for (cat in MacOsRandomWallpaperCategory.contentCategories) {
      val list = pools[cat]!!
      assertEquals(40, list.size)
      val page1 = list.subList(0, 20).toSet()
      val page2 = list.subList(20, 40).toSet()
      assertTrue(page1.intersect(page2).isEmpty())
    }
  }

  @Test
  fun randomWallpaperAutoMixRespectsPerCategorySelections() {
    val pools = RandomWallpaperCatalog.normalizedPools()
    val naturePick = pools[MacOsRandomWallpaperCategory.NATURE]!!.first()
    val spacePick = pools[MacOsRandomWallpaperCategory.SPACE]!!.take(2).toSet()

    val autoPlaylist =
      RandomWallpaperCatalog.resolvePlaylist(
        category = MacOsRandomWallpaperCategory.AUTO,
        selectedUrlsByCategory =
          mapOf(
            MacOsRandomWallpaperCategory.NATURE.id to setOf(naturePick),
            MacOsRandomWallpaperCategory.SPACE.id to spacePick,
          ),
      )

    // 1 from NATURE + 2 from SPACE + 40 from ABSTRACT + 40 from CARS = 83 distinct wallpapers
    assertEquals(83, autoPlaylist.size)
    assertEquals(autoPlaylist.size, autoPlaylist.toSet().size)
    val pages = autoPlaylist.chunked(20)
    assertEquals(5, pages.size)
    assertTrue(pages.all { it.size <= 20 })
    assertTrue(autoPlaylist.contains(naturePick))
    assertFalse(autoPlaylist.contains(pools[MacOsRandomWallpaperCategory.NATURE]!![1]))
    assertTrue(autoPlaylist.containsAll(spacePick))
    assertTrue(autoPlaylist.containsAll(pools[MacOsRandomWallpaperCategory.ABSTRACT]!!))
    assertTrue(autoPlaylist.containsAll(pools[MacOsRandomWallpaperCategory.CARS]!!))
  }

  @Test
  fun randomWallpaperThumbnailsMapUnsplashWallhavenAndNasaUrls() {
    assertEquals(
      "https://th.wallhaven.cc/lg/ab/123456.jpg",
      RandomWallpaperCatalog.thumbnailUrl("https://w.wallhaven.cc/full/ab/wallhaven-123456.png"),
    )
    assertEquals(
      "https://images-assets.nasa.gov/image/PIA15658/PIA15658~small.jpg",
      RandomWallpaperCatalog.thumbnailUrl("https://images-assets.nasa.gov/image/PIA15658/PIA15658~medium.jpg"),
    )
    assertEquals(
      "https://images.unsplash.com/photo-1?auto=format&fit=crop&w=480&h=270&q=75",
      RandomWallpaperCatalog.thumbnailUrl("https://images.unsplash.com/photo-1?auto=format&fit=crop&w=3840&h=2160&q=85"),
    )
  }

  @Test
  fun legacyShortCustomPoolsTopUpToFortyUniquePhotos() {
    val legacyPools =
      MacOsRandomWallpaperCategory.contentCategories.associate { cat ->
        cat.id to (1..20).map { idx -> "https://example.com/${cat.id}-$idx.jpg" }
      }
    val normalized = RandomWallpaperCatalog.normalizedPools(legacyPools)
    val allUrls = normalized.values.flatten()
    assertEquals(160, allUrls.size)
    assertEquals(allUrls.size, allUrls.toSet().size)
    for (cat in MacOsRandomWallpaperCategory.contentCategories) {
      val list = normalized[cat]!!
      assertEquals(40, list.size)
      assertTrue(list.take(20).containsAll(legacyPools[cat.id]!!))
    }
  }
}
