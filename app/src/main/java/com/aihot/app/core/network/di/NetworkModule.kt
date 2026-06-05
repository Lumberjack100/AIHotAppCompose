package com.aihot.app.core.network.di

import com.aihot.app.BuildConfig
import com.aihot.app.core.network.AiHotApi
import com.aihot.app.core.network.KtorAiHotApi
import com.aihot.app.core.network.createAiHotHttpClient
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import javax.inject.Singleton

/**
 * 共享网络层的 Hilt 提供者。
 *
 * Ktor Logging 仅在 Debug 包安装：release 包不应记录用户浏览过程中的请求 URL、
 * 请求头与内容，避免隐私泄露。
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    /** 提供单例 [HttpClient]，日志开关跟随构建类型（仅 Debug 开启）。 */
    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient =
        createAiHotHttpClient(enableLogging = BuildConfig.DEBUG)

    /** 把 [AiHotApi] 绑定到 Ktor 实现，供 Repository 注入。 */
    @Provides
    @Singleton
    fun provideAiHotApi(client: HttpClient): AiHotApi =
        KtorAiHotApi(client)
}
