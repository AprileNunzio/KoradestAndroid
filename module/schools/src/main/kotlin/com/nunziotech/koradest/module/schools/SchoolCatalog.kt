package com.nunziotech.koradest.module.schools

interface SchoolCatalog {
    val info: CatalogInfo
    fun byCode(code: String): School?
    fun search(query: SchoolQuery): List<School>
    fun regions(): List<String>
    fun provinces(region: String? = null): List<String>
    fun types(): List<String>
    fun branches(referenceCode: String): List<School>
    fun statistics(): CatalogStatistics
}

internal class InMemorySchoolCatalog(
    private val schools: List<School>,
    override val info: CatalogInfo,
) : SchoolCatalog {

    private class Entry(val school: School, val haystack: String, val nameKey: String)

    private val entries by lazy { schools.map { school ->
        val name = TextNormalizer.normalize(school.name)
        Entry(
            school = school,
            haystack = TextNormalizer.normalize(
                listOf(school.code, school.name, school.municipality, school.address, school.referenceName, school.referenceCode)
                    .joinToString(" "),
            ),
            nameKey = name,
        )
    } }
    private val byCode = schools.associateBy { it.code }
    private val branchesByReference = schools.filter { it.referenceCode.isNotEmpty() }.groupBy { it.referenceCode }
    private val entriesByProvince by lazy {
        entries.groupBy { TextNormalizer.normalize(it.school.province) }
    }
    private val entriesByRegion by lazy {
        entries.groupBy { TextNormalizer.normalize(it.school.region) }
    }

    override fun byCode(code: String): School? = byCode[code.trim().uppercase()]

    override fun search(query: SchoolQuery): List<School> {
        val limit = query.limit.coerceIn(1, SchoolQuery.MaxLimit)
        val tokens = TextNormalizer.tokens(query.text)
        val region = query.region?.let(TextNormalizer::normalize)
        val province = query.province?.let(TextNormalizer::normalize)
        val type = query.type?.let(TextNormalizer::normalize)
        val exactCode = if (tokens.size == 1) byCode(query.text) else null
        val pool = when {
            province != null -> entriesByProvince[province].orEmpty()
            region != null -> entriesByRegion[region].orEmpty()
            else -> entries
        }
        val matches = pool.asSequence().filter { entry ->
            val school = entry.school
            (query.management == null || school.management == query.management) &&
                (region == null || TextNormalizer.normalize(school.region) == region) &&
                (province == null || TextNormalizer.normalize(school.province) == province) &&
                (type == null || TextNormalizer.normalize(school.type) == type) &&
                tokens.all { entry.haystack.contains(it) }
        }
        val ranked = matches.sortedWith(
            compareBy<Entry>(
                { if (it.school === exactCode) 0 else 1 },
                { if (tokens.isNotEmpty() && tokens.all { token -> it.nameKey.startsWith(token) || it.nameKey.contains(" $token") }) 0 else 1 },
                { if (it.school.isMainOffice) 0 else 1 },
                { it.school.name },
                { it.school.code },
            ),
        )
        return ranked.take(limit).map { it.school }.toList()
    }

    override fun regions(): List<String> = schools.map { it.region }.filter { it.isNotEmpty() }.distinct().sorted()

    override fun provinces(region: String?): List<String> {
        val key = region?.let(TextNormalizer::normalize)
        return schools.filter { key == null || TextNormalizer.normalize(it.region) == key }
            .map { it.province }.filter { it.isNotEmpty() }.distinct().sorted()
    }

    override fun types(): List<String> = schools.map { it.type }.filter { it.isNotEmpty() }.distinct().sorted()

    override fun branches(referenceCode: String): List<School> =
        branchesByReference[referenceCode.trim().uppercase()].orEmpty().sortedBy { it.code }

    override fun statistics(): CatalogStatistics = CatalogStatistics(
        total = schools.size,
        state = schools.count { it.management == Management.STATE },
        privateEqualized = schools.count { it.management == Management.PRIVATE_EQUALIZED },
        byRegion = schools.groupingBy { it.region }.eachCount().toList().sortedByDescending { it.second }.toMap(),
        byType = schools.groupingBy { it.type }.eachCount().toList().sortedByDescending { it.second }.toMap(),
    )
}
