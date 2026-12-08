package com.nunziotech.koradest.feature.anagrafica

import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.NoipaSnapshot
import com.nunziotech.koradest.module.profile.Address
import com.nunziotech.koradest.module.profile.Contacts
import com.nunziotech.koradest.module.profile.FiscalCode
import com.nunziotech.koradest.module.profile.Identity
import com.nunziotech.koradest.module.profile.MaritalStatus
import com.nunziotech.koradest.module.profile.ProfileValidator
import com.nunziotech.koradest.module.profile.Sex
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

internal data class NoipaProfileImport(
    val identity: Identity,
    val residence: Address,
    val domicile: Address,
    val domicileDiffers: Boolean,
    val contacts: Contacts,
    val importedCount: Int,
)

internal object NoipaProfileImporter {

    private val DateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
        DateTimeFormatter.ofPattern("yyyyMMdd"),
    )
    private val TrailingNumber = Regex("^(.+?)\\s*,?\\s*(\\d+[a-zA-Z0-9/]{0,6})$")
    private val PecDomains = listOf("pec.it", "legalmail.it", "arubapec.it", "postecert.it", "cert.it", "telecompost.it")

    fun hasData(snapshot: NoipaSnapshot, archive: NoipaArchive): Boolean {
        if (!snapshot.profile?.displayName.isNullOrBlank()) return true
        val personalKinds = setOf(
            NoipaRecordKind.IDENTITY,
            NoipaRecordKind.RESIDENCE,
            NoipaRecordKind.DOMICILE,
            NoipaRecordKind.CONTACTS,
        )
        return archive.records.any { it.kind in personalKinds && it.fields.isNotEmpty() }
    }

    fun merge(
        currentIdentity: Identity,
        currentResidence: Address,
        currentDomicile: Address,
        currentDomicileDiffers: Boolean,
        currentContacts: Contacts,
        snapshot: NoipaSnapshot,
        archive: NoipaArchive,
        today: LocalDate,
    ): NoipaProfileImport {
        var count = 0

        val nextIdentity = mergeIdentity(currentIdentity, snapshot, archive, today) { count++ }
        val nextResidence = mergeAddress(currentResidence, archive, NoipaRecordKind.RESIDENCE) { count++ }
        val rawNoipaDomicile = extractAddress(archive, NoipaRecordKind.DOMICILE)
        val noipaDomicileDistinct = !rawNoipaDomicile.isEmpty && !sameAddress(rawNoipaDomicile, nextResidence)
        val nextDomicileDiffers = currentDomicileDiffers || noipaDomicileDistinct
        val nextDomicile = if (nextDomicileDiffers) {
            mergeAddress(currentDomicile, archive, NoipaRecordKind.DOMICILE) { count++ }
        } else {
            currentDomicile
        }
        val nextContacts = mergeContacts(currentContacts, archive) { count++ }

        return NoipaProfileImport(
            identity = nextIdentity,
            residence = nextResidence,
            domicile = nextDomicile,
            domicileDiffers = nextDomicileDiffers,
            contacts = nextContacts,
            importedCount = count,
        )
    }

    private fun mergeIdentity(
        current: Identity,
        snapshot: NoipaSnapshot,
        archive: NoipaArchive,
        today: LocalDate,
        onFilled: () -> Unit,
    ): Identity {
        var firstName = field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.FIRST_NAME)
        var lastName = field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.LAST_NAME)
        if (firstName.isBlank() || lastName.isBlank()) {
            val words = snapshot.profile?.displayName.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.size >= 2) {
                if (firstName.isBlank()) firstName = words.first()
                if (lastName.isBlank()) lastName = words.drop(1).joinToString(" ")
            }
        }
        val rawCf = field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.FISCAL_CODE).uppercase()
            .takeIf { FiscalCode.isValid(it) }
        val decoded = (rawCf ?: current.fiscalCode.takeIf(FiscalCode::isValid))
            ?.let { FiscalCode.birthDateAndSex(it, today.year) }
        val parsedBirth = parseDate(field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.BIRTH_DATE)) ?: decoded?.first
        val parsedSex = parseSex(field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.SEX)) ?: decoded?.second
        val parsedPlace = field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.BIRTH_PLACE)
        val parsedBirthProv = resolveProvinceCode(field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.BIRTH_PROVINCE))
        val parsedCitizenship = field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.CITIZENSHIP)
        val parsedMarital = parseMaritalStatus(field(archive, NoipaRecordKind.IDENTITY, NoipaFieldKey.MARITAL_STATUS))

        var out = current
        if (out.firstName.isBlank() && firstName.isNotBlank()) {
            out = out.copy(firstName = titleCase(firstName)); onFilled()
        }
        if (out.lastName.isBlank() && lastName.isNotBlank()) {
            out = out.copy(lastName = titleCase(lastName)); onFilled()
        }
        if (out.fiscalCode.isBlank() && !rawCf.isNullOrBlank()) {
            val candidate = out.copy(fiscalCode = rawCf)
            if (FiscalCode.matches(candidate, today.year)) {
                out = candidate; onFilled()
            }
        }
        if (out.birthDate == null && parsedBirth != null && !parsedBirth.isAfter(today)) {
            val candidate = out.copy(birthDate = parsedBirth)
            if (candidate.fiscalCode.isBlank() || FiscalCode.matches(candidate, today.year)) {
                out = candidate; onFilled()
            }
        }
        if (out.sex == null && parsedSex != null) {
            val candidate = out.copy(sex = parsedSex)
            if (candidate.fiscalCode.isBlank() || FiscalCode.matches(candidate, today.year)) {
                out = candidate; onFilled()
            }
        }
        if (out.birthPlace.isBlank() && parsedPlace.isNotBlank()) {
            out = out.copy(birthPlace = titleCase(parsedPlace)); onFilled()
        }
        if (out.birthProvince.isBlank() && parsedBirthProv.isNotBlank()) {
            out = out.copy(birthProvince = parsedBirthProv); onFilled()
        }
        if (out.citizenship.isBlank() && parsedCitizenship.isNotBlank()) {
            out = out.copy(citizenship = titleCase(parsedCitizenship)); onFilled()
        }
        if (out.maritalStatus == null && parsedMarital != null) {
            out = out.copy(maritalStatus = parsedMarital); onFilled()
        }
        return out
    }

    private fun extractAddress(archive: NoipaArchive, kind: NoipaRecordKind): Address {
        val rawStreet = field(archive, kind, NoipaFieldKey.ADDRESS)
        var street = rawStreet
        var number = field(archive, kind, NoipaFieldKey.STREET_NUMBER)
        if (number.isBlank() && rawStreet.isNotBlank()) {
            val match = TrailingNumber.matchEntire(rawStreet)
            if (match != null) {
                street = match.groupValues[1].trim()
                number = match.groupValues[2].trim().take(10)
            }
        }
        val postcode = field(archive, kind, NoipaFieldKey.POSTCODE).filter(Char::isDigit).takeIf { it.length == 5 }.orEmpty()
        val city = field(archive, kind, NoipaFieldKey.CITY)
        val province = resolveProvinceCode(field(archive, kind, NoipaFieldKey.PROVINCE))
        return Address(
            street = if (street.isNotBlank()) titleCase(street) else "",
            streetNumber = number.take(10),
            postalCode = postcode,
            city = if (city.isNotBlank()) titleCase(city) else "",
            province = province,
        )
    }

    private fun mergeAddress(current: Address, archive: NoipaArchive, kind: NoipaRecordKind, onFilled: () -> Unit): Address {
        val parsed = extractAddress(archive, kind)
        if (parsed.isEmpty) return current
        var out = current
        var added = 0
        if (out.street.isBlank() && parsed.street.isNotBlank()) { out = out.copy(street = parsed.street); added++ }
        if (out.streetNumber.isBlank() && parsed.streetNumber.isNotBlank()) { out = out.copy(streetNumber = parsed.streetNumber); added++ }
        if (out.postalCode.isBlank() && parsed.postalCode.isNotBlank()) { out = out.copy(postalCode = parsed.postalCode); added++ }
        if (out.city.isBlank() && parsed.city.isNotBlank()) { out = out.copy(city = parsed.city); added++ }
        if (out.province.isBlank() && parsed.province.isNotBlank()) { out = out.copy(province = parsed.province); added++ }
        if (added == 0 || ProfileValidator.address(out, kind.name) != null) return current
        repeat(added) { onFilled() }
        return out
    }

    private fun mergeContacts(current: Contacts, archive: NoipaArchive, onFilled: () -> Unit): Contacts {
        val rawEmail = field(archive, NoipaRecordKind.CONTACTS, NoipaFieldKey.EMAIL).lowercase(Locale.ROOT)
        val rawPec = field(archive, NoipaRecordKind.CONTACTS, NoipaFieldKey.PEC).lowercase(Locale.ROOT)
        val rawMobile = sanitizePhone(field(archive, NoipaRecordKind.CONTACTS, NoipaFieldKey.MOBILE))
        val rawPhone = sanitizePhone(field(archive, NoipaRecordKind.CONTACTS, NoipaFieldKey.PHONE))

        var out = current
        val emailIsPec = rawEmail.isNotBlank() && PecDomains.any { rawEmail.endsWith(it) }
        val candidateEmail = rawEmail.takeUnless { emailIsPec }.orEmpty()
        val candidatePec = rawPec.ifBlank { if (emailIsPec) rawEmail else "" }

        if (out.email.isBlank() && candidateEmail.isNotBlank()) {
            val next = out.copy(email = candidateEmail)
            if (ProfileValidator.contacts(next) == null) { out = next; onFilled() }
        }
        if (out.certifiedEmail.isBlank() && candidatePec.isNotBlank()) {
            val next = out.copy(certifiedEmail = candidatePec)
            if (ProfileValidator.contacts(next) == null) { out = next; onFilled() }
        }
        val mobileCandidate = rawMobile.ifBlank {
            rawPhone.takeIf { it.removePrefix("+39").startsWith("3") }.orEmpty()
        }
        val landlineCandidate = rawPhone.takeUnless { it.removePrefix("+39").startsWith("3") }.orEmpty()
        if (out.mobile.isBlank() && mobileCandidate.isNotBlank()) {
            val next = out.copy(mobile = mobileCandidate)
            if (ProfileValidator.contacts(next) == null) { out = next; onFilled() }
        }
        if (out.landline.isBlank() && landlineCandidate.isNotBlank()) {
            val next = out.copy(landline = landlineCandidate)
            if (ProfileValidator.contacts(next) == null) { out = next; onFilled() }
        }
        return out
    }

    private fun sameAddress(a: Address, b: Address): Boolean =
        a.street.equals(b.street, ignoreCase = true) &&
            a.streetNumber.equals(b.streetNumber, ignoreCase = true) &&
            a.postalCode == b.postalCode &&
            a.city.equals(b.city, ignoreCase = true) &&
            a.province.equals(b.province, ignoreCase = true)

    private fun sanitizePhone(raw: String): String =
        raw.filter { it.isDigit() || it == '+' }.take(16)

    private fun field(archive: NoipaArchive, kind: NoipaRecordKind, key: NoipaFieldKey): String =
        archive.records
            .filter { it.kind == kind }
            .firstNotNullOfOrNull { rec -> rec.fields.firstOrNull { it.key == key }?.value?.trim()?.takeIf { it.isNotEmpty() } }
            .orEmpty()

    private fun parseDate(raw: String): LocalDate? {
        if (raw.isBlank()) return null
        val cleaned = raw.trim().substringBefore('T').substringBefore(' ')
        for (format in DateFormats) {
            try {
                return LocalDate.parse(cleaned, format)
            } catch (_: DateTimeParseException) {
                // try next format
            }
        }
        return null
    }

    private fun parseSex(raw: String): Sex? = when (raw.trim().uppercase(Locale.ITALIAN)) {
        "M", "MASCHIO", "MALE" -> Sex.MALE
        "F", "FEMMINA", "FEMALE" -> Sex.FEMALE
        else -> null
    }

    private fun parseMaritalStatus(raw: String): MaritalStatus? {
        val text = raw.trim().lowercase(Locale.ITALIAN)
        return when {
            text.isEmpty() -> null
            "celibe" in text || "nubile" in text || "libero" in text -> MaritalStatus.SINGLE
            "coniug" in text || "sposat" in text -> MaritalStatus.MARRIED
            "unito" in text || "unione" in text -> MaritalStatus.CIVIL_UNION
            "conviv" in text -> MaritalStatus.COHABITING
            "separat" in text -> MaritalStatus.SEPARATED
            "divorzi" in text -> MaritalStatus.DIVORCED
            "vedov" in text -> MaritalStatus.WIDOWED
            else -> null
        }
    }

    private fun titleCase(raw: String): String = raw.trim()
        .lowercase(Locale.ITALIAN)
        .split(Regex("\\s+"))
        .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase(Locale.ITALIAN) } }

    internal fun resolveProvinceCode(raw: String): String {
        val clean = raw.trim()
        if (clean.isEmpty()) return ""
        if (clean.length == 2 && clean.all(Char::isLetter)) return clean.uppercase(Locale.ROOT)
        return ItalianProvinces[clean.lowercase(Locale.ITALIAN)].orEmpty()
    }

    private val ItalianProvinces: Map<String, String> = mapOf(
        "agrigento" to "AG", "alessandria" to "AL", "ancona" to "AN", "aosta" to "AO", "valle d'aosta" to "AO",
        "arezzo" to "AR", "ascoli piceno" to "AP", "asti" to "AT", "avellino" to "AV", "bari" to "BA",
        "barletta-andria-trani" to "BT", "belluno" to "BL", "benevento" to "BN", "bergamo" to "BG", "biella" to "BI",
        "bologna" to "BO", "bolzano" to "BZ", "brescia" to "BS", "brindisi" to "BR", "cagliari" to "CA",
        "caltanissetta" to "CL", "campobasso" to "CB", "caserta" to "CE", "catania" to "CT", "catanzaro" to "CZ",
        "chieti" to "CH", "como" to "CO", "cosenza" to "CS", "cremona" to "CR", "crotone" to "KR", "cuneo" to "CN",
        "enna" to "EN", "fermo" to "FM", "ferrara" to "FE", "firenze" to "FI", "foggia" to "FG",
        "forlì-cesena" to "FC", "forli-cesena" to "FC", "frosinone" to "FR", "genova" to "GE", "gorizia" to "GO",
        "grosseto" to "GR", "imperia" to "IM", "isernia" to "IS", "l'aquila" to "AQ", "la spezia" to "SP",
        "latina" to "LT", "lecce" to "LE", "lecco" to "LC", "livorno" to "LI", "lodi" to "LO", "lucca" to "LU",
        "macerata" to "MC", "mantova" to "MN", "massa-carrara" to "MS", "matera" to "MT", "messina" to "ME",
        "milano" to "MI", "modena" to "MO", "monza e della brianza" to "MB", "monza e brianza" to "MB",
        "napoli" to "NA", "novara" to "NO", "nuoro" to "NU", "oristano" to "OR", "padova" to "PD",
        "palermo" to "PA", "parma" to "PR", "pavia" to "PV", "perugia" to "PG", "pesaro e urbino" to "PU",
        "pescara" to "PE", "piacenza" to "PC", "pisa" to "PI", "pistoia" to "PT", "pordenone" to "PN",
        "potenza" to "PZ", "prato" to "PO", "ragusa" to "RG", "ravenna" to "RA", "reggio calabria" to "RC",
        "reggio di calabria" to "RC", "reggio emilia" to "RE", "reggio nell'emilia" to "RE", "rieti" to "RI",
        "rimini" to "RN", "roma" to "RM", "rovigo" to "RO", "salerno" to "SA", "sassari" to "SS", "savona" to "SV",
        "siena" to "SI", "siracusa" to "SR", "sondrio" to "SO", "sud sardegna" to "SU", "taranto" to "TA",
        "teramo" to "TE", "terni" to "TR", "torino" to "TO", "trapani" to "TP", "trento" to "TN", "treviso" to "TV",
        "trieste" to "TS", "udine" to "UD", "varese" to "VA", "venezia" to "VE", "verbano-cusio-ossola" to "VB",
        "vercelli" to "VC", "verona" to "VR", "vibo valentia" to "VV", "vicenza" to "VI", "viterbo" to "VT",
    )
}
