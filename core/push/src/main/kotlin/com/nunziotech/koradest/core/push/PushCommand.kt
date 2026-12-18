package com.nunziotech.koradest.core.push

sealed interface PushCommand {
    data object RefreshNotices : PushCommand

    data class Alert(val id: String?, val title: String, val body: String) : PushCommand

    companion object {
        fun from(data: Map<String, String>): PushCommand? =
            when (data[PushConfig.CommandKey]) {
                PushConfig.CommandRefreshNotices -> RefreshNotices
                PushConfig.CommandAlert -> alert(data)
                else -> null
            }

        private fun alert(data: Map<String, String>): Alert? {
            val title = data[PushConfig.KeyTitle]?.trim().orEmpty()
            val body = data[PushConfig.KeyBody]?.trim().orEmpty()
            if (title.isEmpty() && body.isEmpty()) return null
            return Alert(data[PushConfig.KeyId]?.trim()?.takeIf { it.isNotEmpty() }, title, body)
        }
    }
}
