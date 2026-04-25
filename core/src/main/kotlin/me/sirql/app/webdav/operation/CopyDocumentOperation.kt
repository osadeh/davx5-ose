/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.webdav.operation

import android.content.Context
import at.bitfire.dav4jvm.ktor.DavResource
import at.bitfire.dav4jvm.ktor.exception.HttpException
import me.sirql.app.db.AppDatabase
import me.sirql.app.db.WebDavDocument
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

class CopyDocumentOperation @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
    private val httpClientBuilder: DavHttpClientBuilder,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
    private val logger: Logger
) {

    private val documentDao = db.webDavDocumentDao()

    operator fun invoke(sourceDocumentId: String, targetParentDocumentId: String): String = runBlocking(ioDispatcher) {
        logger.fine("WebDAV copyDocument $sourceDocumentId $targetParentDocumentId")
        val srcDoc = documentDao.get(sourceDocumentId.toLong()) ?: throw FileNotFoundException()
        val dstFolder = documentDao.get(targetParentDocumentId.toLong()) ?: throw FileNotFoundException()
        val name = srcDoc.name

        if (srcDoc.mountId != dstFolder.mountId)
            throw UnsupportedOperationException("Can't COPY between WebDAV servers")

        httpClientBuilder
            .buildKtor(srcDoc.mountId)
            .use { httpClient ->
                val dav = DavResource(httpClient, srcDoc.toKtorUrl(db))
                val dstUrl = URLBuilder(dstFolder.toKtorUrl(db))
                    .appendPathSegments(name)
                    .build()

                try {
                    dav.copy(dstUrl, false) {
                        // successfully copied
                    }
                } catch (e: HttpException) {
                    e.throwForDocumentProvider(context)
                }
            }

        val dstDocId = documentDao.insertOrReplace(
            WebDavDocument(
                mountId = dstFolder.mountId,
                parentId = dstFolder.id,
                name = name,
                isDirectory = srcDoc.isDirectory,
                displayName = srcDoc.displayName,
                mimeType = srcDoc.mimeType,
                size = srcDoc.size
            )
        ).toString()

        DocumentProviderUtils.notifyFolderChanged(context, targetParentDocumentId)

        /* return */ dstDocId
    }

}