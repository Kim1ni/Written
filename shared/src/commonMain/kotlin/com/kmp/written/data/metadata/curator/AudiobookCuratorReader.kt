package com.kmp.written.data.metadata.curator

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.core.agent.entity.ToolSelectionStrategy
import ai.koog.agents.core.dsl.builder.strategy
import ai.koog.agents.ext.agent.subgraphWithTask
import ai.koog.agents.features.eventHandler.feature.handleEvents
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.MessagePart
import ai.koog.prompt.streaming.StreamFrame
import co.touchlab.kermit.Logger
import com.kmp.written.data.metadata.exp.DocumentState
import com.kmp.written.data.metadata.exp.SourceState
import com.kmp.written.domain.metadata.BookMetadata
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.metadata.CuratorMetadataExtractionProgress
import com.kmp.written.domain.metadata.MetadataExtractionProgress
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.models.ChapterInfoId
import com.kmp.written.domain.player.pipeline.estimateTextDuration
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.TagRepository
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * [BookMetadataReader] whose brain is a single, unbounded Koog agent: the audiobook curator.
 *
 * Division of labour:
 *  - the agent decides: title, authors, tags, language, where chapters start, where real content ends;
 *  - this class measures and builds: page count, format, path, cover, ids, chapter end pages, chapter text.
 */
