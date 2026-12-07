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
import com.kmp.written.data.metadata.renderCoverPng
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
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.createDirectories
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.filesDir
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.resolve
import io.github.vinceglb.filekit.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

/**
 * [BookMetadataReader] whose brain is a single, unbounded Koog agent: the audiobook curator.
 *
 * Division of labour:
 *  - the agent decides: title, authors, tags, language, where chapters start, where real content ends;
 *  - this class measures and builds: page count, format, path, cover, ids, chapter end pages, chapter text.
 *
 * The agent runs once per book. `getBookMetadata` and `getBookChapters` are separate calls on the interface,
 * so the result of the run is held in a one-slot cache keyed by file path, exactly like the manual reader keeps
 * its document. `getBookChapters` is the last call of an import and releases the slot.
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

    private class Slot(val path: String, val session: DocumentSession, val curation: Curation)

    private val slotLock = Mutex()
    private var slot: Slot? = null

    // ───────────────────────────── BookMetadataReader ─────────────────────────────

    override suspend fun getBookMetadata(bookId: BookInfoId, file: PlatformFile): BookMetadata {
        val (session, curation) = curate(file).let { it.session to it.curation }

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

        val metadata = BookMetadata(
            title = title,
            authors = authors,
            tags = tags,
            format = session.format,
            pageCount = session.pageCount,
            language = normalizeLanguage(curation.language, session.embeddedLanguage),
            coverPath = saveCover(bookId, session) ?: "",
            filePath = file.absolutePath(),
        )
        logger.i { "getBookMetadata -> $metadata" }
        return metadata
    }

    override suspend fun getBookChapters(bookId: BookInfoId, file: PlatformFile): List<ChapterInfo> {
        val current = curate(file)
        try {
            return buildChapters(bookId, current)
        } finally {
            release(current)
        }
    }

    // ───────────────────────────── the agent run ─────────────────────────────

    private suspend fun curate(file: PlatformFile): Slot = slotLock.withLock {
        val path = file.absolutePath()
        slot?.takeIf { it.path == path }?.let { return it }

        slot?.session?.close()
        slot = null

        val session = DocumentSession.open(file)
        try {
            if (session.pageCount == 0) error("The document has no pages.")
            val curation = runCurator(session)
            Slot(path, session, curation).also { slot = it }
        } catch (t: Throwable) {
            session.close()
            throw t
        }
    }

    private suspend fun release(finished: Slot) = slotLock.withLock {
        finished.session.close()
        if (slot === finished) slot = null
    }

    private suspend fun runCurator(session: DocumentSession): Curation {
        val knownAuthors = authorRepository.authors().first().size
        val knownTags = tagRepository.tags().first().size

        // One subgraph, one finish tool. subgraphWithTask forces the model to keep calling tools
        // (tool choice = required) until it calls `finalize_task_result` with a valid Curation. A malformed
        // Curation is rejected back to the model, which then repairs it. There is no step limit of our own.
        val strategy = strategy<String, Curation>("audiobook-curator") {
            val curate by subgraphWithTask<String, Curation>(
                toolSelectionStrategy = ToolSelectionStrategy.ALL,
                parallelTools = true, // safe: every touch of the document is serialized inside DocumentSession
                assistantResponseRepeatMax = 5, // tolerated chatty replies before giving up
            ) { task -> task }

            edge(nodeStart forwardTo curate)
            edge(curate forwardTo nodeFinish)
        }

        val agent = AIAgent(
            promptExecutor = promptExecutor,
            agentConfig = AIAgentConfig(
                prompt = prompt("audiobook-curator") { system(CURATOR_SYSTEM_PROMPT) },
                model = llmModel,
                maxAgentIterations = Int.MAX_VALUE, // unbounded; the wall-clock timeout below is the circuit breaker
            ),
            strategy = strategy,
            toolRegistry = curatorToolRegistry(session, authorRepository, tagRepository),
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

        logger.i { "Curator starts: ${session.fileName} (${session.format}, ${session.pageCount} pages)" }
        _progress.emit(CuratorMetadataExtractionProgress.StartingUp)
        // withTimeoutOrNull (not withTimeout): a TimeoutCancellationException is a CancellationException and
        // would look like the caller was cancelled.
        val curation = withTimeoutOrNull(timeout) {
            agent.run(curatorTaskPrompt(session, knownAuthors, knownTags))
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

    private suspend fun buildChapters(bookId: BookInfoId, current: Slot): List<ChapterInfo> {
        val session = current.session
        val curation = current.curation
        val lastPage = session.pageCount - 1

        // Sanitise the agent's verdict. Stable sort: two headings on one page keep the order the agent gave them.
        val entries = curation.chapters
            .map { it.copy(title = it.title.trim(), depth = it.depth.coerceIn(0, 2), startPage = it.startPage.coerceIn(0, lastPage)) }
            .filter { it.title.isNotEmpty() }
            .sortedBy { it.startPage }
            .let { sorted -> sorted.filterIndexed { i, c -> i == 0 || c != sorted[i - 1] } }

        if (entries.isEmpty()) {
            logger.w { "Curator returned no chapters; creating a single whole-book chapter." }
            val text = session.textOfRange(0, lastPage)
            return listOf(
                newChapter(
                    bookId, index = 0, depth = 0, title = curation.title.trim().ifBlank { session.fileName.substringBeforeLast('.') },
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
            // Chapters never overlap, so no text is read twice. A heading that shares its page with the next one
            // (a Part title above Chapter 1) is a pure container: it keeps its place in the list but has no text.
            val content = if (sharesStartWithNext) "" else session.textOfRange(entry.startPage, end)
            newChapter(bookId, i, entry.depth, entry.title, entry.startPage, end, content, summary = entry.summary)
        }.also { logger.i { "getBookChapters -> ${it.size} chapters" } }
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

    private suspend fun saveCover(bookId: BookInfoId, session: DocumentSession): String? = try {
        val png = renderCoverPng(session.document)
        if (png == null || png.isEmpty()) {
            null
        } else {
            val dir = FileKit.filesDir.resolve("covers")
            if (!dir.exists()) dir.createDirectories()
            val target = dir.resolve("cover_image_${bookId.value}.png")
            target.write(png)
            target.absolutePath()
        }
    } catch (t: Throwable) {
        logger.e(t) { "Cover extraction failed for ${bookId.value}" }
        null
    }

    // ───────────────────────────── small deterministic helpers ─────────────────────────────

    /** Backstop for the agent: reuse the stored spelling when only case, spacing or punctuation differ. */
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