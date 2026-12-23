package com.example.model

import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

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
  ),
  AUTO(
    id = "auto",
    label = "Авто",
    previewTopHex = 0xFF0F172A,
    previewMidHex = 0xFF0EA5E9,
    previewBottomHex = 0xFF1E1B4B,
  );

  companion object {
    const val ROTATION_INTERVAL_MS: Long = 5L * 60L * 1000L

    val contentCategories: List<MacOsRandomWallpaperCategory> =
      listOf(NATURE, SPACE, ABSTRACT, CARS)

    fun fromId(id: String?): MacOsRandomWallpaperCategory =
      when (id) {
        "nature" -> NATURE
        "space" -> SPACE
        "abstract", "minimal" -> ABSTRACT
        "cars" -> CARS
        "auto" -> AUTO
        else -> AUTO
      }
  }
}

object RandomWallpaperCatalog {
  // True 4K UHD (3840×2160) landscape framing for crisp big-screen TV wallpapers.
  private const val SUFFIX_4K = "?auto=format&fit=crop&w=3840&h=2160&q=85"
  private const val SUFFIX_THUMB = "?auto=format&fit=crop&w=480&h=270&q=75"
  private val WALLHAVEN_FULL_REGEX =
    Regex("""^https://w\.wallhaven\.cc/full/([^/]+)/wallhaven-([^.?]+)\.[a-zA-Z0-9]+(?:\?.*)?$""")

  const val PHOTOS_PER_CATEGORY: Int = 40

  fun thumbnailUrl(fullUrl: String): String {
    if (fullUrl.contains(SUFFIX_4K)) {
      return fullUrl.replace(SUFFIX_4K, SUFFIX_THUMB)
    }
    val whMatch = WALLHAVEN_FULL_REGEX.matchEntire(fullUrl)
    if (whMatch != null) {
      val dir = whMatch.groupValues[1]
      val id = whMatch.groupValues[2]
      return "https://th.wallhaven.cc/lg/$dir/$id.jpg"
    }
    if (fullUrl.contains("images-assets.nasa.gov/image/")) {
      return fullUrl
        .replace("~orig.jpg", "~small.jpg")
        .replace("~medium.jpg", "~small.jpg")
        .replace("~large.jpg", "~small.jpg")
    }
    return fullUrl
  }

