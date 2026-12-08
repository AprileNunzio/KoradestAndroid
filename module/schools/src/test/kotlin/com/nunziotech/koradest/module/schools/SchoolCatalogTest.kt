package com.nunziotech.koradest.module.schools

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.BeforeClass
import org.junit.Test

class SchoolCatalogTest {

    companion object {
        private lateinit var catalog: SchoolCatalog

        @BeforeClass
        @JvmStatic
        fun load() {
            catalog = (CatalogLoader.bundled() as Outcome.Success).value
        }
    }

    @Test
    fun bundledCatalogMatchesDeclaredSource() {
        assertEquals(catalog.info.records, catalog.statistics().total)
        assertEquals("202627", catalog.info.schoolYear)
        assertTrue(catalog.info.license.contains("IODL"))
        assertTrue(catalog.statistics().total > 60_000)
        assertTrue(catalog.statistics().state > 50_000)
    }

    @Test
    fun codesAreUniqueAndWellFormed() {
        val shape = Regex("^[A-Z]{2}[A-Z0-9]{8}$")
        val all = catalog.search(SchoolQuery(limit = SchoolQuery.MaxLimit))
        assertTrue(all.all { shape.matches(it.code) })
        assertEquals(all.size, all.map { it.code }.toSet().size)
    }

    @Test
    fun lookupByCodeIsCaseInsensitive() {
        val school = catalog.byCode("mnee83903a")
        assertNotNull(school)
        assertEquals("PRIMARIA SABBIONETA", school!!.name)
        assertEquals("MN", school.provinceCode)
        assertEquals(Management.STATE, school.management)
        assertNull(catalog.byCode("ZZZZZZZZZZ"))
    }

    @Test
    fun searchMatchesAccentsAndFilters() {
        val result = catalog.search(SchoolQuery(text = "sabbioneta primaria"))
        assertTrue(result.any { it.code == "MNEE83903A" })
        val filtered = catalog.search(SchoolQuery(text = "sabbioneta", province = "mantova", management = Management.STATE))
        assertTrue(filtered.isNotEmpty())
        assertTrue(filtered.all { it.province == "MANTOVA" && it.management == Management.STATE })
        assertTrue(catalog.search(SchoolQuery(text = "sabbioneta", region = "sicilia")).isEmpty())
    }

    @Test
    fun exactCodeRanksFirstAndLimitIsHonoured() {
        assertEquals("MNEE83903A", catalog.search(SchoolQuery(text = "MNEE83903A")).first().code)
        assertEquals(5, catalog.search(SchoolQuery(text = "scuola", limit = 5)).size)
    }

    @Test
    fun branchesBelongToTheirReferenceInstitute() {
        val branches = catalog.branches("MNIC839006")
        assertTrue(branches.isNotEmpty())
        assertTrue(branches.all { it.referenceCode == "MNIC839006" })
    }

    @Test
    fun facetsAreSortedAndNotEmpty() {
        assertTrue(catalog.regions().contains("LOMBARDIA"))
        assertEquals(catalog.regions().sorted(), catalog.regions())
        assertTrue(catalog.provinces("lombardia").contains("MANTOVA"))
        assertFalse(catalog.provinces("lombardia").contains("PALERMO"))
        assertTrue(catalog.types().isNotEmpty())
    }

    @Test
    fun corruptedInputIsRejected() {
        val bad = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write("wrong\theader\n".toByteArray()) } }
        val meta = """{"schoolYear":"202627","publishedOn":"2026-09-01","records":0,"publisher":"x","portal":"x","license":"x"}"""
        val outcome = CatalogLoader.load(ByteArrayInputStream(bad.toByteArray()), ByteArrayInputStream(meta.toByteArray()))
        assertEquals(Outcome.Failure(AppError.Parsing), outcome)
        val notGzip = CatalogLoader.load(ByteArrayInputStream("plain".toByteArray()), ByteArrayInputStream(meta.toByteArray()))
        assertTrue(notGzip is Outcome.Failure)
    }
}
