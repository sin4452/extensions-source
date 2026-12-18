package eu.kanade.tachiyomi.extension.ja.loglio

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.ParsedHttpSource
import okhttp3.Headers
import okhttp3.Request
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class LogLio : ParsedHttpSource() {

    override val name = "無料エロ漫画ぱらりずむ"
    override val baseUrl = "https://log-lio.com"
    override val lang = "ja"
    override val supportsLatest = true

    override fun headersBuilder(): Headers.Builder = super.headersBuilder()
        .set("Referer", "$baseUrl/")

    override fun popularMangaRequest(page: Int): Request =
        GET("$baseUrl/page/$page/", headers)

    override fun latestUpdatesRequest(page: Int): Request =
        popularMangaRequest(page)

    override fun popularMangaSelector() = "article.grid_post-box"
    override fun latestUpdatesSelector() = popularMangaSelector()

    override fun mangaFromElement(element: Element): SManga = SManga.create().apply {
        val box = element.selectFirst(".post-box-contents")
        val bookmark = element.selectFirst("a[rel=bookmark]")
        val href = box?.attr("abs:data-href")?.ifBlank { null }
            ?: bookmark?.attr("abs:href").orEmpty()

        setUrlWithoutDomain(href)
        title = bookmark?.text()?.trim()?.ifBlank { null }
            ?: bookmark?.attr("title")?.trim().orEmpty()

        val img = element.selectFirst("figure img")
        thumbnail_url = sequenceOf("data-src", "data-lazy-src", "data-original", "src")
            .map { img?.attr("abs:$it")?.trim().orEmpty() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("data:image") }
    }

    override fun popularMangaNextPageSelector() = "a.next, .nav-links a.next"
    override fun latestUpdatesNextPageSelector() = popularMangaNextPageSelector()

    override fun searchMangaRequest(page: Int, query: String, filters: FilterList): Request =
        GET("$baseUrl/page/$page/?s=$query", headers)

    override fun searchMangaSelector() = popularMangaSelector()
    override fun searchMangaFromElement(element: Element) = mangaFromElement(element)
    override fun searchMangaNextPageSelector() = popularMangaNextPageSelector()

    override fun chapterListSelector() = "article"
    override fun chapterFromElement(element: Element): SChapter = SChapter.create().apply {
        name = "本編"
        val url = element.ownerDocument()?.location().orEmpty()
        setUrlWithoutDomain(url)
    }

    override fun pageListParse(document: Document): List<Page> {
        val content = document.selectFirst("article .entry-content, article .post-content, main article")
            ?: document

        val urls = content.select("a[href*=/wp-content/uploads/] img, img[src*=/wp-content/uploads/]")
            .mapNotNull { img ->
                val linkHref = img.parent()?.takeIf { it.tagName() == "a" }?.attr("abs:href").orEmpty()
                val imgSrc = img.attr("abs:src").trim()
                val candidate = linkHref.ifBlank { imgSrc }

                candidate.takeIf {
                    it.contains("/wp-content/uploads/") &&
                        !it.contains("icon", ignoreCase = true) &&
                        !it.contains("logo", ignoreCase = true) &&
                        !it.contains("banner", ignoreCase = true)
                }
            }
            .distinct()

        return urls.mapIndexed { index, url -> Page(index, imageUrl = url) }
    }

    override fun imageUrlParse(document: Document): String =
        throw UnsupportedOperationException("Unused")
}