  // Mostly dark/moody forests, twilight and night mountains, plus scenic landscape shots (40 unique).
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
      "https://images.unsplash.com/photo-1763608342415-69cbedf0f42b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1506744038136-46273834b3fb$SUFFIX_4K",
      "https://images.unsplash.com/photo-1469474968028-56623f02e42e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1426604966848-d7adac402bff$SUFFIX_4K",
      "https://images.unsplash.com/photo-1511497584788-876760111969$SUFFIX_4K",
      "https://images.unsplash.com/photo-1433086966358-54859d0ed716$SUFFIX_4K",
      "https://images.unsplash.com/photo-1475924156734-496f6cac6ec1$SUFFIX_4K",
      "https://images.unsplash.com/photo-1502082553048-f009c37129b9$SUFFIX_4K",
      "https://images.unsplash.com/photo-1439066615861-d1af74d74000$SUFFIX_4K",
      "https://images.unsplash.com/photo-1454496522488-7a8e488e8606$SUFFIX_4K",
      "https://images.unsplash.com/photo-1470252649378-9c29740c9fa8$SUFFIX_4K",
      "https://images.unsplash.com/photo-1418065460487-3e41a6c84dc5$SUFFIX_4K",
      "https://images.unsplash.com/photo-1493246507139-91e8fad9978e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1505765050516-f72dcac9c60e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1508739773434-c26b3d09e071$SUFFIX_4K",
      "https://images.unsplash.com/photo-1518173946687-a4c8892bbd9f$SUFFIX_4K",
      "https://images.unsplash.com/photo-1465146344425-f00d5f5c8f07$SUFFIX_4K",
      "https://images.unsplash.com/photo-1483728642387-6c3bdd6c93e5$SUFFIX_4K",
      "https://images.unsplash.com/photo-1506748686214-e9df14d4d9d0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1501785888041-af3ef285b470$SUFFIX_4K",
      "https://images.unsplash.com/photo-1511884642898-4c92249e20b6$SUFFIX_4K",
      "https://images.unsplash.com/photo-1506408117482-b60ae52a2480$SUFFIX_4K",
      "https://images.unsplash.com/photo-1557474295-8fbaa04b4fee$SUFFIX_4K",
      "https://images.unsplash.com/photo-1441861256423-eea295e53fe2$SUFFIX_4K",
      "https://images.unsplash.com/photo-1739638783938-89ccffbd7957$SUFFIX_4K",
      "https://images.unsplash.com/photo-1726480192181-83ad4f2310ad$SUFFIX_4K",
      "https://images.unsplash.com/photo-1642785555474-eff67db1cdb0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1495647296065-31e878586023$SUFFIX_4K",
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
      "https://images-assets.nasa.gov/image/PIA15658/PIA15658~medium.jpg",
      "https://images.unsplash.com/photo-1444703686981-a3abbc4d4fe3$SUFFIX_4K",
      "https://images.unsplash.com/photo-1419242902214-272b3f66ee7a$SUFFIX_4K",
      "https://images.unsplash.com/photo-1465101162946-4377e57745c3$SUFFIX_4K",
      "https://images.unsplash.com/photo-1446776811953-b23d57bd21aa$SUFFIX_4K",
      "https://images.unsplash.com/photo-1454789548928-9efd52dc4031$SUFFIX_4K",
      "https://images.unsplash.com/photo-1516339901601-2e1b62dc0c45$SUFFIX_4K",
      "https://images.unsplash.com/photo-1484589065579-248aad0d8b13$SUFFIX_4K",
      "https://images.unsplash.com/photo-1462332420958-a05d1e002413$SUFFIX_4K",
      "https://images.unsplash.com/photo-1445905595283-21f8ae8a33d2$SUFFIX_4K",
      "https://images.unsplash.com/photo-1543722530-d2c3201371e7$SUFFIX_4K",
      "https://images.unsplash.com/photo-1475274047050-1d0c0975c63e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1465101046530-73398c7f28ca$SUFFIX_4K",
      "https://images.unsplash.com/photo-1517976487492-5750f3195933$SUFFIX_4K",
      "https://images.unsplash.com/photo-1614728894747-a83421e2b9c9$SUFFIX_4K",
      "https://images.unsplash.com/photo-1614732414444-096e5f1122d5$SUFFIX_4K",
      "https://images.unsplash.com/photo-1614728263952-84ea256f9679$SUFFIX_4K",
      "https://images.unsplash.com/photo-1566345984367-fa2ba5cedc17$SUFFIX_4K",
      "https://images.unsplash.com/photo-1677357623576-7c8aab08da22$SUFFIX_4K",
      "https://images.unsplash.com/photo-1504333638930-c8787321eee0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1766329710745-21f110fa2d62$SUFFIX_4K",
      "https://images.unsplash.com/photo-1743710426934-89887ca897d8$SUFFIX_4K",
      "https://images.unsplash.com/photo-1761851399330-ad05101ded44$SUFFIX_4K",
      "https://images.unsplash.com/photo-1767188789455-90e503ee3a4b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1747277832101-bdba36d527b0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1771885124792-119a9daa556b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1778793576394-852bfefff4da$SUFFIX_4K",
    )

  // Curated 4K dark abstract 3D, fluid waves, neon & atmospheric gradients (40 unique).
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
      "https://images.unsplash.com/photo-1550684848-fac1c5b4e853$SUFFIX_4K",
      "https://images.unsplash.com/photo-1557682250-33bd709cbe85$SUFFIX_4K",
      "https://images.unsplash.com/photo-1557682224-5b8590cd9ec5$SUFFIX_4K",
      "https://images.unsplash.com/photo-1558591710-4b4a1ae0f04d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1579547945413-497e1b99dac0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1604076913837-52ab5629fba9$SUFFIX_4K",
      "https://images.unsplash.com/photo-1614850523296-d8c1af93d400$SUFFIX_4K",
      "https://images.unsplash.com/photo-1634017839464-5c339ebe3cb4$SUFFIX_4K",
      "https://images.unsplash.com/photo-1618005198919-d3d4b5a92ead$SUFFIX_4K",
      "https://images.unsplash.com/photo-1620641788421-7a1c342ea42e$SUFFIX_4K",
      "https://images.unsplash.com/photo-1635776062127-d379bfcba9f8$SUFFIX_4K",
      "https://images.unsplash.com/photo-1635776063328-153b13e3c245$SUFFIX_4K",
      "https://images.unsplash.com/photo-1614851099511-773084f6911d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1614850715649-1d0106293bd1$SUFFIX_4K",
      "https://images.unsplash.com/photo-1579548122080-c35fd6820ecb$SUFFIX_4K",
      "https://images.unsplash.com/photo-1550859492-d5da9d8e45f3$SUFFIX_4K",
      "https://images.unsplash.com/photo-1508739826987-b79cd8b7daa9$SUFFIX_4K",
      "https://images.unsplash.com/photo-1541701494587-cb58502866ab$SUFFIX_4K",
      "https://images.unsplash.com/photo-1634648852208-fc7e55a15751$SUFFIX_4K",
      "https://images.unsplash.com/photo-1668455199701-284281127a87$SUFFIX_4K",
      "https://images.unsplash.com/photo-1698847626251-efac0f7517cc$SUFFIX_4K",
      "https://images.unsplash.com/photo-1646548851235-0321e69f812f$SUFFIX_4K",
      "https://images.unsplash.com/photo-1744646366936-874cf4a39b96$SUFFIX_4K",
      "https://images.unsplash.com/photo-1752624906994-d94727d34c9b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1758843417734-f4710410e185$SUFFIX_4K",
      "https://images.unsplash.com/photo-1759441219530-89fef5ff3fcb$SUFFIX_4K",
      "https://images.unsplash.com/photo-1773982417805-fef047dce498$SUFFIX_4K",
      "https://images.unsplash.com/photo-1773982417789-c87b7824e4f3$SUFFIX_4K",
    )

  // Curated 4K dark-style sports cars, supercars & luxury automotive photography (40 unique).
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
      "https://images.unsplash.com/photo-1627783290461-371a08aa29c8$SUFFIX_4K",
      "https://images.unsplash.com/photo-1492144534655-ae79c964c9d7$SUFFIX_4K",
      "https://images.unsplash.com/photo-1494976388531-d1058494cdd8$SUFFIX_4K",
      "https://images.unsplash.com/photo-1583121274602-3e2820c69888$SUFFIX_4K",
      "https://images.unsplash.com/photo-1544636331-e26879cd4d9b$SUFFIX_4K",
      "https://images.unsplash.com/photo-1514316454349-750a7fd3da3a$SUFFIX_4K",
      "https://images.unsplash.com/photo-1533473359331-0135ef1b58bf$SUFFIX_4K",
      "https://images.unsplash.com/photo-1493238792000-8113da705763$SUFFIX_4K",
      "https://images.unsplash.com/photo-1525609004556-c46c7d6cf023$SUFFIX_4K",
      "https://images.unsplash.com/photo-1542362567-b07e54358753$SUFFIX_4K",
      "https://images.unsplash.com/photo-1553440569-bcc63803a83d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1568605117036-5fe5e7bab0b7$SUFFIX_4K",
      "https://images.unsplash.com/photo-1504215680853-026ed2a45def$SUFFIX_4K",
      "https://images.unsplash.com/photo-1570733577524-3a047079e80d$SUFFIX_4K",
      "https://images.unsplash.com/photo-1549399542-7e3f8b79c341$SUFFIX_4K",
      "https://images.unsplash.com/photo-1603584173870-7f23fdae1b7a$SUFFIX_4K",
      "https://images.unsplash.com/photo-1605559424843-9e4c228bf1c2$SUFFIX_4K",
      "https://images.unsplash.com/photo-1580274455191-1c62238fa333$SUFFIX_4K",
      "https://images.unsplash.com/photo-1617654112368-307921291f42$SUFFIX_4K",
      "https://images.unsplash.com/photo-1602200059552-39ed78989991$SUFFIX_4K",
      "https://images.unsplash.com/photo-1661198550180-2ba17bfe108c$SUFFIX_4K",
      "https://images.unsplash.com/photo-1619434597821-3095e908efc1$SUFFIX_4K",
      "https://images.unsplash.com/photo-1567808291548-fc3ee04dbcf0$SUFFIX_4K",
      "https://images.unsplash.com/photo-1569820214949-a6eeed6fc713$SUFFIX_4K",
      "https://images.unsplash.com/photo-1580446632971-9c9755741304$SUFFIX_4K",
      "https://images.unsplash.com/photo-1708516893277-232fb2bfb198$SUFFIX_4K",
      "https://images.unsplash.com/photo-1732624697571-e877b2b4f5ba$SUFFIX_4K",
      "https://images.unsplash.com/photo-1749214487016-6911b7a543ee$SUFFIX_4K",
    )

  private fun defaultUrlsForCategory(category: MacOsRandomWallpaperCategory): List<String> =
    when (category) {
      MacOsRandomWallpaperCategory.NATURE -> natureUrls
      MacOsRandomWallpaperCategory.SPACE -> spaceUrls
      MacOsRandomWallpaperCategory.ABSTRACT -> abstractUrls
      MacOsRandomWallpaperCategory.CARS -> carsUrls
      MacOsRandomWallpaperCategory.AUTO -> emptyList()
    }

  /**
   * Returns deduplicated per-category wallpaper lists guaranteed to have zero repeats within any
   * single category and zero overlaps across different categories.
   */
  fun normalizedPools(
    customPools: Map<String, List<String>> = emptyMap(),
  ): Map<MacOsRandomWallpaperCategory, List<String>> {
    val globallySeen = LinkedHashSet<String>()
    val result = LinkedHashMap<MacOsRandomWallpaperCategory, List<String>>()
    for (cat in MacOsRandomWallpaperCategory.contentCategories) {
      val defaults = defaultUrlsForCategory(cat)
      val source = customPools[cat.id]?.takeIf { it.isNotEmpty() } ?: defaults
      val deduped = ArrayList<String>(PHOTOS_PER_CATEGORY)
      for (raw in source) {
        val url = raw.trim()
        if (url.isNotEmpty() && globallySeen.add(url)) {
          deduped.add(url)
        }
      }
      // If a user previously refreshed when the pool cap was smaller than 40,
      // top up the saved pool with unused built-in 4K wallpapers to reach PHOTOS_PER_CATEGORY.
      if (deduped.size < PHOTOS_PER_CATEGORY) {
        for (raw in defaults) {
          if (deduped.size >= PHOTOS_PER_CATEGORY) break
          val url = raw.trim()
          if (url.isNotEmpty() && globallySeen.add(url)) {
            deduped.add(url)
          }
        }
      }
      result[cat] =
        deduped.ifEmpty {
          defaults.filter { globallySeen.add(it) }
        }
    }
    return result
  }

  fun urlsForCategory(
    category: MacOsRandomWallpaperCategory,
    customPools: Map<String, List<String>> = emptyMap(),
  ): List<String> {
    val pools = normalizedPools(customPools)
    return if (category == MacOsRandomWallpaperCategory.AUTO) {
      MacOsRandomWallpaperCategory.contentCategories.flatMap { pools[it].orEmpty() }.distinct()
    } else {
      pools[category].orEmpty()
    }
  }

  /**
   * Resolves the playback playlist for the chosen category:
   * - For a specific category: returns selected photos if user chose a subset, else all photos.
   * - For AUTO: mixes across all 4 categories; from any category with user selection takes only
   *   selected photos, and from categories without user selection takes all photos.
   */
  fun resolvePlaylist(
    category: MacOsRandomWallpaperCategory,
    selectedUrlsByCategory: Map<String, Set<String>>,
    customPools: Map<String, List<String>> = emptyMap(),
  ): List<String> {
    val pools = normalizedPools(customPools)
    if (category == MacOsRandomWallpaperCategory.AUTO) {
      return MacOsRandomWallpaperCategory.contentCategories
        .flatMap { cat ->
          val all = pools[cat].orEmpty()
          val selected = selectedUrlsByCategory[cat.id]
          if (!selected.isNullOrEmpty()) {
            all.filter { selected.contains(it) }.ifEmpty { all }
          } else {
            all
          }
        }
        .distinct()
    }
    val all = pools[category].orEmpty()
    val selected = selectedUrlsByCategory[category.id]
    return if (!selected.isNullOrEmpty()) {
      all.filter { selected.contains(it) }.ifEmpty { all }
    } else {
      all
    }.distinct()
  }
}

