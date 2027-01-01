package com.aoooa.adb.model

import com.aoooa.adb.Prefs

/**
 * 快捷命令数据实体
 */
data class CommandItem(
    val id: String,
    val nameZh: String,
    val nameEn: String,
    val command: String,
    val category: String = "framework", // framework / system / power / fastboot / custom
    val isBuiltin: Boolean = false,
    val nameRu: String = ""
) {
    fun displayName(lang: String): String = when (lang) {
        "zh" -> nameZh
        "ru" -> nameRu.ifBlank { nameEn.ifBlank { nameZh } }
        else -> nameEn
    }

    fun edited(lang: String, name: String, command: String, category: String): CommandItem {
        val updated = copy(command = command, category = category)
        val renamed = if (name == displayName(lang)) updated else when (lang) {
            "zh" -> updated.copy(nameZh = name)
            "ru" -> updated.copy(nameRu = name)
            else -> updated.copy(nameEn = name)
        }
        if (!isBuiltin || command == this.command) return renamed
        val preset = Prefs.getDefaultCommands().firstOrNull { it.id == id } ?: return renamed

        // A preset can have independent user titles from earlier edits. Only
        // discard catalog translations and the previous raw-command fallback.
        fun custom(title: String, original: String) =
            title.takeUnless { it.isBlank() || it == original || it == this.command }
        val zh = custom(renamed.nameZh, preset.nameZh)
        val en = custom(renamed.nameEn, preset.nameEn)
        val ru = custom(renamed.nameRu, preset.nameRu)
        val fallback = name.takeIf { it != displayName(lang) } ?: ru ?: en ?: zh ?: command
        return renamed.copy(nameZh = zh ?: fallback, nameEn = en ?: fallback, nameRu = ru ?: fallback)
    }
}

private val lineIdGenerator = java.util.concurrent.atomic.AtomicLong(1L)

/**
 * 终端行数据模型，携带唯一 ID 供列表渲染
 */
data class TerminalLine(
    val id: Long = lineIdGenerator.getAndIncrement(),
    val text: String,
    val kind: Kind = Kind.OUTPUT
) {
    enum class Kind { OUTPUT, DISCONNECTED }

    companion object {
        fun disconnected(text: String) = TerminalLine(text = text, kind = Kind.DISCONNECTED)
    }
}

