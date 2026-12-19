package com.nunziotech.koradest.notices

import android.content.Intent
import com.nunziotech.koradest.core.designsystem.component.ExpressiveTextButton
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.notices.NoticeRepository
import com.nunziotech.koradest.core.notices.RemoteNotice
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class MandatoryNoticeViewModel @Inject constructor(
    private val repository: NoticeRepository,
) : ViewModel() {
    val pending: StateFlow<List<RemoteNotice>> = repository.pendingMandatory

    fun acknowledge(id: String) = repository.acknowledge(id)

    fun recheck() = repository.refreshPending()
}

@Composable
fun MandatoryNoticeHost(viewModel: MandatoryNoticeViewModel = hiltViewModel()) {
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.recheck() }
    val notice = pending.firstOrNull() ?: return
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = {},
        title = { Text(notice.title) },
        text = {
            androidx.compose.foundation.layout.Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(notice.body)
            }
        },
        confirmButton = {
            ExpressiveTextButton(
                onClick = { viewModel.acknowledge(notice.id) },
                modifier = Modifier.androidxMinTouch(),
            ) { Text(stringResource(R.string.notice_acknowledge)) }
        },
        dismissButton = notice.url?.let { url ->
            {
                ExpressiveTextButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }
                    },
                    modifier = Modifier.androidxMinTouch(),
                ) { Text(stringResource(R.string.notice_open_link)) }
            }
        },
    )
}

private fun Modifier.androidxMinTouch(): Modifier =
    this.then(Modifier.defaultMinSize(minHeight = Dimensions.MinTouchTarget))