object RandomWallpaperRefreshService {
  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val queriesByCategory: Map<MacOsRandomWallpaperCategory, List<String>> =
    mapOf(
      MacOsRandomWallpaperCategory.NATURE to
        listOf(
          "nature mountains forest landscape",
          "ocean sunset waterfall valley",
          "autumn lake canyon wilderness",
          "landscape",
        ),
      MacOsRandomWallpaperCategory.SPACE to
        listOf(
          "nebula galaxy cosmos",
          "deep space stars planet",
          "aurora milky way universe",
          "space",
        ),
      MacOsRandomWallpaperCategory.ABSTRACT to
        listOf(
          "abstract dark 3d waves",
          "fractal digital art neon",
          "minimalist geometric gradient",
          "abstract",
        ),
      MacOsRandomWallpaperCategory.CARS to
        listOf(
          "supercar sports car",
          "luxury car dark night",
          "hypercar racing automotive",
          "cars",
        ),
    )

  private const val SEED_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"

  private fun randomSeed(): String =
    buildString(6) {
      repeat(6) { append(SEED_CHARS[Random.nextInt(SEED_CHARS.length)]) }
    }

  suspend fun fetchFreshPoolForCategory(
    category: MacOsRandomWallpaperCategory,
    excludedUrls: Set<String>,
    count: Int = RandomWallpaperCatalog.PHOTOS_PER_CATEGORY,
  ): List<String>? =
    withContext(Dispatchers.IO) {
      if (category == MacOsRandomWallpaperCategory.AUTO) return@withContext null
      val usedUrls = LinkedHashSet<String>(excludedUrls)
      val fetched = fetchSingleCategoryInternal(category, usedUrls, count)
      fetched.takeIf { it.isNotEmpty() }
    }

