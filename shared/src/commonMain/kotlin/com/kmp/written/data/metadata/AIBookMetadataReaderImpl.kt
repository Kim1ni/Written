package com.kmp.written.data.metadata

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.config.AIAgentConfig
import ai.koog.agents.core.dsl.builder.node
import ai.koog.agents.core.dsl.builder.strategy
import ai.koog.agents.core.dsl.extension.nodeExecuteTools
import ai.koog.agents.core.dsl.extension.nodeLLMRequest
import ai.koog.agents.core.dsl.extension.nodeLLMSendToolResults
import ai.koog.agents.core.dsl.extension.onTextMessage
import ai.koog.agents.core.dsl.extension.onToolCalls
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.executor.model.StructureFixingParser
import ai.koog.prompt.llm.LLModel
import co.touchlab.kermit.Logger
import com.kmp.written.domain.metadata.BookMetadata
import com.kmp.written.domain.metadata.BookMetadataReader
import com.kmp.written.domain.models.BookInfoId
import com.kmp.written.domain.models.ChapterInfo
import com.kmp.written.domain.repositories.AuthorRepository
import com.kmp.written.domain.repositories.TagRepository
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.absolutePath
import io.github.vinceglb.filekit.extension
import io.github.vinceglb.filekit.name

class AIBookMetadataReaderImpl(
    private val llmModel: LLModel,
    private val promptExecutor: PromptExecutor,
    private val authorRepository: AuthorRepository,
    private val tagRepository: TagRepository
) : BookMetadataReader {


    private val logger = Logger.withTag("BookMetadataReaderImpl")

    override suspend fun getBookMetadata(
        bookId: BookInfoId,
        file: PlatformFile
    ): BookMetadata {
        logger.i { "Extracting metadata for bookId: ${bookId.value}, file: ${file.name}" }
        val toolRegistry = ToolRegistry {
            tools(
                BookMetadataToolset(
                    file = file,
                    authorRepository = authorRepository,
                    tagRepository = tagRepository
                )
            )
        }

        val agentStrategy = strategy<String, BookMetadata>("book-metadata") {
            val callLLM by nodeLLMRequest()
            val executeTools by nodeExecuteTools()
            val sendToolResults by nodeLLMSendToolResults()

            val extract by node<String, BookMetadata> { _ ->
                llm.writeSession {
                    requestLLMStructured<BookMetadata>(
                        fixingParser = StructureFixingParser(model = llmModel, retries = 2)
                    ).getOrThrow().data
                }
            }

            edge(nodeStart forwardTo callLLM)
            edge(callLLM forwardTo executeTools onToolCalls { true })
            edge(callLLM forwardTo extract onTextMessage { true })
            edge(executeTools forwardTo sendToolResults)
            edge(sendToolResults forwardTo executeTools onToolCalls { true })
            edge(sendToolResults forwardTo extract onTextMessage { true })
            edge(extract forwardTo nodeFinish)
        }

        val agentConfig = AIAgentConfig(
            prompt = prompt("book-metadata-prompt") {
                system(BOOK_METADATA_SYSTEM_PROMPT)
            },
            model = llmModel,
            maxAgentIterations = 20
        )

        val runner = AIAgent(
            promptExecutor = promptExecutor,
            toolRegistry = toolRegistry,
            strategy = agentStrategy,
            agentConfig = agentConfig
        )

        val userPrompt = """
            Extract the metadata for this book.
            File name: ${file.name}
            File path: ${file.absolutePath()}
            File extension: ${file.extension}
        """.trimIndent()
        val result = runner.run(userPrompt)
        logger.i { "Successfully extracted metadata for '${result.title}' with ${result.authors.size} authors and ${result.tags.size} tags." }
        return result
    }

    override suspend fun getBookChapters(
        bookId: BookInfoId,
        file: PlatformFile
    ): List<ChapterInfo> {
        logger.i { "Extracting chapters for bookId: ${bookId.value}, file: ${file.name}" }
        val toolRegistry = ToolRegistry {
            tools(
                BookMetadataToolset(
                    file = file,
                    authorRepository = authorRepository,
                    tagRepository = tagRepository
                )
            )
        }

        val agentConfig = AIAgentConfig(
            prompt = prompt("chapters-prompt") {
                system(BOOK_CHAPTERS_SYSTEM_PROMPT)
            },
            model = llmModel,
            maxAgentIterations = 20
        )

        val agentStrategy = strategy<String, List<ChapterInfo>>("chapters") {
            val callLLM by nodeLLMRequest()
            val executeTools by nodeExecuteTools()
            val sendToolResults by nodeLLMSendToolResults()

            val extract by node<String, List<ChapterInfo>> { _ ->
                llm.writeSession {
                    requestLLMStructured<List<ChapterInfo>>(
                        fixingParser = StructureFixingParser(model = llmModel, retries = 2)
                    ).getOrThrow().data
                }
            }

            edge(nodeStart forwardTo callLLM)
            edge(callLLM forwardTo executeTools onToolCalls { true })
            edge(callLLM forwardTo extract onTextMessage { true })
            edge(executeTools forwardTo sendToolResults)
            edge(sendToolResults forwardTo executeTools onToolCalls { true })
            edge(sendToolResults forwardTo extract onTextMessage { true })
            edge(extract forwardTo nodeFinish)
        }

        val runner = AIAgent(
            promptExecutor = promptExecutor,
            toolRegistry = toolRegistry,
            strategy = agentStrategy,
            agentConfig = agentConfig
        )

        val userPrompt = """
            Extract the chapters of this book.
            Book id: ${bookId.value}
            File name: ${file.name}
        """.trimIndent()

        val chapters = runner.run(userPrompt)
        logger.i { "Successfully extracted ${chapters.size} chapters for bookId: ${bookId.value}" }
        return chapters
    }
}