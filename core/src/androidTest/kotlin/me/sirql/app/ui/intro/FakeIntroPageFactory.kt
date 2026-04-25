/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.ui.intro

import javax.inject.Inject

class FakeIntroPageFactory @Inject constructor(): IntroPageFactory {

    override val introPages: Array<IntroPage>
        get() = throw NotImplementedError()

}