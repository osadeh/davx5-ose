/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.webdav.operation

import android.content.Context
import at.bitfire.dav4jvm.ktor.DavResource
import at.bitfire.dav4jvm.ktor.exception.HttpException
import me.sirql.app.db.AppDatabase
import me.sirql.app.di.qualifier.IoDispatcher
import me.sirql.app.webdav.DavHttpClientBuilder
import me.sirql.app.webdav.DocumentProviderUtils
import me.sirql.app.webdav.throwForDocumentProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import io.ktor.http.URLBuilder
import io.ktor.http.appendPathSegments
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import java.io.FileNotFoundException
import java.util.logging.Logger
import javax.inject.Inject

class MoveDocumentOperation @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val httpClientBuilder: DavHttpClientBuilder,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val logger: Logger
) {

    private val documentDao = db.webDavDocumentDao()

    operator fun invoke(sourceDocumentId: String, sourceParentDocumentId: String, targetParentDocumentId: String): String = runBlocking(ioDispatcher) {
        logger.fine("WebDAV moveDocument $sourceDocumentId $sourceParentDocumentId $targetParentDocumentId")
        val doc = documentDao.get(sourceDocumentId.toLong()) ?: throw FileNotFoundException()
        val dstParent = documentDao.get(targetParentDocumentId.toLong()) ?: throw FileNotFoundException()

        if (doc.mountId != dstParent.mountId)
            throw UnsupportedOperationException("Can't MOVE between WebDAV servers")

        httpClientBuilder
            .buildKtor(doc.mountId)
            .use { httpClient ->
                val newLocation = URLBuilder(dstParent.toKtorUrl(db))
                    .appendPathSegments(doc.name)
                    .build()

                val dav = DavResource(httpClient, doc.toKtorUrl(db))
                try {
                    dav.move(newLocation, false) {
                        // successfully moved
                    }

                    documentDao.update(doc.copy(parentId = dstParent.id))

                    DocumentProviderUtils.notifyFolderChanged(context, sourceParentDocumentId)
                    DocumentProviderUtils.notifyFolderChanged(context, targetParentDocumentId)
                } catch (e: HttpException) {
                    e.throwForDocumentProvider(context)
                }
            }

        doc.id.toString()
    }

}