package com.am.arafat.browserhunter

import android.net.Uri
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class WebFileChooserPolicyTest {
    @Test fun acceptsExternalContentUrisAndRemovesDuplicates() {
        val result = WebFileChooserPolicy.filterSafeContentUris(
            arrayOf(
                Uri.parse("content://com.android.providers.media.documents/document/image%3A1"),
                Uri.parse("content://com.android.providers.media.documents/document/image%3A1"),
                Uri.parse("content://com.google.android.apps.photos.contentprovider/0/1")
            ),
            "com.am.arafat.browserhunter"
        )
        assertArrayEquals(
            arrayOf(
                Uri.parse("content://com.android.providers.media.documents/document/image%3A1"),
                Uri.parse("content://com.google.android.apps.photos.contentprovider/0/1")
            ),
            result
        )
    }

    @Test fun rejectsFileUrisAndAppPrivateProviderUris() {
        assertNull(
            WebFileChooserPolicy.filterSafeContentUris(
                arrayOf(Uri.parse("file:///data/user/0/com.am.arafat.browserhunter/files/private.txt")),
                "com.am.arafat.browserhunter"
            )
        )
        assertNull(
            WebFileChooserPolicy.filterSafeContentUris(
                arrayOf(Uri.parse("content://com.am.arafat.browserhunter.fileprovider/private")),
                "com.am.arafat.browserhunter"
            )
        )
    }

    @Test fun cancellationAndInvalidUrisReturnNull() {
        assertNull(WebFileChooserPolicy.filterSafeContentUris(null, "com.am.arafat.browserhunter"))
        assertNull(WebFileChooserPolicy.filterSafeContentUris(emptyArray(), "com.am.arafat.browserhunter"))
        assertNull(WebFileChooserPolicy.filterSafeContentUris(arrayOf(Uri.parse("https://example.com/file")), "com.am.arafat.browserhunter"))
    }
}
