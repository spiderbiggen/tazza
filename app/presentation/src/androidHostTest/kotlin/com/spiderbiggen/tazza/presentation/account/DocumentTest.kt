package com.spiderbiggen.tazza.presentation.account

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import java.io.File
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DocumentTest {
    @get:Rule val folder = TemporaryFolder()

    private val uri = DocumentsContract.buildDocumentUri(AUTHORITY, "export")
    private lateinit var file: File
    private lateinit var document: Document

    @BeforeTest
    fun setUp() {
        file = folder.newFile()
        val info = ProviderInfo().apply { authority = AUTHORITY }
        Robolectric.buildContentProvider(OneFileProvider::class.java).create(info).get().file = file
        document = Document(RuntimeEnvironment.getApplication().contentResolver, uri)
    }

    @Test
    fun `given all parts when closed then they replace what was there`() = runTest {
        file.writeText("something longer than the new content")

        document.write("one,".encodeToByteArray())
        document.write("two".encodeToByteArray())
        document.close(isComplete = true)

        assertEquals("one,two", file.readText())
    }

    @Test
    fun `given some parts when closed then the file is removed`() = runTest {
        document.write("one,".encodeToByteArray())
        document.close(isComplete = false)

        assertFalse(file.exists())
    }

    @Test
    fun `given no part when closed then the new file is removed`() = runTest {
        document.close(isComplete = false)

        assertFalse(file.exists())
    }

    @Test
    fun `given no part when closed then an older file stays`() = runTest {
        file.writeText("old")

        document.close(isComplete = false)

        assertEquals("old", file.readText())
    }

    /** Stores one document, like the storage of a phone. */
    class OneFileProvider : ContentProvider() {
        lateinit var file: File

        override fun onCreate() = true

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))

        override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
            check(method == "android:deleteDocument" && file.delete())
            return Bundle()
        }

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<String>?,
            sortOrder: String?,
        ) = null

        override fun getType(uri: Uri) = null

        override fun insert(uri: Uri, values: ContentValues?) = null

        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            selectionArgs: Array<String>?,
        ) = 0
    }

    private companion object {
        const val AUTHORITY = "test.documents"
    }
}
