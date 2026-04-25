/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.webdav.operation

import android.content.Context
import at.bitfire.dav4jvm.okhttp.DavResource
import at.bitfire.dav4jvm.okhttp.exception.HttpException
import me.sirql.app.db.AppDatabase
import me.sirql.app.di.qualifier.IoDispatcher
import me.sirql.app.webdav.DavHttpClientBuilder
import me.sirql.app.webdav.DocumentProviderUtils
import me.sirql.app.webdav.throwForDocumentProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.runInterruptible
import java.io.FileNotFoundException
import java.util.logging.Logger
import javax.inject.Inject

class DeleteDocumentOperation @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val httpClientBuilder: DavHttpClientBuilder,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val logger: Logger
) {

    private val documentDao = db.webDavDocumentDao()

    operator fun invoke(documentId: String) = runBlocking {
        logger.fine("WebDAV removeDocument $documentId")
        val doc = documentDao.get(documentId.toLong()) ?: throw FileNotFoundException()

        val client = httpClientBuilder.build(doc.mountId)
        val dav = DavResource(client, doc.toHttpUrl(db))
        try {
            runInterruptible(ioDispatcher) {
                dav.delete {
                    // successfully deleted
                }
            }
            logger.fine("Successfully removed")
            documentDao.delete(doc)

            DocumentProviderUtils.notifyFolderChanged(context, doc.parentId)
        } catch (e: HttpException) {
            e.throwForDocumentProvider(context)
        }
    }

}