package com.qwelsy.school

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object Fonts {
    private fun dir(c: Context) = File(c.filesDir, "fonts").apply { mkdirs() }
    fun list(c: Context) = dir(c).list()!!.sorted()
    fun load(c: Context, name: String): Typeface? {
        val builtIn = mapOf("@block" to R.font.block, "@mc" to R.font.mc, "@sans" to R.font.sans)[name]
        if (builtIn != null) return c.resources.getFont(builtIn)
        val f = File(dir(c), name)
        return if (name.isEmpty() || !f.isFile) null else runCatching { Typeface.Builder(f).build() }.getOrNull()
    }
    fun delete(c: Context, name: String) { File(dir(c), name).delete() }
    // копіює TTF/OTF у файли застосунку; повертає назву або null, якщо це не шрифт
    fun add(c: Context, uri: Uri): String? = runCatching {
        val name = c.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)!!.use {
            it.moveToFirst(); it.getString(0)
        }.replace('/', '_')
        require(name.lowercase().endsWith(".ttf") || name.lowercase().endsWith(".otf"))
        val f = File(dir(c), name)
        c.contentResolver.openInputStream(uri)!!.use { input -> f.outputStream().use { input.copyTo(it) } }
        if (load(c, name) == null) { f.delete(); null } else name
    }.getOrNull()
}
