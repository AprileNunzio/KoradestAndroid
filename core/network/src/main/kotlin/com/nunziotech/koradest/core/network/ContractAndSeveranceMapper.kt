package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.ContractInstallmentSummary
import com.nunziotech.koradest.core.model.ContractVsgEntry
import com.nunziotech.koradest.core.model.SeveranceDetail
import com.nunziotech.koradest.core.model.SeverancePeriodLine
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object ContractAndSeveranceMapper {

    fun mapContract(
        contractId: String,
        body: JsonElement?,
        installmentRows: List<List<String>>,
        vsgRows: List<List<String>>,
    ): ContractDetail? {
        val obj = body as? JsonObject
        val contractCode = obj?.text("codiceContratto").orEmpty()
        val contractType = obj?.text("descrizioneTipoContratto").orEmpty()
        val sidiCode = obj?.text("codiceServizioSidi").orEmpty()
        val status = obj?.text("statoLavorazione").orEmpty()
        val startDate = parseDate(obj?.text("dataDecorrenza"))
        val endDate = parseDate(obj?.text("dataScadenza"))
        val contractDate = parseDate(obj?.text("dataContratto"))
        val protocol = obj?.text("numeroProtocollo").orEmpty()
        val actualHours = obj?.text("oreEffettive").orEmpty()
        val ordinaryHours = obj?.text("orarioCattedraOrd").orEmpty()
        val extraHours = obj?.text("orarioCattedraAgg").orEmpty()
        val supportFlag = obj?.text("flagSostegno").orEmpty()
        val termination = obj?.text("cessazione").orEmpty()
        val vacationDays = obj?.text("numeroGiorniFerie").orEmpty()
        val sadoPayment = obj?.text("pagamentoSado").orEmpty()

        val installments = installmentRows.mapNotNull { cells ->
            if (cells.size < 4) return@mapNotNull null
            val rata = cells[0].trim()
            if (rata.isEmpty()) return@mapNotNull null
            ContractInstallmentSummary(
                installment = rata,
                periodStart = cells[1].trim(),
                periodEnd = cells[2].trim(),
                grossLabel = cells[3].trim(),
            )
        }
        val vsg = vsgRows.mapNotNull { cells ->
            if (cells.size < 6) return@mapNotNull null
            val rawDesc = cells[0].trim()
            if (rawDesc.isEmpty()) return@mapNotNull null
            val desc = rawDesc.lowercase().replaceFirstChar { it.titlecase() }
            ContractVsgEntry(
                description = desc,
                periodStart = cells[4].trim(),
                periodEnd = cells[5].trim(),
            )
        }

        val hasAny = contractCode.isNotBlank() ||
            contractType.isNotBlank() ||
            status.isNotBlank() ||
            startDate != null ||
            installments.isNotEmpty() ||
            vsg.isNotEmpty()
        if (!hasAny) return null

        return ContractDetail(
            contractId = contractId,
            contractCode = contractCode,
            contractType = contractType,
            sidiServiceCode = sidiCode,
            processingStatus = status,
            startDate = startDate,
            endDate = endDate,
            contractDate = contractDate,
            protocolNumber = protocol,
            actualHours = actualHours,
            ordinaryChairHours = ordinaryHours,
            extraChairHours = extraHours,
            supportFlag = supportFlag,
            termination = termination,
            vacationDays = vacationDays,
            sadoPayment = sadoPayment,
            installments = installments,
            vsgEntries = vsg,
        )
    }

    fun mapSeverance(tfrId: String, rows: List<List<String>>): SeveranceDetail? {
        val lines = rows.mapNotNull { cells ->
            if (cells.size < 8) return@mapNotNull null
            val start = cells[0].trim()
            val end = cells[1].trim()
            val period = listOf(start, end).filter { it.isNotEmpty() }.joinToString(" - ")
            if (period.isEmpty()) return@mapNotNull null
            SeverancePeriodLine(
                period = period,
                hours = cells[2].trim(),
                presence = cells[3].trim(),
                basePay = cells[4].trim(),
                rpdCia = cells[5].trim(),
                otherAllowances = cells[6].trim(),
                thirteenthQuota = cells[7].trim(),
            )
        }
        if (lines.isEmpty()) return null
        return SeveranceDetail(tfrId = tfrId, lines = lines)
    }
}
