package com.quare.bibleplanner.android.feature.daystudy

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.study.AiDisclaimerText
import com.quare.bibleplanner.android.designsystem.study.ExpandableText
import com.quare.bibleplanner.core.daystudy.domain.model.DayStudyModel
import com.quare.bibleplanner.core.daystudy.domain.model.FactModel
import com.quare.bibleplanner.core.daystudy.domain.model.HistoricalContextModel
import com.quare.bibleplanner.core.daystudy.domain.model.QaModel
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyTab
import kotlinx.coroutines.launch

private val contentMaxWidth = 680.dp
private val tabContentPadding = PaddingValues(
    start = 20.dp,
    top = 16.dp,
    end = 20.dp,
    bottom = 24.dp,
)
private const val EXPANDED_ARROW_DEGREES = 180f
private const val CONTEXT_COLLAPSED_MAX_LINES = 4

@get:StringRes
private val DayStudyTab.titleRes: Int
    get() = when (this) {
        DayStudyTab.SUMMARY -> R.string.day_study_tab_summary
        DayStudyTab.CONTEXT -> R.string.day_study_tab_context
        DayStudyTab.QUESTIONS -> R.string.day_study_tab_questions
    }

@Composable
internal fun DayStudyTabbedContent(
    study: DayStudyModel,
    showHeader: Boolean,
    onAskAiClick: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { DayStudyTab.entries.size })
    val coroutineScope = rememberCoroutineScope()
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showHeader) {
            DayStudyHeader(
                passageLabel = study.passageLabel,
                showIcon = true,
                modifier = Modifier
                    .widthIn(max = contentMaxWidth)
                    .fillMaxWidth()
                    .padding(
                        start = 20.dp,
                        top = 16.dp,
                        end = 20.dp,
                        bottom = 12.dp,
                    ),
            )
        }
        SecondaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            modifier = Modifier.fillMaxWidth(),
            containerColor = Color.Transparent,
        ) {
            DayStudyTab.entries.forEach { tab ->
                Tab(
                    selected = tab.ordinal == pagerState.currentPage,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(tab.ordinal) } },
                    text = {
                        Text(
                            text = stringResource(tab.titleRes),
                            fontWeight = FontWeight.SemiBold,
                        )
                    },
                    selectedContentColor = MaterialTheme.colorScheme.onSurface,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = DayStudyTab.entries.size,
        ) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = contentMaxWidth)
                        .fillMaxWidth()
                        .padding(tabContentPadding),
                ) {
                    when (DayStudyTab.entries[page]) {
                        DayStudyTab.SUMMARY -> SummaryTabContent(study)

                        DayStudyTab.CONTEXT -> ContextTabContent(study.context)

                        DayStudyTab.QUESTIONS -> QuestionsTabContent(
                            questions = study.commonQuestions,
                            passageLabel = study.passageLabel,
                            onAskAiClick = onAskAiClick,
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    AiDisclaimerText()
                }
            }
        }
    }
}

@Composable
private fun SummaryTabContent(study: DayStudyModel) {
    ExpandableText(text = study.overview)
    Spacer(modifier = Modifier.height(14.dp))
    Text(
        text = stringResource(R.string.day_study_summary_by_chapter),
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        study.chapterSummaries.forEachIndexed { index, chapterSummary ->
            ExpandableCard(
                title = chapterSummary.title,
                body = chapterSummary.body,
                initiallyExpanded = index == 0,
            )
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.day_study_summary_takeaways),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            study.takeaways.forEach { takeaway ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = takeaway,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextTabContent(context: HistoricalContextModel) {
    TabTitleRow(
        icon = Icons.Rounded.HistoryEdu,
        title = stringResource(R.string.day_study_context_title),
    )
    Spacer(modifier = Modifier.height(14.dp))
    ExpandableText(
        text = context.body,
        collapsedMaxLines = CONTEXT_COLLAPSED_MAX_LINES,
    )
    Spacer(modifier = Modifier.height(14.dp))
    FactsSurface(facts = context.facts)
}

@Composable
private fun FactsSurface(facts: List<FactModel>) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            facts.forEachIndexed { index, fact ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = fact.label,
                        modifier = Modifier.widthIn(min = 62.dp),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = fact.value,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuestionsTabContent(
    questions: List<QaModel>,
    passageLabel: String,
    onAskAiClick: () -> Unit,
) {
    TabTitleRow(
        icon = Icons.AutoMirrored.Rounded.HelpOutline,
        title = stringResource(R.string.day_study_questions_title),
    )
    Spacer(modifier = Modifier.height(14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        questions.forEach { question ->
            ExpandableCard(
                title = question.question,
                body = question.answer,
                initiallyExpanded = false,
            )
        }
    }
    Spacer(modifier = Modifier.height(14.dp))
    AskAboutReadingCard(
        passageLabel = passageLabel,
        onClick = onAskAiClick,
    )
}

@Composable
private fun TabTitleRow(
    icon: ImageVector,
    title: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = title,
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ExpandableCard(
    title: String,
    body: String,
    initiallyExpanded: Boolean,
) {
    var isExpanded by rememberSaveable { mutableStateOf(initiallyExpanded) }
    val arrowRotation by animateFloatAsState(
        targetValue = if (isExpanded) EXPANDED_ARROW_DEGREES else 0f,
        label = "expandable_card_arrow",
    )
    Surface(
        onClick = { isExpanded = !isExpanded },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.graphicsLayer { rotationZ = arrowRotation },
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AnimatedVisibility(isExpanded) {
                Text(
                    text = body,
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// Why: the chat entry is a soft highlight, not the screen's main action, so it is tonal like the reader's end card.
@Composable
private fun AskAboutReadingCard(
    passageLabel: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.day_study_chat_entry_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = CircleShape,
                    ).padding(
                        start = 16.dp,
                        end = 12.dp,
                    ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.day_study_chat_entry_placeholder, passageLabel),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.day_study_chat_entry_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
