package com.nunziotech.koradest.core.ai.orchestrator.tools

import com.nunziotech.koradest.core.ai.api.ActionRisk
import com.nunziotech.koradest.core.ai.api.AiDomain
import com.nunziotech.koradest.core.ai.api.AiTool
import com.nunziotech.koradest.core.ai.api.PendingAction
import com.nunziotech.koradest.core.domain.repository.BudgetRepository
import com.nunziotech.koradest.core.domain.repository.FamilyPlanRepository
import com.nunziotech.koradest.core.domain.usecase.SettleDueUseCase
import com.nunziotech.koradest.core.model.AppError
import com.nunziotech.koradest.core.model.BudgetCategory
import com.nunziotech.koradest.core.model.BudgetEntry
import com.nunziotech.koradest.core.model.Outcome
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val ToolJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class AddExpenseArgs(
    val description: String,
    val amountCents: Long,
    val date: String? = null,
    val category: String = BudgetCategory.OTHER_EXPENSE.name,
)

@Serializable
private data class PostponeLeaseArgs(
    val leaseId: String,
    val newDate: String,
)

@Singleton
class AddExpenseAiTool @Inject constructor(
    private val budget: BudgetRepository,
) : AiTool {

    override val id: String = "budget.add_expense"
    override val description: String = "Registra una spesa nel bilancio (richiede conferma utente)."
    override val domain: AiDomain = AiDomain.BUDGET

    override suspend fun preview(argumentsJson: String): Outcome<PendingAction> {
        val args = runCatching { ToolJson.decodeFromString<AddExpenseArgs>(argumentsJson) }.getOrNull()
            ?: return Outcome.Failure(AppError.Validation("args"))
        if (args.amountCents <= 0L || args.description.isBlank()) {
            return Outcome.Failure(AppError.Validation("amount"))
        }
        return Outcome.Success(
            PendingAction(
                id = UUID.randomUUID().toString(),
                toolId = id,
                title = "Aggiungi spesa: ${args.description}",
                previewSummary = "Importo: %.2f € · Categoria: %s".format(args.amountCents / 100.0, args.category),
                argumentsJson = argumentsJson,
                riskLevel = ActionRisk.MEDIUM,
            ),
        )
    }

    override suspend fun execute(action: PendingAction): Outcome<String> {
        val args = runCatching { ToolJson.decodeFromString<AddExpenseArgs>(action.argumentsJson) }.getOrNull()
            ?: return Outcome.Failure(AppError.Validation("args"))
        val cat = BudgetCategory.entries.firstOrNull { it.name == args.category } ?: BudgetCategory.OTHER_EXPENSE
        val date = args.date?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
        val entry = BudgetEntry(
            id = "kora:${UUID.randomUUID()}",
            date = date,
            description = args.description.trim(),
            amountCents = args.amountCents,
            category = cat,
            recurring = false,
            notes = "",
            sourcePayslipId = null,
        )
        return when (val saved = budget.saveEntry(entry)) {
            is Outcome.Success -> Outcome.Success("Spesa registrata nei movimenti.")
            is Outcome.Failure -> saved
        }
    }
}

@Singleton
class PostponeLeaseAiTool @Inject constructor(
    private val plans: FamilyPlanRepository,
    private val settleDue: SettleDueUseCase,
) : AiTool {

    override val id: String = "lease.postpone"
    override val description: String = "Posticipa la prossima scadenza dell'affitto (richiede conferma)."
    override val domain: AiDomain = AiDomain.LEASE

    override suspend fun preview(argumentsJson: String): Outcome<PendingAction> {
        val args = runCatching { ToolJson.decodeFromString<PostponeLeaseArgs>(argumentsJson) }.getOrNull()
            ?: return Outcome.Failure(AppError.Validation("args"))
        val newDate = runCatching { LocalDate.parse(args.newDate) }.getOrNull()
            ?: return Outcome.Failure(AppError.Validation("newDate"))
        val lease = plans.observe().first().leases.firstOrNull { it.id == args.leaseId }
            ?: return Outcome.Failure(AppError.Validation("lease"))
        return Outcome.Success(
            PendingAction(
                id = UUID.randomUUID().toString(),
                toolId = id,
                title = "Posticipa ${lease.name}",
                previewSummary = "Da ${lease.nextDue} a $newDate",
                argumentsJson = argumentsJson,
                riskLevel = ActionRisk.MEDIUM,
            ),
        )
    }

    override suspend fun execute(action: PendingAction): Outcome<String> {
        val args = runCatching { ToolJson.decodeFromString<PostponeLeaseArgs>(action.argumentsJson) }.getOrNull()
            ?: return Outcome.Failure(AppError.Validation("args"))
        val newDate = runCatching { LocalDate.parse(args.newDate) }.getOrNull()
            ?: return Outcome.Failure(AppError.Validation("newDate"))
        return when (val res = settleDue.postponeLease(args.leaseId, newDate)) {
            is Outcome.Success -> Outcome.Success("Scadenza affitto spostata al $newDate.")
            is Outcome.Failure -> res
        }
    }
}
