package com.tokimusic.app.lx

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.CodingErrorAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val MAX_SCRIPT_BYTES = 128 * 1024

internal data class LxScript(val raw: String, val name: String, val metadata: Map<String, String>) {
    fun scriptInfo(): JSONObject = JSONObject(metadata).put("name", name).put("rawScript", raw)

    companion object {
        fun parse(raw: String, filename: String): LxScript {
            require(filename.endsWith(".js", ignoreCase = true) && raw.isNotBlank())
            require(raw.toByteArray(Charsets.UTF_8).size <= MAX_SCRIPT_BYTES)
            val script = raw.removePrefix("\uFEFF")
            val header = Regex("""^\s*/\*\*([\s\S]*?)\*/""").find(script)
                ?.groupValues?.get(1).orEmpty()
            val metadata = Regex("""(?m)^\s*\*?\s*@(name|description|version|author|homepage)[ \t]+([^\r\n]+)""")
                .findAll(header).associate { match ->
                    match.groupValues[1] to match.groupValues[2].filterNot {
                        Character.isISOControl(it) || Character.getType(it) == Character.FORMAT.toInt()
                    }.trim().take(240)
                }
            val name = metadata["name"]?.takeIf { it.isNotBlank() } ?: filename
                .dropLast(3).filterNot { Character.isISOControl(it) || Character.getType(it) == Character.FORMAT.toInt() }
                .take(100).ifBlank { "LX" }
            return LxScript(script, name, metadata)
        }
    }
}

internal suspend fun readLxScript(context: Context, uri: Uri): LxScript = withContext(Dispatchers.IO) {
    require(uri.scheme == "content")
    val resolver = context.contentResolver
    val filename = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { row ->
        if (row.moveToFirst()) row.getString(0) else null
    } ?: error("missing name")
    val bytes = requireNotNull(resolver.openInputStream(uri)).use { input ->
        val buffer = ByteArray(8192)
        val output = ByteArrayOutputStream()
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(output.size() + count <= MAX_SCRIPT_BYTES)
            output.write(buffer, 0, count)
        }
        output.toByteArray()
    }
    val raw = Charsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString()
    LxScript.parse(raw, filename)
}
