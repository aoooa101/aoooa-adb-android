package com.aoooa.adb.util

internal object UpdatePolicy {
    /**
     * 语义化版本比对
     * 返回 >0 表示 remote > local；=0 表示 remote == local；<0 表示 remote < local
     */
    fun compareVersions(remote: String, local: String): Int {
        val r = SemanticVersion.parse(remote)
        val l = SemanticVersion.parse(local)
        return when {
            r == null -> if (l == null) 0 else -1
            l == null -> 1
            else -> r.compareTo(l)
        }
    }

    /**
     * 判定是否触发升级弹窗。
     *
     * 1. 两端哈希均有效且相同：判定为同一构建，不升级；
     * 2. 两端哈希均有效但不同：视为同版本的重新构建，远端版本不低于本地即提示升级；
     * 3. 任一哈希缺失，无法判定构建是否相同：仅在远端版本严格高于本地时提示升级，
     *    避免远端版本等于本地时反复弹出同一版本的更新提示。
     */
    fun shouldTriggerUpdate(
        remoteVer: String,
        currentVersion: String,
        remoteHash: String?,
        localHash: String?
    ): Boolean {
        val remote = SemanticVersion.parse(remoteVer) ?: return false
        val local = SemanticVersion.parse(currentVersion) ?: return false
        val cmp = remote.compareTo(local)
        val hasBothHashes = !remoteHash.isNullOrBlank() && !localHash.isNullOrBlank()
        if (hasBothHashes) {
            if (remoteHash.equals(localHash, ignoreCase = true)) return false
            return cmp >= 0
        }
        return cmp > 0
    }
}
