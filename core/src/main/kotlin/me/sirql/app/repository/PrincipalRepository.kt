/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.repository

import me.sirql.app.db.AppDatabase
import me.sirql.app.db.Principal
import javax.inject.Inject

class PrincipalRepository @Inject constructor(
    db: AppDatabase
) {

    private val dao = db.principalDao()

    fun getBlocking(id: Long): Principal = dao.get(id)

}