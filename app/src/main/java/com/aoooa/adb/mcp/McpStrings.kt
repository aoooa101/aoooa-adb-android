package com.aoooa.adb.mcp

import com.aoooa.adb.Prefs
import com.aoooa.adb.R

/** Resolve MCP messages using the same language as the UI, including after a live switch. */
object McpStrings {
    val exactRuleReason get() = Prefs.localizedResources.getString(R.string.mcp_exact_rule_reason)
    fun verbRuleReason(verb: String) = Prefs.localizedResources.getString(R.string.mcp_verb_rule_reason, verb)

    internal fun outputPage(page: McpOutputPage): String {
        if (page.totalPages == 1) return page.content
        val resources = Prefs.localizedResources
        val hint = when (page.number) {
            1 -> resources.getString(R.string.mcp_page_first, page.totalPages, page.totalLines)
            page.totalPages -> resources.getString(R.string.mcp_page_last)
            else -> resources.getString(
                R.string.mcp_page_next, page.number, page.totalPages, page.totalLines, page.number + 1
            )
        }
        return "${page.content}\n\n[$hint]"
    }

    val shellToolDesc get() = Prefs.localizedResources.getString(R.string.mcp_shell_tool_desc)
    val shellParamCommand get() = Prefs.localizedResources.getString(R.string.mcp_shell_param_command)
    val shellParamPage get() = Prefs.localizedResources.getString(R.string.mcp_shell_param_page)
    val rulesToolDesc get() = Prefs.localizedResources.getString(R.string.mcp_rules_tool_desc)
    val ruleModeVerb get() = Prefs.localizedResources.getString(R.string.mcp_rule_mode_verb)
    val ruleModeExact get() = Prefs.localizedResources.getString(R.string.mcp_rule_mode_exact)
    val rulesMsgEmpty get() = Prefs.localizedResources.getString(R.string.mcp_rules_msg_empty)
    val rulesMsgActive get() = Prefs.localizedResources.getString(R.string.mcp_rules_msg_active)
    val shellNoDevice get() = Prefs.localizedResources.getString(R.string.mcp_shell_no_device)
    val shellEmptyCmd get() = Prefs.localizedResources.getString(R.string.mcp_shell_empty_cmd)
    val shellCacheExpired get() = Prefs.localizedResources.getString(R.string.mcp_shell_cache_expired)

    fun shellBlocked(reason: String) = Prefs.localizedResources.getString(R.string.mcp_shell_blocked, reason)
    fun shellUnknownTool(name: String) = Prefs.localizedResources.getString(R.string.mcp_shell_unknown_tool, name)
}
