/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.resource

import at.bitfire.vcard4android.Contact

interface LocalAddress: LocalResource {

    fun update(data: Contact, fileName: String?, eTag: String?, scheduleTag: String?, flags: Int)

}