package com.kmp.written.di

import ai.koog.http.client.KoogHttpClient
import ai.koog.http.client.ktor.KtorKoogHttpClient
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.clients.google.GoogleLLMClient
import ai.koog.prompt.executor.clients.google.GoogleModels
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import com.kmp.written.BuildKonfig
import org.koin.dsl.module

val apiKey = BuildKonfig.GEMINI_API_KEY

val aiModule = module {
    single<KoogHttpClient.Factory> { KtorKoogHttpClient.Factory() }
    single<LLMClient> { GoogleLLMClient(apiKey = apiKey, httpClientFactory = get()) }
    single<LLModel> { GoogleModels.Gemini3_1Pro_Preview }
    single<PromptExecutor> { MultiLLMPromptExecutor(get<LLMClient>()) }
}