/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.di

import me.sirql.app.di.TestCoroutineDispatchersModule.standardTestDispatcher
import me.sirql.app.di.qualifier.DefaultDispatcher
import me.sirql.app.di.qualifier.IoDispatcher
import me.sirql.app.di.qualifier.MainDispatcher
import me.sirql.app.di.qualifier.SyncDispatcher
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.setMain

/**
 * Provides test dispatchers to be injected instead of the normal ones.
 *
 * The [standardTestDispatcher] is set as main dispatcher in [at.bitfire.davdroid.HiltTestRunner],
 * so that tests can just use [kotlinx.coroutines.test.runTest] without providing [standardTestDispatcher].
 */
@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [CoroutineDispatchersModule::class]
)
object TestCoroutineDispatchersModule {

    private val standardTestDispatcher = StandardTestDispatcher()

    @Provides
    @DefaultDispatcher
    fun defaultDispatcher(): CoroutineDispatcher = standardTestDispatcher

    @Provides
    @IoDispatcher
    fun ioDispatcher(): CoroutineDispatcher = standardTestDispatcher

    @Provides
    @MainDispatcher
    fun mainDispatcher(): CoroutineDispatcher = standardTestDispatcher

    @Provides
    @SyncDispatcher
    fun syncDispatcher(): CoroutineDispatcher = standardTestDispatcher

   /**
     * Sets the [standardTestDispatcher] as [Dispatchers.Main] so that test dispatchers
     * created in the future use the same scheduler. See [StandardTestDispatcher] docs
     * for more information.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun initMainDispatcher() {
        Dispatchers.setMain(standardTestDispatcher)
    }

}