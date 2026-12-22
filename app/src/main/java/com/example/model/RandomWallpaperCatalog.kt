package com.example.model

enum class MacOsRandomWallpaperCategory(
  val id: String,
  val label: String,
  val previewTopHex: Long,
  val previewMidHex: Long,
  val previewBottomHex: Long,
) {
  NATURE(
    id = "nature",
    label = "Природа",
    previewTopHex = 0xFF081F1E,
    previewMidHex = 0xFF13423C,
    previewBottomHex = 0xFF050E10,
  ),
  SPACE(
    id = "space",
    label = "Космос",
    previewTopHex = 0xFF0B102E,
    previewMidHex = 0xFF312E81,
    previewBottomHex = 0xFF070815,
  ),
  ABSTRACT(
    id = "abstract",
    label = "Абстракция",
    previewTopHex = 0xFF1E1B4B,
    previewMidHex = 0xFF581C87,
    previewBottomHex = 0xFF0F172A,
  ),
  CARS(
    id = "cars",
    label = "Автомобили",
    previewTopHex = 0xFF111827,
    previewMidHex = 0xFF334155,
    previewBottomHex = 0xFF030712,
  );

  companion object {
    const val ROTATION_INTERVAL_MS: Long = 5L * 60L * 1000L

    fun fromId(id: String?): MacOsRandomWallpaperCategory =
      when (id) {
        "nature" -> NATURE
        "space" -> SPACE
        "abstract", "minimal" -> ABSTRACT
        "cars", "auto" -> CARS
        else -> NATURE
      }
  }
}

object RandomWallpaperCatalog {
  // True 4K UHD (3840×2160) landscape framing for crisp big-screen TV wallpapers.
  private const val SUFFIX_4K = "?auto=format&fit=crop&w=3840&h=2160&q=85"

  // Mostly dark/moody forests, twilight and night mountains, plus a few scenic daylight shots.
  private val natureUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1519681393784-d120267933ba$SUFFIX_4K",
      "https://images.unsplash.com/photo-1470115636492-6d2b56f9146d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1448375240586-882707db888b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05$SUFFIX_4K",
      "https://images.unsplash.com/photo-1441974231531-c6227db76b6e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee$SUFFIX_4K",
      "https://images.unsplash.com/photo-1472214103451-9374bd1c798e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1501854140801-50d01698950b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1507525428034-b723cf961d3e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1506385033657-f2a330f9f9c6$SUFFIX_4K",
      "https://images.unsplash.com/photo-1542731761-0e71c1ca7d3d$SUFFIX_4K",
    )

  private val spaceUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1506703719100-a0f3a48c0f86$SUFFIX_4K",
      "https://images.unsplash.com/photo-1451187580459-43490279c0fa$SUFFIX_4K",
      "https://images.unsplash.com/photo-1538370965046-79c0d6907d47$SUFFIX_4K",
      "https://images.unsplash.com/photo-1502134249126-9f3755a50d78$SUFFIX_4K",
      "https://images.unsplash.com/photo-1462331940025-496dfbfc7564$SUFFIX_4K",
      "https://images.unsplash.com/photo-1505506874110-6a7a69069a08$SUFFIX_4K",
      "https://images.unsplash.com/photo-1520034475321-cbe63696469a$SUFFIX_4K",
      "https://images.unsplash.com/photo-1534447677768-be436bb09401$SUFFIX_4K",
      "https://images.unsplash.com/photo-1506318137071-a8e063b4bec0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1447433589675-4aaa569f3e05$SUFFIX_4K",
      "https://images.unsplash.com/photo-1464802686167-b939a6910659$SUFFIX_4K",
      "https://images.unsplash.com/photo-1518709268805-4e9042af9f23$SUFFIX_4K",
      "https://images.unsplash.com/photo-1507499739999-097706ad8914$SUFFIX_4K",
      "https://images.unsplash.com/photo-1519681393784-d120267933ba$SUFFIX_4K",
    )

  // Curated 4K dark abstract 3D, fluid waves, neon & atmospheric gradients.
  private val abstractUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1557683316-973673baf926$SUFFIX_4K",
      "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe$SUFFIX_4K",
      "https://images.unsplash.com/photo-1579546929518-9e396f3cc809$SUFFIX_4K",
      "https://images.unsplash.com/photo-1513366208864-87536b8bd7b4$SUFFIX_4K",
      "https://images.unsplash.com/photo-1503264116251-35a269479413$SUFFIX_4K",
      "https://images.unsplash.com/photo-1673245603755-cd1b75c61850$SUFFIX_4K",
      "https://images.unsplash.com/photo-1672201106204-58e9af7a2888$SUFFIX_4K",
      "https://images.unsplash.com/photo-1737629917904-f8a4e6ebb449$SUFFIX_4K",
      "https://images.unsplash.com/photo-1752174460346-20f3e38c524c$SUFFIX_4K",
      "https://images.unsplash.com/photo-1756840927185-0aeb980aeb17$SUFFIX_4K",
      "https://images.unsplash.com/photo-1758044532272-9ce487f767c2$SUFFIX_4K",
      "https://images.unsplash.com/photo-1765009313092-0ebbe01da67b$SUFFIX_4K",
    )

  // Curated 4K dark-style sports cars, supercars & luxury automotive photography.
  private val carsUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1503376780353-7e6692767b70$SUFFIX_4K",
      "https://images.unsplash.com/photo-1544829099-b9a0c07fad1a$SUFFIX_4K",
      "https://images.unsplash.com/photo-1526726538690-5cbf956ae2fd$SUFFIX_4K",
      "https://images.unsplash.com/photo-1552519507-da3b142c6e3d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1563720223185-11003d516935$SUFFIX_4K",
      "https://images.unsplash.com/photo-1502877338535-766e1452684a$SUFFIX_4K",
      "https://images.unsplash.com/photo-1580273916550-e323be2ae537$SUFFIX_4K",
      "https://images.unsplash.com/photo-1617814076367-b759c7d7e738$SUFFIX_4K",
      "https://images.unsplash.com/photo-1542282088-72c9c27ed0cd$SUFFIX_4K",
      "https://images.unsplash.com/photo-1511919884226-fd3cad34687c$SUFFIX_4K",
      "https://images.unsplash.com/photo-1555215695-3004980ad54e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1618843479313-40f8afb4b4d8$SUFFIX_4K",
    )

  fun urlsForCategory(category: MacOsRandomWallpaperCategory): List<String> =
    when (category) {
      MacOsRandomWallpaperCategory.NATURE -> natureUrls
      MacOsRandomWallpaperCategory.SPACE -> spaceUrls
      MacOsRandomWallpaperCategory.ABSTRACT -> abstractUrls
      MacOsRandomWallpaperCategory.CARS -> carsUrls
    }
}
