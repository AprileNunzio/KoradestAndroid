package com.nunziotech.koradest.module.schools

class DeferredSchoolCatalog(load: () -> SchoolCatalog) : SchoolCatalog {

    private val loaded by lazy(load)

    override val info: CatalogInfo get() = loaded.info

    override fun byCode(code: String): School? = loaded.byCode(code)

    override fun search(query: SchoolQuery): List<School> = loaded.search(query)

    override fun regions(): List<String> = loaded.regions()

    override fun provinces(region: String?): List<String> = loaded.provinces(region)

    override fun types(): List<String> = loaded.types()

    override fun branches(referenceCode: String): List<School> = loaded.branches(referenceCode)

    override fun statistics(): CatalogStatistics = loaded.statistics()
}
