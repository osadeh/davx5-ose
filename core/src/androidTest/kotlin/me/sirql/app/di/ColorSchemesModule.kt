/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package at.bitfire.davdroid.di

import androidx.compose.material3.ColorScheme
import me.sirql.app.di.qualifier.DarkColorScheme
import me.sirql.app.di.qualifier.LightColorScheme
import me.sirql.app.ui.OseTheme
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
class ColorSchemesModule {

    @Provides
    @LightColorScheme
    fun lightColorScheme(): ColorScheme = OseTheme.lightScheme

    @Provides
    @DarkColorScheme
    fun darkColorScheme(): ColorScheme = OseTheme.darkScheme

}
