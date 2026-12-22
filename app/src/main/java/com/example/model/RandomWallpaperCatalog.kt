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
    previewTopHex = 0xFF0F3D3E,
    previewMidHex = 0xFF1F6F5B,
    previewBottomHex = 0xFF0B1F23,
  ),
  SPACE(
    id = "space",
    label = "Космос",
    previewTopHex = 0xFF0B102E,
    previewMidHex = 0xFF312E81,
    previewBottomHex = 0xFF070815,
  ),
  MINIMAL(
    id = "minimal",
    label = "Минимализм",
    previewTopHex = 0xFF1E293B,
    previewMidHex = 0xFF475569,
    previewBottomHex = 0xFF0F172A,
  ),
  AUTO(
    id = "auto",
    label = "Авто",
    previewTopHex = 0xFF0F4C5C,
    previewMidHex = 0xFF4C1D95,
    previewBottomHex = 0xFF0F172A,
  );

  companion object {
    const val ROTATION_INTERVAL_MS: Long = 5L * 60L * 1000L

    fun fromId(id: String?): MacOsRandomWallpaperCategory =
      entries.firstOrNull { it.id == id } ?: AUTO
  }
}

object RandomWallpaperCatalog {
  private const val SUFFIX_4K = "?auto=format&fit=crop&w=2560&h=1440&q=82"

  private val natureUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1470071459604-3b5ec3a7fe05$SUFFIX_4K",
      "https://images.unsplash.com/photo-1441974231531-c6227db76b6e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1501854140801-50d01698950b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1507525428034-b723cf961d3e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1506385033657-f2a330f9f9c6$SUFFIX_4K",
      "https://images.unsplash.com/photo-1542731761-0e71c1ca7d3d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1487740274884-da5689ed791b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1597060330071-69c1ac998254$SUFFIX_4K",
      "https://images.unsplash.com/photo-1633262267100-8271798cc654$SUFFIX_4K",
      "https://images.unsplash.com/photo-1626036294089-4fdf319f7c3c$SUFFIX_4K",
      "https://images.unsplash.com/photo-1657069203749-290dbecc450c$SUFFIX_4K",
    )

  private val spaceUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1519681393784-d120267933ba$SUFFIX_4K",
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
    )

  private val minimalUrls: List<String> =
    listOf(
      "https://images.unsplash.com/photo-1557683316-973673baf926$SUFFIX_4K",
      "https://images.unsplash.com/photo-1579546929518-9e396f3cc809$SUFFIX_4K",
      "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe$SUFFIX_4K",
      "https://images.unsplash.com/photo-1503264116251-35a269479413$SUFFIX_4K",
      "https://images.unsplash.com/photo-1511818966892-d7d671e672a2$SUFFIX_4K",
      "https://images.unsplash.com/photo-1513366208864-87536b8bd7b4$SUFFIX_4K",
      "https://images.unsplash.com/photo-1497366754035-f200968a6e72$SUFFIX_4K",
      "https://images.unsplash.com/photo-1600585154340-be6161a56a0c$SUFFIX_4K",
      "https://images.unsplash.com/photo-1600607687939-ce8a6c25118c$SUFFIX_4K",
      "https://images.unsplash.com/photo-1600566753376-12c8ab7fb75b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1512917774080-9991f1c4c750$SUFFIX_4K",
      "https://images.unsplash.com/photo-1600566752355-35792bedcfea$SUFFIX_4K",
    )

  private val autoUrls: List<String> = natureUrls + spaceUrls + minimalUrls

  fun urlsForCategory(category: MacOsRandomWallpaperCategory): List<String> =
    when (category) {
      MacOsRandomWallpaperCategory.NATURE -> natureUrls
      MacOsRandomWallpaperCategory.SPACE -> spaceUrls
      MacOsRandomWallpaperCategory.MINIMAL -> minimalUrls
      MacOsRandomWallpaperCategory.AUTO -> autoUrls
    }
}
