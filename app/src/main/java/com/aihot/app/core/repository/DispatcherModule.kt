package com.aihot.app.core.repository

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * 标记 Repository 层 IO 调度器的 Hilt qualifier。
 *
 * Repository 会同时访问网络、Room 与 DataStore，统一注入调度器能让单元测试替换为测试调度器。
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/**
 * 协程调度器注入模块。
 *
 * 当前只提供 IO dispatcher；以后若需要 Main/Default，再按真实使用点补充。
 */
@Module
@InstallIn(SingletonComponent::class)
object DispatcherModule {
    /** 提供默认 IO 调度器。 */
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}
