package com.nunziotech.koradest.core.ai.orchestrator

import com.nunziotech.koradest.core.ai.api.AiTool
import com.nunziotech.koradest.core.ai.api.AiToolRegistry
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultAiToolRegistry @Inject constructor(
    private val tools: Set<@JvmSuppressWildcards AiTool>,
) : AiToolRegistry {
    private val byId = tools.associateBy { it.id }

    override fun list(): List<AiTool> = tools.toList()

    override fun find(id: String): AiTool? = byId[id]
}
