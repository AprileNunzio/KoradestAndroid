package com.nunziotech.koradest.core.appupdate

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data object ReadyToInstall : AppUpdateState
}
