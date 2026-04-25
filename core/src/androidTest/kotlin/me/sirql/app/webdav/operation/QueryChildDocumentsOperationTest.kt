/*
 * Copyright © All Contributors. See LICENSE and AUTHORS in the root directory for details.
 */

package me.sirql.app.webdav.operation

import android.content.Context
import android.security.NetworkSecurityPolicy
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.mockk.junit4.MockKRule
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import java.util.logging.Logger
import javax.inject.Inject
import kotlin.collections.get

@HiltAndroidTest
class QueryChildDocumentsOperationTest {

    @get:Rule
    val hiltRule = HiltAndroidRule(this)

    @get:Rule
    val mockkRule = MockKRule(this)

    @Inject
    @ApplicationContext
    lateinit var context: Context

    @Inject
    lateinit var db: AppDatabase

    @Inject
    lateinit var operation: QueryChildDocumentsOperation

    @Inject
    lateinit var httpClientBuilder: HttpClientBuilder

    @Inject
    lateinit var testDispatcher: TestDispatcher

    private lateinit var server: MockWebServer
    private lateinit var client: OkHttpClient

    private lateinit var mount: WebDavMount
    private lateinit var rootDocument: WebDavDocument

    @Before
    fun setUp() {
        hiltRule.inject()

        // create server and client
        server = MockWebServer().apply {
            dispatcher = testDispatcher
            start()
        }

        client = httpClientBuilder.build()

        // mock server delivers HTTP without encryption
        Assert.assertTrue(NetworkSecurityPolicy.getInstance().isCleartextTrafficPermitted)

        // create WebDAV mount and root document in DB
        runBlocking {
            val mountId = db.webDavMountDao().insert(WebDavMount(0, "Cat food storage", server.url(PATH_WEBDAV_ROOT)))
            mount = db.webDavMountDao().getById(mountId)
            rootDocument = db.webDavDocumentDao().getOrCreateRoot(mount)
        }
    }

    @After
    fun tearDown() {
        server.shutdown()

        runBlocking {
            db.webDavMountDao().deleteAsync(mount)
        }
    }


    @Test
    fun testDoQueryChildren_insert() = runTest {
        // Query
        operation.queryChildren(rootDocument)

        // Assert new children were inserted into db
        Assert.assertEquals(3, db.webDavDocumentDao().getChildren(rootDocument.id).size)
        Assert.assertEquals("Library", db.webDavDocumentDao().getChildren(rootDocument.id)[0].displayName)
        Assert.assertEquals("MeowMeow_Cats.docx", db.webDavDocumentDao().getChildren(rootDocument.id)[1].displayName)
        Assert.assertEquals("Secret_Document.pages", db.webDavDocumentDao().getChildren(rootDocument.id)[2].displayName)
    }

    @Test
    fun testDoQueryChildren_update() = runTest {
        // Create parent and root in database
        Assert.assertEquals("Cat food storage", db.webDavDocumentDao().get(rootDocument.id)!!.displayName)

        // Create a folder
        val folderId = db.webDavDocumentDao().insert(
            WebDavDocument(
                0,
                mount.id,
                rootDocument.id,
                "My_Books",
                true,
                "My Books",
            )
        )
        Assert.assertEquals("My_Books", db.webDavDocumentDao().get(folderId)!!.name)
        Assert.assertEquals("My Books", db.webDavDocumentDao().get(folderId)!!.displayName)

        // Query - should update the parent displayname and folder name
        operation.queryChildren(rootDocument)

        // Assert parent and children were updated in database
        Assert.assertEquals("Cats WebDAV", db.webDavDocumentDao().get(rootDocument.id)!!.displayName)
        Assert.assertEquals("Library", db.webDavDocumentDao().getChildren(rootDocument.id)[0].name)
        Assert.assertEquals("Library", db.webDavDocumentDao().getChildren(rootDocument.id)[0].displayName)

    }

    @Test
    fun testDoQueryChildren_delete() = runTest {
        // Create a folder
        val folderId = db.webDavDocumentDao().insert(
            WebDavDocument(0, mount.id, rootDocument.id, "deleteme", true, "Should be deleted")
        )
        Assert.assertEquals("deleteme", db.webDavDocumentDao().get(folderId)!!.name)

        // Query - discovers serverside deletion
        operation.queryChildren(rootDocument)

        // Assert folder got deleted
        Assert.assertEquals(null, db.webDavDocumentDao().get(folderId))
    }

    @Test
    fun testDoQueryChildren_updateTwoDirectoriesSimultaneously() = runTest {
        // Create two directories
        val parent1Id = db.webDavDocumentDao().insert(WebDavDocument(0, mount.id, rootDocument.id, "parent1", true))
        val parent2Id = db.webDavDocumentDao().insert(WebDavDocument(0, mount.id, rootDocument.id, "parent2", true))
        val parent1 = db.webDavDocumentDao().get(parent1Id)!!
        val parent2 = db.webDavDocumentDao().get(parent2Id)!!
        Assert.assertEquals("parent1", parent1.name)
        Assert.assertEquals("parent2", parent2.name)

        // Query - find children of two nodes simultaneously
        operation.queryChildren(parent1)
        operation.queryChildren(parent2)

        // Assert the two folders names have changed
        Assert.assertEquals("childOne.txt", db.webDavDocumentDao().getChildren(parent1Id)[0].name)
        Assert.assertEquals("childTwo.txt", db.webDavDocumentDao().getChildren(parent2Id)[0].name)
    }


    // mock server

    class TestDispatcher @Inject constructor(
        private val logger: Logger
    ): Dispatcher() {

        data class Resource(
            val name: String,
            val props: String
        )

        override fun dispatch(request: RecordedRequest): MockResponse {
            logger.info("Request: $request")
            val requestPath = request.path!!.trimEnd('/')

            if (request.method.equals("PROPFIND", true)) {
                val propsMap = mutableMapOf(
                    PATH_WEBDAV_ROOT to arrayOf(
                        Resource("",
                            "<resourcetype><collection/></resourcetype>" +
                                    "<displayname>Cats WebDAV</displayname>"
                        ),
                        Resource("Secret_Document.pages",
                            "<displayname>Secret_Document.pages</displayname>",
                        ),
                        Resource("MeowMeow_Cats.docx",
                            "<displayname>MeowMeow_Cats.docx</displayname>"
                        ),
                        Resource("Library",
                            "<resourcetype><collection/></resourcetype>" +
                                    "<displayname>Library</displayname>"
                        )
                    ),

                    "$PATH_WEBDAV_ROOT/parent1" to arrayOf(
                        Resource("childOne.txt",
                            "<displayname>childOne.txt</displayname>"
                        ),
                    ),
                    "$PATH_WEBDAV_ROOT/parent2" to arrayOf(
                        Resource("childTwo.txt",
                            "<displayname>childTwo.txt</displayname>"
                        )
                    )
                )

                val responses = propsMap[requestPath]?.joinToString { resource ->
                    "<response><href>$requestPath/${resource.name}</href><propstat><prop>" +
                            resource.props +
                            "</prop></propstat></response>"
                }

                val multistatus =
                    "<multistatus xmlns='DAV:' " +
                            "xmlns:CARD='urn:ietf:params:xml:ns:carddav' " +
                            "xmlns:CAL='urn:ietf:params:xml:ns:caldav'>" +
                            responses +
                            "</multistatus>"

                logger.info("Response: $multistatus")
                return MockResponse()
                    .setResponseCode(207)
                    .setBody(multistatus)
            }

            return MockResponse().setResponseCode(404)
        }

    }


    companion object {
        private const val PATH_WEBDAV_ROOT = "/webdav"
    }

}