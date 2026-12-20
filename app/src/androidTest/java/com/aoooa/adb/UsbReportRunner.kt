package com.aoooa.adb

import android.os.Bundle
import android.os.SystemClock
import androidx.test.runner.AndroidJUnitRunner
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** 真机 USB 专用入口。使用目标应用的外部文件目录，不依赖 shell 的挂载视图。 */
class UsbReportRunner : AndroidJUnitRunner() {
    private var directory: File? = null
    private val started = SystemClock.elapsedRealtime()
    private var outcome = "incomplete"
    private var failure: String? = null
    private var lastStep = ""
    private var logError: String? = null

    override fun onCreate(arguments: Bundle?) {
        val args = Bundle(arguments ?: Bundle())
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val name = "reports/$stamp-${UUID.randomUUID()}"
        val dir = runCatching {
            val root = checkNotNull(targetContext.getExternalFilesDir(null))
            File(root, name).also {
                check(it.mkdirs())
                File(it, "result.txt").writeText("USB hardware test $stamp\n")
            }
        }.getOrElse {
            finish(0, Bundle().apply { putString("stream", "无法建立测试报告目录：${it.message}") })
            return
        }
        directory = dir
        if (args.getString("class").isNullOrBlank()) {
            args.putString("class", UsbHardwareTest::class.java.name)
        }
        args.putString("coverage", "true")
        args.putString("coverageFile", File(dir, "coverage.ec").absolutePath)
        super.onCreate(args)
    }

    private fun record(text: String) {
        val dir = directory ?: return
        runCatching { File(dir, "result.txt").appendText(text + "\n") }
            .onFailure { logError = it.toString() }
    }

    @Synchronized
    override fun sendStatus(resultCode: Int, results: Bundle?) {
        results?.getString("usbStep")?.let { lastStep = it; record(it) }
        if (results?.getString("test") != null) {
            when (resultCode) {
                -1, -2 -> {
                    outcome = "failed"
                    failure = results.getString("stack") ?: "JUnit status $resultCode"
                    record(failure.orEmpty())
                }
                -3, -4 -> if (failure == null) outcome = "skipped"
                0 -> if (failure == null) outcome = "passed"
            }
        }
        super.sendStatus(resultCode, results)
    }

    override fun finish(resultCode: Int, results: Bundle?) {
        val output = results ?: Bundle()
        val dir = directory
        if (dir != null) {
            output.putString("usbReportDir", dir.absolutePath)
            runCatching {
                val bytes = File(dir, "coverage.ec").length()
                record(output.getString("stream").orEmpty())
                record("status=$outcome coverageBytes=$bytes")
                if (bytes == 0L) output.putString("usbCoverageError", "覆盖率文件缺失或为空")
                val summary = JSONObject().apply {
                    put("status", outcome)
                    put("durationMs", SystemClock.elapsedRealtime() - started)
                    put("lastStep", lastStep)
                    put("failure", failure ?: JSONObject.NULL)
                    put("coverageBytes", bytes)
                    put("logError", logError ?: JSONObject.NULL)
                }
                File(dir, "summary.json").writeText(summary.toString(2))
            }.onFailure { output.putString("usbReportError", it.toString()) }
            logError?.let { output.putString("usbLogError", it) }
        }
        super.finish(resultCode, output)
    }
}
