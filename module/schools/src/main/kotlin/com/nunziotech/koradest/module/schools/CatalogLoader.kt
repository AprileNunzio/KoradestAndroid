package com.nunziotech.koradest.module.schools

import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.Outcome
import java.io.IOException
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object CatalogLoader {
    private const val ResourcePath = "/com/nunziotech/koradest/module/schools/"
    private const val ExpectedColumns = 11
    private val Header = listOf(
        "code", "name", "address", "postalCode", "municipality", "province", "region", "type", "referenceCode", "referenceName", "management",
    )
    private val Format = Json { ignoreUnknownKeys = true }

    fun bundled(): Outcome<SchoolCatalog> {
        val data = CatalogLoader::class.java.getResourceAsStream(ResourcePath + "schools.tsv.gz")
        val info = CatalogLoader::class.java.getResourceAsStream(ResourcePath + "schools-source.json")
        if (data == null || info == null) return Outcome.Failure(AppError.Storage)
        return data.use { schools -> info.use { meta -> load(schools, meta) } }
    }

    fun load(compressedTsv: InputStream, sourceJson: InputStream): Outcome<SchoolCatalog> =
        try {
            val info = Format.decodeFromString(CatalogInfo.serializer(), sourceJson.readBytes().toString(Charsets.UTF_8))
            val schools = GZIPInputStream(compressedTsv).bufferedReader(Charsets.UTF_8).useLines { lines ->
                val iterator = lines.iterator()
                if (!iterator.hasNext() || iterator.next().split('\t') != Header) {
                    return Outcome.Failure(AppError.Parsing)
                }
                buildList {
                    while (iterator.hasNext()) {
                        val line = iterator.next()
                        if (line.isNotEmpty()) add(parse(line) ?: return Outcome.Failure(AppError.Parsing))
                    }
                }
            }
            if (schools.size != info.records) Outcome.Failure(AppError.Parsing) else Outcome.Success(InMemorySchoolCatalog(schools, info))
        } catch (_: ZipException) {
            Outcome.Failure(AppError.Parsing)
        } catch (_: SerializationException) {
            Outcome.Failure(AppError.Parsing)
        } catch (_: IOException) {
            Outcome.Failure(AppError.Storage)
        }

    private fun parse(line: String): School? {
        val columns = line.split('\t')
        if (columns.size != ExpectedColumns) return null
        val management = when (columns[10]) {
            "STATALE" -> Management.STATE
            "PARITARIA" -> Management.PRIVATE_EQUALIZED
            else -> return null
        }
        return School(
            code = columns[0],
            name = columns[1],
            address = columns[2],
            postalCode = columns[3],
            municipality = columns[4],
            province = columns[5],
            region = columns[6],
            type = columns[7],
            referenceCode = columns[8],
            referenceName = columns[9],
            management = management,
        )
    }
}

fun CatalogLoader.bundledOrEmpty(): SchoolCatalog = when (val outcome = bundled()) {
    is Outcome.Success -> outcome.value
    is Outcome.Failure -> InMemorySchoolCatalog(emptyList(), CatalogInfo("", "", 0, "", "", ""))
}
