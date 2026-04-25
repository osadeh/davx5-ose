/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.di

import me.sirql.app.startup.CrashHandlerSetup
import me.sirql.app.startup.StartupPlugin
import me.sirql.app.startup.TasksAppWatcher
import dagger.Binds
import dagger.BindsOptionalOf
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
interface StartupPluginsModule {

    @Binds
    @IntoSet
    fun crashHandlerSetup(impl: CrashHandlerSetup): StartupPlugin

    @Binds
    @IntoSet
    fun tasksAppWatcher(impl: TasksAppWatcher): StartupPlugin

}
