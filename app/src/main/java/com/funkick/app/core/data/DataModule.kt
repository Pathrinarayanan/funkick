package com.funkick.app.core.data

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun repository(): FunKickRepository = MockFunKickRepository(CoroutineScope(SupervisorJob() + Dispatchers.Default))

    @Provides
    @Singleton
    fun settings(@ApplicationContext context: Context) = SettingsStore(context)
}
