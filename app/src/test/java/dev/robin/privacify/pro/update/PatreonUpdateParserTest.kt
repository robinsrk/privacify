package dev.robin.privacify.pro.update

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PatreonUpdateParserTest {

    /**
     * Shape of `GET https://www.patreon.com/api/posts/159119797`: the body is a
     * ProseMirror document in `teaser_text_json_string`, and `content` is empty
     * for anonymous callers.
     */
    private fun apiResponse(
        teaserText: String = "Privacify Pro v2.8 (versionCode 28)",
        content: String = "",
        attachments: String = "[]",
    ): String {
        val document = JSONObject()
            .put("type", "doc")
            .put(
                "content",
                JSONArray().put(
                    JSONObject()
                        .put("type", "paragraph")
                        .put(
                            "content",
                            JSONArray().put(
                                JSONObject()
                                    .put("type", "text")
                                    .put("text", teaserText)
                            )
                        )
                )
            )
        val attributes = JSONObject()
            .put("title", "Privacify")
            .put("content", content)
            .put("teaser_text_json_string", document.toString())
            .put("attachments_preview_metadata", JSONArray(attachments))
            .put("is_paid", false)
            .put("current_user_can_view", false)
        return JSONObject()
            .put("data", JSONObject().put("attributes", attributes))
            .toString()
    }

    @Test
    fun `reads the version block out of the api teaser text`() {
        val release = PatreonUpdateParser.parseApiResponse(apiResponse())

        assertEquals(RemoteRelease(versionName = "2.8", versionCode = 28), release)
    }

    @Test
    fun `reads the version block when it is split across text nodes`() {
        val splitDoc = """
            {
              "data": {
                "attributes": {
                  "title": "Privacify",
                  "teaser_text_json_string": "{\"type\":\"doc\",\"content\":[{\"type\":\"paragraph\",\"content\":[{\"type\":\"text\",\"text\":\"Privacify Pro v2.8\"},{\"type\":\"text\",\"text\":\" (versionCode 28)\"}]}]}"
                }
              }
            }
        """.trimIndent()

        val release = PatreonUpdateParser.parseApiResponse(splitDoc)

        assertEquals(RemoteRelease("2.8", 28), release)
    }

    @Test
    fun `falls back to the attachment name when the body names no version`() {
        val release = PatreonUpdateParser.parseApiResponse(
            apiResponse(
                teaserText = "Welcome to the release post.",
                attachments = """[{"file_name":"Privacify-v2.8-pro.apk","mimetype":"application"}]""",
            )
        )

        assertEquals(RemoteRelease(versionName = "2.8", versionCode = null), release)
    }

    @Test
    fun `prefers the post body over the attachment name`() {
        val release = PatreonUpdateParser.parseApiResponse(
            apiResponse(
                teaserText = "Privacify Pro v2.9 (versionCode 29)",
                attachments = """[{"file_name":"Privacify-v2.8-pro.apk"}]""",
            )
        )

        assertEquals(RemoteRelease(versionName = "2.9", versionCode = 29), release)
    }

    @Test
    fun `still parses the plain html page`() {
        val release = PatreonUpdateParser.parseHtml(
            "<html><body><p>Privacify Pro v2.8 (versionCode 28)</p></body></html>"
        )

        assertEquals(RemoteRelease("2.8", 28), release)
    }

    @Test
    fun `a post without any version yields nothing`() {
        assertNull(PatreonUpdateParser.parseApiResponse(apiResponse(teaserText = "Just an announcement.")))
        assertNull(PatreonUpdateParser.parseApiResponse("{}"))
        assertNull(PatreonUpdateParser.parseApiResponse("not json at all"))
        assertNull(PatreonUpdateParser.parseHtml("<html>403 Forbidden</html>"))
    }

    @Test
    fun `the version code is authoritative`() {
        val release = RemoteRelease("2.8", 28)

        assertTrue(
            PatreonUpdateParser.isUpdateAvailable(
                release,
                currentVersionName = "2.8",
                currentVersionCode = 27,
            )
        )
        assertFalse(
            PatreonUpdateParser.isUpdateAvailable(
                release,
                currentVersionName = "2.7",
                currentVersionCode = 28,
            )
        )
    }

    @Test
    fun `without a code the version name decides`() {
        val release = RemoteRelease("2.9", null)

        assertTrue(
            PatreonUpdateParser.isUpdateAvailable(
                release,
                currentVersionName = "2.8",
                currentVersionCode = 28,
            )
        )
        assertFalse(
            PatreonUpdateParser.isUpdateAvailable(
                release,
                currentVersionName = "2.9",
                currentVersionCode = 29,
            )
        )
        assertFalse(
            PatreonUpdateParser.isUpdateAvailable(
                release,
                currentVersionName = "3.0",
                currentVersionCode = 30,
            )
        )
    }
}
