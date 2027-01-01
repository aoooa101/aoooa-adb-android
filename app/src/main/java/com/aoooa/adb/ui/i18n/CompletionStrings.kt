package com.aoooa.adb.ui.i18n

/** 终端补全结果与不支持输入的提示文案。 */
internal data class CompletionStrings(
    val unsupported: String,
    val empty: String,
    val failed: String,
    val choose: String,
    val legacyMode: String
)

internal object CompletionI18n {
    val zh = CompletionStrings(
        unsupported = "暂不补全包含变量或复杂运算符的输入",
        empty = "没有找到补全候选",
        failed = "补全查询失败",
        choose = "选择补全候选",
        legacyMode = "传统 Shell：输出合并，不单独报告退出码，不同步窗口大小。"
    )
    val en = CompletionStrings(
        unsupported = "Completion does not expand variables or shell operators",
        empty = "No completion candidates found",
        failed = "Completion lookup failed",
        choose = "Choose completion",
        legacyMode = "Legacy shell: merged output, no separate exit status or window resizing."
    )
    val ru = CompletionStrings(
        unsupported = "Автодополнение не поддерживает переменные и операторы оболочки",
        empty = "Вариантов дополнения нет",
        failed = "Не удалось получить варианты дополнения",
        choose = "Выберите вариант дополнения",
        legacyMode = "Старая оболочка: вывод объединён, код завершения и изменение размера окна недоступны."
    )
}

internal val Strings.completion: CompletionStrings
    get() = localized(CompletionI18n.zh, CompletionI18n.en, CompletionI18n.ru)