  private suspend fun fetchSingleCategoryInternal(
    cat: MacOsRandomWallpaperCategory,
    usedUrls: MutableSet<String>,
    perCategoryCount: Int,
  ): List<String> {
    val collected = ArrayList<String>(perCategoryCount)
    val queries = queriesByCategory[cat].orEmpty()

    for (query in queries) {
      if (collected.size >= perCategoryCount) break
      val seed = randomSeed()
      val encodedQ = URLEncoder.encode(query, "UTF-8")
      val url =
        "https://wallhaven.cc/api/v1/search?q=$encodedQ&categories=100&purity=100&atleast=1920x1080&ratios=16x9,16x10&sorting=random&seed=$seed&page=1"
      val fetched = fetchWallhavenUrls(url)
      for (itemUrl in fetched) {
        if (usedUrls.add(itemUrl)) {
          collected.add(itemUrl)
          if (collected.size >= perCategoryCount) break
        }
      }
      if (collected.size < perCategoryCount) {
        delay(180L)
      }
    }

    // NASA Image Library fallback for SPACE if Wallhaven fell short
    if (cat == MacOsRandomWallpaperCategory.SPACE && collected.size < perCategoryCount) {
      val page = Random.nextInt(1, 6)
      val nasaUrl =
        "https://images-api.nasa.gov/search?q=nebula+galaxy+cosmos&media_type=image&page=$page"
      for (itemUrl in fetchNasaUrls(nasaUrl)) {
        if (usedUrls.add(itemUrl)) {
          collected.add(itemUrl)
          if (collected.size >= perCategoryCount) break
        }
      }
    }

    // General Wallhaven landscape fallback pages if still under 40
    if (collected.size < perCategoryCount) {
      val primaryQuery = queries.lastOrNull() ?: cat.id
      val encodedQ = URLEncoder.encode(primaryQuery, "UTF-8")
      for (fallbackPage in 2..4) {
        if (collected.size >= perCategoryCount) break
        val url =
          "https://wallhaven.cc/api/v1/search?q=$encodedQ&categories=100&purity=100&ratios=16x9,16x10&sorting=random&seed=${randomSeed()}&page=$fallbackPage"
        for (itemUrl in fetchWallhavenUrls(url)) {
          if (usedUrls.add(itemUrl)) {
            collected.add(itemUrl)
            if (collected.size >= perCategoryCount) break
          }
        }
      }
    }

    return collected
  }

