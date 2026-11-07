package com.kmp.written.di

import ai.koog.http.client.KoogHttpClient
import ai.koog.http.client.ktor.KtorKoogHttpClient
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.clients.google.GoogleLLMClient
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import org.koin.dsl.module

const val apiKey = ""

val aiModule = module {
    single<KoogHttpClient.Factory> { KtorKoogHttpClient.Factory() }
    single<LLMClient> { GoogleLLMClient(apiKey = apiKey, httpClientFactory = get()) }
    single<LLModel> { GoogleModels.Gemini3_1Pro_Preview }
    single<PromptExecutor> { MultiLLMPromptExecutor(get<LLMClient>()) }
}