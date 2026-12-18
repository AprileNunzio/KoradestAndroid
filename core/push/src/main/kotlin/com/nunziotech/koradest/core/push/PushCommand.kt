package com.nunziotech.koradest.core.push

sealed interface PushCommand {
    data object RefreshNotices : PushCommand

    companion object {
        fun from(data: Map<String, String>): PushCommand? =
            when (data[PushConfig.CommandKey]) {
                PushConfig.CommandRefreshNotices -> RefreshNotices
                else -> null
            }
    }
}