  suspend fun fetchFreshPools(
    excludedUrls: Set<String>,
    perCategoryCount: Int = RandomWallpaperCatalog.PHOTOS_PER_CATEGORY,
  ): Map<String, List<String>>? =
    withContext(Dispatchers.IO) {
      val usedUrls = LinkedHashSet<String>(excludedUrls)
      val pools = LinkedHashMap<String, List<String>>()

      for (cat in MacOsRandomWallpaperCategory.contentCategories) {
        val collected = fetchSingleCategoryInternal(cat, usedUrls, perCategoryCount)
        if (collected.isNotEmpty()) {
          pools[cat.id] = collected
        }
      }

      if (pools.size < MacOsRandomWallpaperCategory.contentCategories.size || pools.values.sumOf { it.size } < 16) {
        null
      } else {
        pools
      }
    }

  private fun fetchWallhavenUrls(requestUrl: String): List<String> =
    runCatching {
      val req =
        Request.Builder()
          .url(requestUrl)
          .header("User-Agent", "AeroTVLauncher/1.2")
          .build()
      httpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val body = resp.body?.string().orEmpty()
        if (body.isBlank()) return emptyList()
        val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
        buildList {
          for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val path = item.optString("path").trim()
            val w = item.optInt("dimension_x", 0)
            val h = item.optInt("dimension_y", 0)
            val lower = path.lowercase(Locale.US)
            if (
              path.startsWith("https://") &&
                (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png")) &&
                (w == 0 || h == 0 || w >= h)
            ) {
              add(path)
            }
          }
        }
      }
    }.getOrElse { emptyList() }

  private fun fetchNasaUrls(requestUrl: String): List<String> =
    runCatching {
      val req =
        Request.Builder()
          .url(requestUrl)
          .header("User-Agent", "AeroTVLauncher/1.2")
          .build()
      httpClient.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return emptyList()
        val body = resp.body?.string().orEmpty()
        if (body.isBlank()) return emptyList()
        val items =
          JSONObject(body)
            .optJSONObject("collection")
            ?.optJSONArray("items")
            ?: return emptyList()
        buildList {
          for (i in 0 until items.length()) {
            val obj = items.optJSONObject(i) ?: continue
            val nasaId =
              obj.optJSONArray("data")?.optJSONObject(0)?.optString("nasa_id")?.trim().orEmpty()
            if (nasaId.isNotEmpty() && !nasaId.contains(" ")) {
              add("https://images-assets.nasa.gov/image/$nasaId/$nasaId~medium.jpg")
            }
          }
        }
      }
    }.getOrElse { emptyList() }
}

