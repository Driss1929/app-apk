package com.aistudio.i2universe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aistudio.i2universe.domain.*
import com.aistudio.i2universe.ui.components.PillBadge
import com.aistudio.i2universe.ui.components.SectionHeader
import com.aistudio.i2universe.ui.components.WarmElevatedCard
import com.aistudio.i2universe.ui.viewmodel.UniverseUiState
import com.aistudio.i2universe.ui.viewmodel.UniverseViewModel
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailScreen(
    chapterNumber: Int,
    uiState: UniverseUiState,
    viewModel: UniverseViewModel,
    onBack: () -> Unit
) {
    val chapterMeta = uiState.chapters.firstOrNull { it.chapterNumber == chapterNumber }
    val questions = uiState.questionsByChapter[chapterNumber].orEmpty()
    val progress = uiState.raw.chapterProgress[chapterNumber] ?: ChapterProgress(chapterNumber, isUnlocked = chapterNumber == 1)
    val copy = uiCopyFor(uiState.lang)
    val viewer = uiState.viewer
    val myDone = if (viewer == PartnerUsername.IDRISS) progress.idrissCompleted else progress.imaneCompleted

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        chapterMeta?.let {
                            "Ch. $chapterNumber • ${pickText(uiState.lang, it.titleEn, it.titleFr, it.titleDarija)}"
                        } ?: "Chapter $chapterNumber",
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chapter_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = copy.backToJourney)
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                progress.resultsUnlocked -> ChapterComparisonView(
                    chapterNumber = chapterNumber,
                    questions = questions,
                    uiState = uiState,
                    onBack = onBack
                )
                myDone -> SealedWaitingView(
                    viewer = viewer,
                    partner = uiState.partner,
                    heading = copy.waitingHeading,
                    desc = copy.waitingDesc,
                    backLabel = copy.backToJourney,
                    onSwitchToPartner = { viewModel.repo.switchPartner(uiState.partner) },
                    onBack = onBack
                )
                else -> ActiveQuizSessionView(
                    questions = questions,
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun ActiveQuizSessionView(
    questions: List<QuestionSeed>,
    uiState: UniverseUiState,
    viewModel: UniverseViewModel
) {
    val viewer = uiState.viewer
    val copy = uiCopyFor(uiState.lang)
    val myAnswers = remember(uiState.raw.quizAnswers, viewer) {
        uiState.raw.quizAnswers.filter { it.username == viewer }.associateBy { it.questionId }
    }
    var index by remember(viewer, questions) {
        val firstUnanswered = questions.indexOfFirst { it.stableId !in myAnswers }
        mutableIntStateOf(if (firstUnanswered >= 0) firstUnanswered else 0)
    }

    if (questions.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("No questions found.") }
        return
    }
    val q = questions[index.coerceIn(0, questions.lastIndex)]
    val existing = myAnswers[q.stableId]?.answer

    var singleVal by remember(q.stableId, viewer) { mutableStateOf(existing?.singleValue.orEmpty()) }
    var textVal by remember(q.stableId, viewer) { mutableStateOf(existing?.textValue.orEmpty()) }
    var numVal by remember(q.stableId, viewer) { mutableFloatStateOf((existing?.numberValue ?: 5).toFloat()) }
    var multiSet by remember(q.stableId, viewer) { mutableStateOf(existing?.listValue?.toSet().orEmpty()) }
    var rankedList by remember(q.stableId, viewer) {
        mutableStateOf(
            existing?.listValue?.takeIf { it.isNotEmpty() }
                ?: q.optionsJson?.choices.orEmpty().map { it.value }
        )
    }
    var predictionVal by remember(q.stableId, viewer) { mutableStateOf("") }

    val needsPrediction = q.optionsJson?.hasPrediction == true && q.optionsJson.choices?.isNotEmpty() == true

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                PillBadge(text = "Question ${index + 1} / ${questions.size}")
                PillBadge(text = q.dimension.replaceFirstChar { it.uppercase() })
            }
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(progress = { (index + 1).toFloat() / questions.size }, modifier = Modifier.fillMaxWidth())
        }

        item {
            WarmElevatedCard {
                Text(
                    text = pickText(uiState.lang, q.promptEn, q.promptFr, q.promptDarija),
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(Modifier.height(14.dp))

                when (q.format) {
                    "whos_more_likely", "predict_partner", "this_or_that", "multiple_choice", "true_false", "scenario", "emoji_reaction", "anonymous_guess" -> {
                        val choices = q.optionsJson?.choices.orEmpty().ifEmpty {
                            listOf(
                                LocalizedOption("Idriss", "Idriss", "Idriss", "Idriss"),
                                LocalizedOption("Imane", "Imane", "Imane", "Imane"),
                                LocalizedOption("Both", "Both of us", "Nous deux", "Bjouj bina"),
                                LocalizedOption("Neither", "Neither", "Aucun", "Hta wahed")
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            choices.forEach { opt ->
                                val selected = singleVal == opt.value
                                val label = "${opt.emoji?.plus(" ") ?: ""}${pickText(uiState.lang, opt.en, opt.fr, opt.darija)}"
                                if (selected) {
                                    Button(onClick = { singleVal = opt.value }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                                } else {
                                    OutlinedButton(onClick = { singleVal = opt.value }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                                }
                            }
                        }
                    }

                    "multi_select" -> {
                        val choices = q.optionsJson?.choices.orEmpty()
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            choices.forEach { opt ->
                                val checked = opt.value in multiSet
                                FilterChip(
                                    selected = checked,
                                    onClick = { multiSet = if (checked) multiSet - opt.value else multiSet + opt.value },
                                    label = { Text(pickText(uiState.lang, opt.en, opt.fr, opt.darija)) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    "ranking" -> {
                        val choiceMap = q.optionsJson?.choices.orEmpty().associateBy { it.value }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rankedList.forEachIndexed { i, itemVal ->
                                val opt = choiceMap[itemVal]
                                val label = if (opt != null) pickText(uiState.lang, opt.en, opt.fr, opt.darija) else itemVal
                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("${i + 1}. $label", modifier = Modifier.weight(1f))
                                        Row {
                                            IconButton(
                                                onClick = {
                                                    if (i > 0) rankedList = rankedList.toMutableList().apply { add(i - 1, removeAt(i)) }
                                                },
                                                enabled = i > 0
                                            ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up") }
                                            IconButton(
                                                onClick = {
                                                    if (i < rankedList.lastIndex) rankedList = rankedList.toMutableList().apply { add(i + 1, removeAt(i)) }
                                                },
                                                enabled = i < rankedList.lastIndex
                                            ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "rating_scale" -> {
                        Text("Score: ${numVal.roundToInt()} / 10", style = MaterialTheme.typography.titleMedium)
                        Slider(value = numVal, onValueChange = { numVal = it }, valueRange = 1f..10f, steps = 8)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(q.optionsJson?.minLabel?.en ?: "1", style = MaterialTheme.typography.labelSmall)
                            Text(q.optionsJson?.maxLabel?.en ?: "10", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    "open_ended", "fill_blank" -> {
                        q.optionsJson?.blankPrefix?.let {
                            Text(pickText(uiState.lang, it.en, it.fr, it.darija), style = MaterialTheme.typography.bodySmall)
                        }
                        OutlinedTextField(
                            value = textVal,
                            onValueChange = { textVal = it },
                            label = { Text("Your thoughtful answer") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        q.optionsJson?.blankSuffix?.let {
                            Text(pickText(uiState.lang, it.en, it.fr, it.darija), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (needsPrediction) {
                    Spacer(Modifier.height(12.dp))
                    Text("Predict what ${uiState.partner.displayName} will pick:", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        q.optionsJson?.choices.orEmpty().forEach { opt ->
                            FilterChip(
                                selected = predictionVal == opt.value,
                                onClick = { predictionVal = opt.value },
                                label = { Text(pickText(uiState.lang, opt.en, opt.fr, opt.darija)) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (q.allowSkip) {
                    OutlinedButton(
                        onClick = {
                            viewModel.repo.saveQuizAnswer(viewer, q, AnswerPayload(), isSkipped = true)
                            if (index < questions.lastIndex) index++
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text(copy.skipQuestion) }
                }
                Button(
                    onClick = {
                        val payload = when (q.format) {
                            "multi_select" -> AnswerPayload(listValue = multiSet.toList())
                            "ranking" -> AnswerPayload(listValue = rankedList)
                            "rating_scale" -> AnswerPayload(numberValue = numVal.roundToInt())
                            "open_ended", "fill_blank" -> AnswerPayload(textValue = textVal.trim())
                            else -> AnswerPayload(singleValue = singleVal)
                        }
                        val pred = if (needsPrediction && predictionVal.isNotBlank()) AnswerPayload(singleValue = predictionVal) else null
                        viewModel.repo.saveQuizAnswer(viewer, q, payload, pred, isSkipped = false)
                        if (index < questions.lastIndex) index++
                    },
                    enabled = when (q.format) {
                        "multi_select" -> multiSet.isNotEmpty()
                        "ranking", "rating_scale" -> true
                        "open_ended", "fill_blank" -> textVal.isNotBlank()
                        else -> singleVal.isNotBlank()
                    },
                    modifier = Modifier.weight(1.4f).testTag("quiz_save_continue_btn")
                ) {
                    Text(if (index == questions.lastIndex) copy.finishChapter else copy.saveAnswer)
                }
            }
        }
    }
}

@Composable
private fun SealedWaitingView(
    viewer: PartnerUsername,
    partner: PartnerUsername,
    heading: String,
    desc: String,
    backLabel: String,
    onSwitchToPartner: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Filled.HourglassTop, contentDescription = null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(heading, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onSwitchToPartner, modifier = Modifier.fillMaxWidth().testTag("switch_to_partner_quiz_btn")) {
            Text("Pass Phone / Switch to ${partner.displayName}")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text(backLabel) }
    }
}

@Composable
private fun ChapterComparisonView(
    chapterNumber: Int,
    questions: List<QuestionSeed>,
    uiState: UniverseUiState,
    onBack: () -> Unit
) {
    val report = remember(chapterNumber, uiState.raw.quizAnswers, uiState.raw.quizPredictions) {
        ScoringEngine.computeChapterReport(chapterNumber, questions, uiState.raw.quizAnswers, uiState.raw.quizPredictions)
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Text("Chapter $chapterNumber Unlocked!", style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Text("Similarity: ${report.similarityPercentage}% • Matches: ${report.matchingCount} • Complementary: ${report.differentCount}", fontWeight = FontWeight.Bold)
                report.overallPredictionAccuracy?.let {
                    Text("Prediction Accuracy: $it%", style = MaterialTheme.typography.bodyMedium)
                }
                report.complementaryTraits.forEach { t -> Text("• $t", style = MaterialTheme.typography.bodySmall) }
            }
        }
        items(report.allItems, key = { it.question.stableId }) { item ->
            WarmElevatedCard {
                Text(pickText(uiState.lang, item.question.promptEn, item.question.promptFr, item.question.promptDarija), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                Text("Idriss: ${formatPayload(item.idrissAnswer, item.idrissSkipped)}", style = MaterialTheme.typography.bodySmall)
                Text("Imane: ${formatPayload(item.imaneAnswer, item.imaneSkipped)}", style = MaterialTheme.typography.bodySmall)
                item.similarityScore?.let {
                    Spacer(Modifier.height(4.dp))
                    PillBadge(text = "Alignment $it%")
                }
            }
        }
        item {
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back to Chapters") }
        }
    }
}

private fun formatPayload(p: AnswerPayload?, skipped: Boolean): String {
    if (skipped) return "Skipped"
    if (p == null) return "—"
    return p.singleValue ?: p.numberValue?.toString() ?: p.textValue ?: p.listValue?.joinToString(", ") ?: "—"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinalReportScreen(uiState: UniverseUiState, onBack: () -> Unit) {
    val allQuestions = remember(uiState.questionsByChapter) { uiState.questionsByChapter.values.flatten() }
    val report = remember(allQuestions, uiState.raw.quizAnswers, uiState.raw.quizPredictions) {
        ScoringEngine.computeFinalReport(allQuestions, uiState.raw.quizAnswers, uiState.raw.quizPredictions)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("50-Chapter Final Report") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                WarmElevatedCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Text("Overall Quiz Alignment: ${report.overallSimilarityScore}%", style = MaterialTheme.typography.headlineMedium)
                    Text("Idriss knows Imane: ${report.howWellIdrissKnowsImane}% • Imane knows Idriss: ${report.howWellImaneKnowsIdriss}%")
                    Spacer(Modifier.height(6.dp))
                    Text(report.disclaimer, style = MaterialTheme.typography.bodySmall)
                }
            }
            item { SectionHeader("8 Personality Dimensions") }
            items(report.dimensions, key = { it.dimension }) { d ->
                WarmElevatedCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(d.label, style = MaterialTheme.typography.titleSmall)
                        Text("${d.score}% (${d.answeredCount} Qs)", style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { (d.score / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}
