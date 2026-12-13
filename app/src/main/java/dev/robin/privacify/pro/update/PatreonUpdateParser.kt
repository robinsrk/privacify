package dev.robin.privacify.pro.update

import org.json.JSONArray
import org.json.JSONObject
import java.util.regex.Pattern

/**
 * Reads the released version out of the Privacify Patreon post.
 *
 * The post page itself is behind Cloudflare and answers 403 to every client,
 * which is why the scraper never found anything. The public JSON API for the
 * same post does answer, and `teaser_text_json_string` carries the post body
 * even for visitors who are not logged in — the released build is written there
 * as `Privacify Pro v2.8 (versionCode 28)`.
 *
 * Both formats are parsed here (API first, HTML as a fallback) so the decision
 * itself stays pure and unit tested.
 */
data class RemoteRelease(
    val versionName: String,
    val versionCode: Int?,
)

object PatreonUpdateParser {

    /** `Privacify Pro v2.8 (versionCode 28)` in one piece. */
    private val releasePattern = Pattern.compile(
        "Privacify\\s+Pro\\s+v(\\d+(?:\\.\\d+)*)\\s*\\(\\s*versionCode\\s*(\\d+)\\s*\\)",
        Pattern.CASE_INSENSITIVE
    )

    private val namePattern = Pattern.compile(
        "Privacify\\s+Pro\\s+v(\\d+(?:\\.\\d+)*)",
        Pattern.CASE_INSENSITIVE
    )

    private val codePattern = Pattern.compile(
        "versionCode\\s*[:=]?\\s*(\\d+)",
        Pattern.CASE_INSENSITIVE
    )

    /** `Privacify-v2.8-pro.apk`, used when the body carries no version block. */
    private val attachmentPattern = Pattern.compile(
        "Privacify[-_ ]v?(\\d+(?:\\.\\d+)*)(?:[-_ ]pro)?\\.apk",
        Pattern.CASE_INSENSITIVE
    )

    /**
     * Parses `GET https://www.patreon.com/api/posts/<id>`.
     *
     * The body lives in up to three places: `content` (rich text, only for
     * posts the caller may read), `teaser_text_json_string` (a ProseMirror
     * document, populated for anonymous callers) and the attachment file names.
     * All of them are searched because Patreon moves the text around between
     * layouts.
     */
    fun parseApiResponse(json: String): RemoteRelease? {
        val attributes = try {
            JSONObject(json)
                .getJSONObject("data")
                .getJSONObject("attributes")
        } catch (_: Exception) {
            return null
        }

        val passages = mutableListOf<String>()
        attributes.optString("title").takeIf { it.isNotBlank() }?.let(passages::add)
        attributes.optString("content").takeIf { it.isNotBlank() }?.let(passages::add)

        val teaser = attributes.optString("teaser_text_json_string")
        if (teaser.isNotBlank()) {
            val document = try {
                JSONObject(teaser)
            } catch (_: Exception) {
                null
            }
            if (document != null) {
                passages.add(collectText(document, StringBuilder()).toString())
            }
        }

        attachmentNames(attributes.optJSONArray("attachments_preview_metadata"))
            ?.let(passages::add)

        return extract(passages.joinToString("\n"))
    }

    /** Fallback for the plain post page, in case the API endpoint changes. */
    fun parseHtml(html: String): RemoteRelease? = extract(html)

    /**
     * True when [release] is strictly newer than what is installed.
     *
     * The version code wins when both sides have one, because the published
     * build is identified by it; the version name is only a fallback for posts
     * that mention no code.
     */
    fun isUpdateAvailable(
        release: RemoteRelease,
        currentVersionName: String,
        currentVersionCode: Int,
    ): Boolean = release.versionCode?.let { it > currentVersionCode }
        ?: isNewerVersionName(release.versionName, currentVersionName)

    private fun extract(text: String): RemoteRelease? {
        releasePattern.matcher(text).let { matcher ->
            if (matcher.find()) {
                val name = matcher.group(1) ?: return null
                val code = matcher.group(2)?.toIntOrNull()
                return RemoteRelease(name, code)
            }
        }

        val name = namePattern.matcher(text).let {
            if (it.find()) it.group(1) else null
        }
        if (name != null) {
            val code = codePattern.matcher(text).let {
                if (it.find()) it.group(1)?.toIntOrNull() else null
            }
            return RemoteRelease(name, code)
        }

        attachmentPattern.matcher(text).let {
            if (it.find()) {
                val attachmentName = it.group(1) ?: return null
                return RemoteRelease(attachmentName, null)
            }
        }

        return null
    }

    private fun attachmentNames(attachments: JSONArray?): String? {
        if (attachments == null || attachments.length() == 0) return null
        val names = buildList {
            for (i in 0 until attachments.length()) {
                val name = attachments.optJSONObject(i)?.optString("file_name").orEmpty()
                if (name.isNotBlank()) add(name)
            }
        }
        return names.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun collectText(node: Any?, builder: StringBuilder): StringBuilder {
        when (node) {
            is JSONObject -> {
                if (node.optString("type") == "text") {
                    builder.append(node.optString("text")).append('\n')
                }
                val keys = node.keys()
                while (keys.hasNext()) {
                    collectText(node.opt(keys.next()), builder)
                }
            }

            is JSONArray -> {
                for (i in 0 until node.length()) {
                    collectText(node.opt(i), builder)
                }
            }
        }
        return builder
    }

    private fun isNewerVersionName(remote: String, current: String): Boolean {
        val remoteParts = remote.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = current.split(".").mapNotNull { it.toIntOrNull() }
        if (remoteParts.isEmpty()) return false

        val maxLength = maxOf(remoteParts.size, currentParts.size)
        for (i in 0 until maxLength) {
            val r = remoteParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }
}
