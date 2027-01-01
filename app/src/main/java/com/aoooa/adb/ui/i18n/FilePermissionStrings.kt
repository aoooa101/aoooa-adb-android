package com.aoooa.adb.ui.i18n
internal data class FilePermissionStrings(
    val permissions: String,
    val owner: String,
    val group: String,
    val others: String,
    val changeOwner: String,
    val changeGroup: String,
    val read: String,
    val write: String,
    val execute: String,
    val loading: String,
    val unavailable: String,
    val unverified: String,
    val verified: String,
    val unchanged: String,
    val failed: String,
    val elevate: String,
    val separator: String
) {
    fun field(label: String, value: String): String = "$label$separator$value"
}

private val filePermissionsZh = FilePermissionStrings(
    "权限", "所有者", "用户组", "其他", "修改所有者", "修改用户组", "读", "写", "执行",
    "正在读取文件权限…", "无法读取当前文件权限。", "未确认生效，请重新查看文件属性。", "已确认生效",
    "当前设置已是所选值，未执行修改。", "设备未能完成修改。", "提权 (SU)", "："
)

private val filePermissionsEn = FilePermissionStrings(
    "Permissions", "Owner", "Group", "Others", "Change owner", "Change group", "Read", "Write", "Execute",
    "Reading file permissions…", "Could not read the current file permissions.",
    "The change could not be verified. Check the file properties again.", "Change verified",
    "The selected value is already set. No change was made.", "The device could not complete the change.", "Elevate (SU)", ": "
)

private val filePermissionsRu = FilePermissionStrings(
    "Права доступа", "Владелец", "Группа", "Остальные", "Сменить владельца", "Сменить группу",
    "Чтение", "Запись", "Выполнение", "Чтение прав доступа…", "Не удалось прочитать права доступа к файлу.",
    "Не удалось подтвердить изменение. Проверьте свойства файла ещё раз.", "Изменение подтверждено",
    "Это значение уже установлено. Изменений нет.", "Не удалось применить изменение на устройстве.",
    "Права суперпользователя (SU)", ": "
)

internal val Strings.filePermissions: FilePermissionStrings
    get() = localized(filePermissionsZh, filePermissionsEn, filePermissionsRu)
