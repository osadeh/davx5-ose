/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package com.davx5.ose.ui.intro

import me.sirql.app.ui.intro.BackupsPage
import me.sirql.app.ui.intro.BatteryOptimizationsPage
import me.sirql.app.ui.intro.IntroPageFactory
import me.sirql.app.ui.intro.PermissionsIntroPage
import me.sirql.app.ui.intro.WelcomePage
import javax.inject.Inject

class OseIntroPageFactory @Inject constructor(
    backupsPage: BackupsPage,
    batteryOptimizationsPage: BatteryOptimizationsPage,
    permissionsIntroPage: PermissionsIntroPage,
) : IntroPageFactory {

    override val introPages = arrayOf(
        WelcomePage(),
        permissionsIntroPage,
        batteryOptimizationsPage,
        backupsPage,
    )

}