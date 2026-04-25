/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.di.qualifier

import javax.inject.Qualifier

@Retention(AnnotationRetention.RUNTIME)
@Qualifier
annotation class LightColorScheme

@Retention(AnnotationRetention.RUNTIME)
@Qualifier
annotation class DarkColorScheme
