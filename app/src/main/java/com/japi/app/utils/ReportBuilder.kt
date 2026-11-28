package com.japi.app.utils

import android.content.Context
import com.japi.app.data.DeviceData

/** Plain-text report used by "copy to clipboard" and "export to file". */
object ReportBuilder {
    fun build(c: Context, data: DeviceData): String {
        val sb = StringBuilder()
        sb.appendLine("JAPI — Just Another Phone Info")
        sb.appendLine(formatDateTime(System.currentTimeMillis()))
        for (module in InfoSections.buildAll(c, data)) {
            sb.appendLine()
            sb.appendLine("=== ${c.getString(module.destination.title)} ===")
            for (section in module.sections) {
                sb.appendLine("[${section.title}]")
                for (item in section.items) {
                    sb.appendLine("${item.label}: ${item.value.replace("\n", ", ")}")
                }
                sb.appendLine()
            }
        }
        return sb.toString().trimEnd() + "\n"
    }
}