class AudiobookCuratorReader(
    private val llmModel: LLModel,
    private val promptExecutor: PromptExecutor,
    private val authorRepository: AuthorRepository,
    private val tagRepository: TagRepository,
    /** Steps are unbounded; wall-clock time is not. A hung import must end. */
    private val timeout: Duration = 5.minutes, // Maximum reached for most docs I've tested
) : BookMetadataReader {

    private val logger = Logger.withTag("AudiobookCuratorReader")

    private val _progress = MutableSharedFlow<MetadataExtractionProgress>(extraBufferCapacity = 64)
    override val progress: Flow<MetadataExtractionProgress> = _progress.asSharedFlow()

    // ───────────────────────────── BookMetadataReader ─────────────────────────────

    override suspend fun readBook(bookId: BookInfoId, file: PlatformFile): Pair<BookMetadata, List<ChapterInfo>> {
        val source = DocumentState.open(file, bookId)
        try {
            if (source.pageCount == 0) error("The document has no pages.")
            val curation = runCurator(source)

            val storedAuthors = authorRepository.authors().first().map { it.name }
            val storedTags = tagRepository.tags().first().map { it.name }

            val title = curation.title.trim().ifBlank { file.name.substringBeforeLast('.') }
            val authors = curation.authors
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { canonical(it, storedAuthors) }
                .distinctBy { key(it) }
            val tags = curation.tags
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { canonical(it, storedTags) }
                .distinctBy { key(it) }
                .take(MAX_TAGS)

            val coverPath = source.cover() ?: ""

            val metadata = BookMetadata(
                title = title,
                authors = authors,
                tags = tags,
                format = source.format,
                pageCount = source.pageCount,
                language = normalizeLanguage(curation.language, source.language),
                coverPath = coverPath,
                filePath = file.absolutePath(),
            )
            logger.i { "readBook metadata -> $metadata" }

            val chapters = buildChapters(bookId, source, curation)
            return metadata to chapters
        } finally {
            source.close()
        }
    }

    // ───────────────────────────── the agent run ─────────────────────────────

    private suspend fun runCurator(source: SourceState): Curation {
        val knownAuthors = authorRepository.authors().first().size
        val knownTags = tagRepository.tags().first().size

        val strategy = strategy<String, Curation>("audiobook-curator") {
            val curate by subgraphWithTask<String, Curation>(
                toolSelectionStrategy = ToolSelectionStrategy.ALL,
                parallelTools = true,
                assistantResponseRepeatMax = 5,
            ) { task -> task }

            edge(nodeStart forwardTo curate)
            edge(curate forwardTo nodeFinish)
        }

        val agent = AIAgent(
            promptExecutor = promptExecutor,
            agentConfig = AIAgentConfig(
                prompt = prompt("audiobook-curator") { system(CURATOR_SYSTEM_PROMPT) },
                model = llmModel,
                maxAgentIterations = Int.MAX_VALUE,
            ),
            strategy = strategy,
            toolRegistry = curatorToolRegistry(source, authorRepository, tagRepository),
        ) {
            handleEvents {
                var step = 0
                val currentReasoning = StringBuilder()

                onNodeExecutionStarting { ctx ->
                    step++
                    logger.d { "[Step $step] Node -> ${ctx.node.name}" }
                }
                onLLMCallStarting { ctx ->
                    logger.i { "[Step $step] LLM call -> model=${ctx.model.id}, messages=${ctx.prompt.messages.size}, tools=${ctx.tools.size}" }
                }
                onLLMCallCompleted { ctx ->
                    logger.i { "[Step $step] LLM response -> ${ctx.response}" }
                    val assistant = ctx.response
                    if (assistant != null) {
                        val reasoningSummary = assistant.parts
                            .filterIsInstance<MessagePart.Reasoning>()
                            .flatMap { it.summary ?: it.content }
                            .joinToString(" ")
                            .trim()
                            .takeIf { it.isNotBlank() }

                        val assistantText = assistant.parts
                            .filterIsInstance<MessagePart.Text>()
                            .joinToString(" ") { it.text }
                            .trim()
                            .takeIf { it.isNotBlank() }

                        val thoughtText = reasoningSummary ?: assistantText ?: currentReasoning.toString().takeIf { it.isNotBlank() }
                        if (!thoughtText.isNullOrBlank()) {
                            _progress.tryEmit(CuratorMetadataExtractionProgress.Reasoning(thoughtText))
                        }
                    }
                }
                onLLMStreamingFrameReceived { ctx ->
                    when (val f = ctx.streamFrame) {
                        is StreamFrame.ReasoningDelta ->
                            _progress.tryEmit(CuratorMetadataExtractionProgress.Reasoning(f.summary ?: f.text ?: return@onLLMStreamingFrameReceived))
                        else -> {}
                    }
                }
                onToolCallStarting { ctx ->
                    logger.i { "[Step $step] Tool call -> ${ctx.toolName}(${ctx.toolArgs})" }
                    _progress.tryEmit(CuratorMetadataExtractionProgress.Reasoning("Inspecting document with tool: ${ctx.toolName}..."))
                }
                onToolCallCompleted { ctx ->
                    logger.d { "[Step $step] Tool result -> ${ctx.toolName}: ${ctx.toolResult.toString().take(200)}" }
                }
                onToolCallFailed { ctx ->
                    logger.w { "[Step $step] Tool failed -> ${ctx.toolName}: ${ctx.message}" }
                }
                onAgentCompleted { ctx ->
                    logger.i { "[Done in $step steps] Agent completed -> ${ctx.result}" }
                    _progress.tryEmit(CuratorMetadataExtractionProgress.Completed)
                }
                onAgentExecutionFailed { ctx ->
                    logger.e(ctx.error) { "[Failed at step $step] Agent error" }
                }
            }
        }

        val fileName = source.id.substringAfterLast('/')
        logger.i { "Curator starts: $fileName (${source.pageCount} pages)" }
        _progress.emit(CuratorMetadataExtractionProgress.StartingUp)

        val curation = withTimeoutOrNull(timeout) {
            agent.run(curatorTaskPrompt(source, knownAuthors, knownTags))
        } ?: error("The curator did not finish within $timeout.")

        logger.i {
            "Curator done: '${curation.title}', ${curation.authors.size} authors, ${curation.tags.size} tags, " +
                    "${curation.chapters.size} chapters, lastContentPage=${curation.lastContentPage}\n" +
                    "Curator notes: ${curation.notes}"
        }
        _progress.emit(CuratorMetadataExtractionProgress.Completed)
        return curation
    }

    // ───────────────────────────── building facts from judgement ─────────────────────────────

    private suspend fun buildChapters(bookId: BookInfoId, source: SourceState, curation: Curation): List<ChapterInfo> {
        val lastPage = source.pageCount - 1
        val fileName = source.id.substringAfterLast('/')

        val entries = curation.chapters
            .map { it.copy(title = it.title.trim(), depth = it.depth.coerceIn(0, 2), startPage = it.startPage.coerceIn(0, lastPage)) }
            .filter { it.title.isNotEmpty() }
            .sortedBy { it.startPage }
            .let { sorted -> sorted.filterIndexed { i, c -> i == 0 || c != sorted[i - 1] } }

        if (entries.isEmpty()) {
            logger.w { "Curator returned no chapters; creating a single whole-book chapter." }
            val text = source.read(0, lastPage)
            return listOf(
                newChapter(
                    bookId, index = 0, depth = 0, title = curation.title.trim().ifBlank { fileName.substringBeforeLast('.') },
                    start = 0, end = lastPage, content = text, summary = text.take(3000),
                )
            )
        }

        val lastContent = curation.lastContentPage.coerceIn(entries.last().startPage, lastPage)

        return entries.mapIndexed { i, entry ->
            val next = entries.getOrNull(i + 1)
            val sharesStartWithNext = next != null && next.startPage == entry.startPage
            val end = when {
                next == null -> lastContent
                next.startPage > entry.startPage -> next.startPage - 1
                else -> entry.startPage
            }
            val content = if (sharesStartWithNext) "" else source.read(entry.startPage, end)
            newChapter(bookId, i, entry.depth, entry.title, entry.startPage, end, content, summary = entry.summary)
        }.also { logger.i { "buildChapters -> ${it.size} chapters" } }
    }

    private fun newChapter(
        bookId: BookInfoId,
        index: Int,
        depth: Int,
        title: String,
        start: Int,
        end: Int,
        content: String,
        summary: String,
    ) = ChapterInfo(
        id = ChapterInfoId.generate(),
        bookInfoId = bookId,
        sourceStartPage = start,
        sourceEndPage = end,
        depth = depth,
        index = index,
        title = title,
        summary = summary,
        content = content,
        lastPlayedSentenceIndex = 0,
        playedDuration = Duration.ZERO,
        totalDuration = estimateTextDuration(content.ifBlank { summary }),
        isBookmarked = false,
    )

    // ───────────────────────────── small deterministic helpers ─────────────────────────────

    private fun canonical(name: String, stored: List<String>): String =
        stored.firstOrNull { key(it) == key(name) } ?: name

    private fun key(value: String): String = value.filter { it.isLetterOrDigit() }.lowercase()

    private fun normalizeLanguage(fromAgent: String, embedded: String?): String {
        fun String.asCode(): String? =
            trim().lowercase().substringBefore('-').substringBefore('_')
                .takeIf { it.length in 2..3 && it.all(Char::isLetter) }
        return fromAgent.asCode() ?: embedded?.asCode() ?: "en"
    }

    private companion object {
        const val MAX_TAGS = 6
    }
}