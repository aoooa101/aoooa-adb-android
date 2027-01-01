package com.aoooa.adb.ui.i18n

internal class DiagnosticsStrings(private val lang: String) {
    private fun t(zh: String, en: String, ru: String) = when (lang) {
        "zh" -> zh
        "ru" -> ru
        else -> en
    }

    val title = t("应用诊断", "App diagnostics", "Диагностика приложения")
    val subtitle = t("应用日志和反馈", "Application logs and feedback", "Журналы приложения и обратная связь")
    val all = t("导出全部日志", "Export all logs", "Экспортировать все журналы")
    val list = t("查看全部日志", "View all logs", "Все журналы")
    val feedback = t("反馈", "Feedback", "Обратная связь")
    val edit = t("编辑", "Edit", "Изменить")
    val selectAll = t("全选", "Select all", "Выбрать всё")
    val delete = t("删除", "Delete", "Удалить")
    val export = t("导出", "Export", "Экспорт")
    val cancel = t("取消", "Cancel", "Отмена")
    val back = t("返回", "Back", "Назад")
    val active = t("正在写入", "Active", "Идёт запись")
    val empty = t("暂无日志", "No logs", "Журналов пока нет")
    val truncated = t("仅显示部分内容；导出可保存完整日志", "Partial preview; export saves the full log", "Показан фрагмент. Экспортируйте журнал, чтобы сохранить его целиком.")
    val copy = t("复制预览内容", "Copy preview", "Копировать фрагмент")
    val saved = t("导出完成", "Export complete", "Экспорт завершён")
    val failed = t("操作失败", "Operation failed", "Не удалось выполнить операцию")
    val help = t("使用帮助", "Usage guide", "Руководство пользователя")
    val linkCopied = t("未能打开浏览器，已复制链接", "Could not open a browser; link copied", "Не удалось открыть браузер. Ссылка скопирована.")
    fun confirm(n: Int, skip: Int) = t("删除 $n 份历史日志？跳过 $skip 份正在写入的日志。", "Delete $n archived logs? Skip $skip active logs.", "Удалить архивные журналы ($n)? Активные журналы будут пропущены ($skip).")
    fun removed(n: Int, skip: Int) = t("已删除 $n 份，跳过或失败 $skip 份", "Deleted $n; skipped or failed: $skip", "Удалено: $n. Пропущено или не удалось удалить: $skip")
}
