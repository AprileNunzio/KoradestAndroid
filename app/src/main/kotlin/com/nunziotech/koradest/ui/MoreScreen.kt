package com.nunziotech.koradest.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PregnantWoman
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nunziotech.koradest.R
import com.nunziotech.koradest.core.ai.api.AiCapability
import com.nunziotech.koradest.core.ai.api.AiCapabilityProvider
import com.nunziotech.koradest.core.ai.api.AiSupportStatus
import com.nunziotech.koradest.core.designsystem.component.ScreenScaffold
import com.nunziotech.koradest.core.designsystem.rich.Accent
import com.nunziotech.koradest.core.designsystem.rich.GlassBadge
import com.nunziotech.koradest.core.designsystem.rich.GradientCard
import com.nunziotech.koradest.core.designsystem.rich.Gradients
import com.nunziotech.koradest.core.designsystem.rich.GroupTitle
import com.nunziotech.koradest.core.designsystem.rich.ListRow
import com.nunziotech.koradest.core.designsystem.rich.OnGradient
import com.nunziotech.koradest.core.designsystem.rich.appear
import com.nunziotech.koradest.core.designsystem.theme.Dimensions
import com.nunziotech.koradest.core.designsystem.theme.Spacing
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class MoreViewModel @Inject constructor(
    capabilityProvider: AiCapabilityProvider,
) : ViewModel() {
    val capability: StateFlow<AiCapability> = capabilityProvider.capability
}

@Composable
fun MoreScreen(
    onOpenChat: () -> Unit,
    onOpenSchoolLaws: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenGenitori: () -> Unit,
    onOpenGames: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoreViewModel = hiltViewModel(),
) {
    val capability = viewModel.capability.collectAsStateWithLifecycle().value
    val nanoAvailable = capability.status == AiSupportStatus.AVAILABLE

    ScreenScaffold(
        title = stringResource(R.string.more_title),
        modifier = modifier,
    ) { padding ->
        Box(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = Dimensions.ContentMaxWidth),
                contentPadding = PaddingValues(Spacing.M),
                verticalArrangement = Arrangement.spacedBy(Spacing.S),
            ) {
                item(key = "more-hero") {
                    GradientCard(
                        colors = Gradients.Hero,
                        modifier = Modifier.appear(0),
                        watermark = Icons.Filled.GridView,
                    ) {
                        Column(
                            modifier = Modifier.padding(Spacing.S),
                            verticalArrangement = Arrangement.spacedBy(Spacing.Xxs),
                        ) {
                            GlassBadge(Icons.Filled.GridView)
                            Text(
                                text = stringResource(R.string.more_hero_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnGradient,
                            )
                            Text(
                                text = stringResource(R.string.more_hero_subtitle),
                                style = MaterialTheme.typography.bodyLarge,
                                color = OnGradient,
                            )
                        }
                    }
                }

                item(key = "group-tools") {
                    GroupTitle(
                        text = stringResource(R.string.more_group_tools),
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item(key = "more-genitori") {
                    MoreRow(
                        icon = Icons.Filled.PregnantWoman,
                        colors = Gradients.Berry,
                        title = stringResource(R.string.more_genitori_title),
                        subtitle = stringResource(R.string.more_genitori_subtitle),
                        highlight = stringResource(R.string.more_genitori_badge),
                        onClick = onOpenGenitori,
                        modifier = Modifier.appear(1),
                    )
                }
                item(key = "more-chat") {
                    MoreRow(
                        icon = Icons.Filled.AutoAwesome,
                        colors = Gradients.Violet,
                        title = stringResource(R.string.more_chat_title),
                        subtitle = if (nanoAvailable) {
                            stringResource(R.string.more_chat_subtitle_nano)
                        } else {
                            stringResource(R.string.more_chat_subtitle_local)
                        },
                        highlight = if (nanoAvailable) {
                            stringResource(R.string.more_chat_badge_nano)
                        } else {
                            stringResource(R.string.more_chat_badge_local)
                        },
                        onClick = onOpenChat,
                        modifier = Modifier.appear(2),
                    )
                }
                item(key = "more-calendar") {
                    MoreRow(
                        icon = Icons.Filled.CalendarMonth,
                        colors = Gradients.Berry,
                        title = stringResource(R.string.more_calendar_title),
                        subtitle = stringResource(R.string.more_calendar_subtitle),
                        onClick = onOpenCalendar,
                        modifier = Modifier.appear(3),
                    )
                }
                item(key = "more-laws") {
                    MoreRow(
                        icon = Icons.Filled.Gavel,
                        colors = Gradients.Ocean,
                        title = stringResource(R.string.more_school_laws_title),
                        subtitle = stringResource(R.string.more_school_laws_subtitle),
                        onClick = onOpenSchoolLaws,
                        modifier = Modifier.appear(4),
                    )
                }

                item(key = "group-fun") {
                    GroupTitle(
                        text = stringResource(R.string.more_group_games),
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item(key = "more-games") {
                    MoreRow(
                        icon = Icons.Filled.SportsEsports,
                        colors = Gradients.Sunset,
                        title = stringResource(R.string.more_games_title),
                        subtitle = stringResource(R.string.more_games_subtitle),
                        onClick = onOpenGames,
                        modifier = Modifier.appear(3),
                    )
                }

                item(key = "group-system") {
                    GroupTitle(
                        text = stringResource(R.string.more_group_system),
                        modifier = Modifier.semantics { heading() },
                    )
                }
                item(key = "more-settings") {
                    MoreRow(
                        icon = Icons.Filled.Settings,
                        colors = Gradients.Emerald,
                        title = stringResource(R.string.more_settings_title),
                        subtitle = stringResource(R.string.more_settings_subtitle),
                        onClick = onOpenSettings,
                        modifier = Modifier.appear(4),
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreRow(
    icon: ImageVector,
    colors: List<Color>,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: String? = null,
) {
    ListRow(
        icon = icon,
        accent = Accent.PRIMARY,
        title = title,
        subtitle = subtitle,
        highlight = highlight,
        leading = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Brush.linearGradient(colors), MaterialTheme.shapes.large),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = OnGradient)
            }
        },
        onClick = onClick,
        trailing = {
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        modifier = modifier,
    )
}
