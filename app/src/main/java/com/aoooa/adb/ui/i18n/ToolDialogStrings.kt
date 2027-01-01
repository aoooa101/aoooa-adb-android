package com.aoooa.adb.ui.i18n

internal val Strings.emptyFilePreview: String
    get() = localized("空文件", "Empty file", "Пустой файл")

internal fun Strings.batchAuthorizationSummary(count: Int): String = when {
    this === I18n.zh -> "批量授权／激活（$count 项）"
    this === I18n.ru -> "Выдача прав и активация (приложений: $count)"
    count == 1 -> "Batch authorization / activation (1 app)"
    else -> "Batch authorization / activation ($count apps)"
}
