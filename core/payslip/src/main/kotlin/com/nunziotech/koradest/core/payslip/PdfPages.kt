package com.nunziotech.koradest.core.payslip

internal class PdfPage(
    val contents: List<Int>,
    val fonts: Map<String, PdfCMap>,
)

internal object PdfPages {

    private val Reference = Regex("(\\d+)\\s+\\d+\\s+R")
    private val AnchoredReference = Regex("^\\s*(\\d+)\\s+\\d+\\s+R")
    private val PageType = Regex("/Type\\s*/Page(?![A-Za-z])")
    private val CatalogType = Regex("/Type\\s*/Catalog")
    private val PagesKey = Regex("/Pages\\s+(\\d+)\\s+\\d+\\s+R")
    private val KidsKey = Regex("/Kids\\s*\\[([^\\]]*)]")
    private val ContentsArray = Regex("/Contents\\s*\\[([^\\]]*)]")
    private val ContentsSingle = Regex("/Contents\\s+(\\d+)\\s+\\d+\\s+R")
    private val ResourcesKey = Regex("/Resources(?![A-Za-z])")
    private val FontKey = Regex("/Font(?![A-Za-z])")
    private val FontEntry = Regex("/([^\\s/<>\\[\\]()]+)\\s+(\\d+)\\s+\\d+\\s+R")
    private val ToUnicodeKey = Regex("/ToUnicode\\s+(\\d+)\\s+\\d+\\s+R")
    private val FontName = Regex("/Name\\s*/([^\\s/<>\\[\\]()]+)")
    private val FontType = Regex("/Type\\s*/Font(?![A-Za-z])")

    fun read(index: PdfObjectIndex): List<PdfPage> {
        val cmaps = HashMap<Int, PdfCMap?>()
        fun cmapOf(fontNumber: Int): PdfCMap? {
            if (cmaps.containsKey(fontNumber)) return cmaps[fontNumber]
            val dictionary = index.dictionary(fontNumber)
            val reference = dictionary?.let { ToUnicodeKey.find(it) }?.groupValues?.get(1)?.toIntOrNull()
            val parsed = reference?.let { index.stream(it) }?.let { PdfCMap.parse(String(it, Charsets.ISO_8859_1)) }
            cmaps[fontNumber] = parsed
            return parsed
        }

        val globalFonts = HashMap<String, PdfCMap>()
        index.numbers.forEach { number ->
            val dictionary = index.dictionary(number) ?: return@forEach
            if (!FontType.containsMatchIn(dictionary)) return@forEach
            val name = FontName.find(dictionary)?.groupValues?.get(1) ?: return@forEach
            val cmap = cmapOf(number) ?: return@forEach
            globalFonts.putIfAbsent(name, cmap)
        }

        return pageNumbers(index).mapNotNull { number ->
            val dictionary = index.dictionary(number) ?: return@mapNotNull null
            val contents = contentsOf(dictionary)
            if (contents.isEmpty()) return@mapNotNull null
            val fonts = HashMap<String, PdfCMap>(globalFonts)
            fontTable(index, dictionary).forEach { (name, fontNumber) ->
                cmapOf(fontNumber)?.let { fonts[name] = it }
            }
            PdfPage(contents, fonts)
        }
    }

    private fun contentsOf(dictionary: String): List<Int> {
        ContentsArray.find(dictionary)?.let { match ->
            return Reference.findAll(match.groupValues[1]).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
        }
        return ContentsSingle.find(dictionary)?.groupValues?.get(1)?.toIntOrNull()?.let { listOf(it) }.orEmpty()
    }

    private fun fontTable(index: PdfObjectIndex, pageDictionary: String): Map<String, Int> {
        val resources = resourcesOf(index, pageDictionary) ?: return emptyMap()
        val key = FontKey.find(resources) ?: return emptyMap()
        val after = resources.substring(key.range.last + 1).trimStart()
        val table = if (after.startsWith("<<")) {
            balanced(after)
        } else {
            AnchoredReference.find(after)?.groupValues?.get(1)?.toIntOrNull()?.let { index.dictionary(it) }
        } ?: return emptyMap()
        return FontEntry.findAll(table).mapNotNull { match ->
            match.groupValues[2].toIntOrNull()?.let { match.groupValues[1] to it }
        }.toMap()
    }

    private fun resourcesOf(index: PdfObjectIndex, pageDictionary: String): String? {
        val key = ResourcesKey.find(pageDictionary) ?: return null
        val after = pageDictionary.substring(key.range.last + 1).trimStart()
        return if (after.startsWith("<<")) {
            balanced(after)
        } else {
            AnchoredReference.find(after)?.groupValues?.get(1)?.toIntOrNull()?.let { index.dictionary(it) }
        }
    }

    private fun balanced(text: String): String? {
        var depth = 0
        var cursor = 0
        while (cursor < text.length - 1) {
            when {
                text.startsWith("<<", cursor) -> {
                    depth++
                    cursor += 2
                }
                text.startsWith(">>", cursor) -> {
                    depth--
                    cursor += 2
                    if (depth == 0) return text.substring(0, cursor)
                }
                else -> cursor++
            }
        }
        return null
    }

    private fun pageNumbers(index: PdfObjectIndex): List<Int> {
        val root = index.numbers.firstOrNull { number -> index.dictionary(number)?.let { CatalogType.containsMatchIn(it) } == true }
        val pagesRoot = root?.let { index.dictionary(it) }?.let { PagesKey.find(it) }?.groupValues?.get(1)?.toIntOrNull()
        val ordered = pagesRoot?.let { collect(index, it, HashSet()) }.orEmpty()
        if (ordered.isNotEmpty()) return ordered
        return index.numbers.filter { number -> index.dictionary(number)?.let { PageType.containsMatchIn(it) } == true }
    }

    private fun collect(index: PdfObjectIndex, number: Int, visited: MutableSet<Int>): List<Int> {
        if (!visited.add(number)) return emptyList()
        val dictionary = index.dictionary(number) ?: return emptyList()
        val kids = KidsKey.find(dictionary)
            ?: return if (PageType.containsMatchIn(dictionary)) listOf(number) else emptyList()
        return Reference.findAll(kids.groupValues[1])
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .flatMap { collect(index, it, visited) }
            .toList()
    }
}
