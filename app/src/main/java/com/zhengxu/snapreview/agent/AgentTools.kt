package com.zhengxu.snapreview.agent

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.zhengxu.snapreview.data.model.EntryStatus
import com.zhengxu.snapreview.data.model.ErrorType
import com.zhengxu.snapreview.data.repo.EntryRepository
import com.zhengxu.snapreview.data.storage.ImageStore
import com.zhengxu.snapreview.domain.SheetExporter
import com.zhengxu.snapreview.domain.TextExtractor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The six tools of the proposal, all bound to the local database.
 * Read tools execute immediately; write tools require the confirmation card first.
 */
object AgentTools {

    private val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    fun build(
        repository: EntryRepository,
        imageStore: ImageStore,
        textExtractor: TextExtractor,
        sheetExporter: SheetExporter
    ): ToolRegistry {

        val extractText = Tool(
            name = "extract_text",
            description = "对已保存的错题图片重新运行本地 OCR，返回识别出的文字。不联网。",
            parameters = schema(
                mapOf("entry_id" to intProp("错题 id")),
                listOf("entry_id")
            ),
            isWrite = false,
            describe = { args -> "对错题 #${Args(args).long("entry_id")} 重新识别图片文字" }
        ) { args ->
            val id = Args(args).long("entry_id")
                ?: return@Tool """{"error":"entry_id 必填"}"""
            val entry = repository.find(id)
                ?: return@Tool """{"error":"找不到该错题"}"""
            val uri = imageStore.uriOf(entry.imagePath)
                ?: return@Tool """{"error":"该错题没有图片"}"""
            val text = textExtractor.extract(uri)
            if (text.isNullOrBlank()) """{"error":"未能识别文字"}"""
            else JsonObject().apply {
                addProperty("entry_id", id)
                addProperty("text", text)
            }.toString()
        }

        val createEntry = Tool(
            name = "create_entry",
            description = "创建一条错题记录。必须提供题目文字、课程和错因。",
            parameters = schema(
                mapOf(
                    "text" to strProp("题目文字"),
                    "course" to strProp("课程，例如 EE5415"),
                    "error_type" to strProp("错因：careless / concept_gap / unseen_method"),
                    "note" to strProp("可选备注")
                ),
                listOf("text", "course", "error_type")
            ),
            isWrite = true,
            describe = { args ->
                val a = Args(args)
                "新建错题：[${a.string("course") ?: "?"}] ${a.string("text")?.take(40) ?: "?"}" +
                    "（${ErrorType.fromId(a.string("error_type")).label}）"
            }
        ) { args ->
            val a = Args(args)
            val text = a.string("text") ?: return@Tool """{"error":"text 必填"}"""
            val course = a.string("course") ?: return@Tool """{"error":"course 必填"}"""
            val type = ErrorType.fromId(a.string("error_type"))
            val id = repository.create(
                text = text,
                course = course,
                errorType = type.id,
                note = a.string("note") ?: ""
            )
            JsonObject().apply {
                addProperty("id", id)
                addProperty("course", course)
                addProperty("error_type", type.id)
                addProperty("due_in_days", 1)
            }.toString()
        }

        val scheduleReview = Tool(
            name = "schedule_review",
            description = "把某条错题的复习时间改到 N 天之后。",
            parameters = schema(
                mapOf(
                    "entry_id" to intProp("错题 id"),
                    "in_days" to intProp("几天后复习，默认 3")
                ),
                listOf("entry_id")
            ),
            isWrite = true,
            describe = { args ->
                val a = Args(args)
                "把错题 #${a.long("entry_id")} 的复习改到 ${a.int("in_days", 3)} 天后"
            }
        ) { args ->
            val a = Args(args)
            val id = a.long("entry_id") ?: return@Tool """{"error":"entry_id 必填"}"""
            val entry = repository.find(id) ?: return@Tool """{"error":"找不到该错题"}"""
            val updated = repository.reschedule(entry, a.int("in_days", 3))
            JsonObject().apply {
                addProperty("id", id)
                addProperty("due_at", dateFormat.format(Date(updated.dueAt ?: 0L)))
            }.toString()
        }

        val searchEntries = Tool(
            name = "search_entries",
            description = "按课程、错因或关键词搜索错题，返回摘要列表。",
            parameters = schema(
                mapOf(
                    "course" to strProp("课程过滤"),
                    "error_type" to strProp("错因过滤：careless / concept_gap / unseen_method"),
                    "keyword" to strProp("题目关键词"),
                    "limit" to intProp("最多返回几条，默认 10")
                ),
                emptyList()
            ),
            isWrite = false,
            describe = { args -> "搜索错题 ${Args(args).raw()}" }
        ) { args ->
            val a = Args(args)
            val list = repository.searchEntries(
                course = a.string("course"),
                errorType = a.string("error_type"),
                keyword = a.string("keyword"),
                limit = a.int("limit", 10)
            )
            val array = JsonArray()
            list.forEach { entry ->
                array.add(JsonObject().apply {
                    addProperty("id", entry.id)
                    addProperty("course", entry.course)
                    addProperty("error_type", entry.errorType)
                    addProperty("text", entry.text.take(80))
                    addProperty(
                        "due_at",
                        entry.dueAt?.let { dateFormat.format(Date(it)) } ?: "已归档"
                    )
                })
            }
            JsonObject().apply {
                addProperty("count", list.size)
                add("entries", array)
            }.toString()
        }

        val errorStats = Tool(
            name = "get_error_stats",
            description = "统计一段时间内各类错因的数量。",
            parameters = schema(
                mapOf("since_days" to intProp("统计最近几天，默认 30")),
                emptyList()
            ),
            isWrite = false,
            describe = { args -> "统计错因（最近 ${Args(args).int("since_days", 30)} 天）" }
        ) { args ->
            val days = Args(args).int("since_days", 30).coerceIn(1, 365)
            val since = System.currentTimeMillis() - days * 24L * 60L * 60L * 1000L
            val counts = repository.countByErrorType()
            val total = repository.totalCount()
            val recent = repository.countSince(since)
            JsonObject().apply {
                addProperty("total", total)
                addProperty("recent", recent)
                addProperty("since_days", days)
                val array = JsonArray()
                counts.forEach { row ->
                    array.add(JsonObject().apply {
                        addProperty("error_type", ErrorType.fromId(row.label).label)
                        addProperty("count", row.count)
                    })
                }
                add("breakdown", array)
            }.toString()
        }

        val exportSheet = Tool(
            name = "export_sheet",
            description = "把选中的错题导出成一张可打印的 A4 PDF。",
            parameters = schema(
                mapOf(
                    "course" to strProp("只导出该课程"),
                    "limit" to intProp("最多导出几条，默认 12")
                ),
                emptyList()
            ),
            isWrite = true,
            describe = { args ->
                val a = Args(args)
                "导出 A4 复习纸：课程=${a.string("course") ?: "全部"}，最多 ${a.int("limit", 12)} 条"
            }
        ) { args ->
            val a = Args(args)
            val limit = a.int("limit", 12).coerceIn(1, 40)
            val entries = repository.searchEntries(course = a.string("course"), limit = limit)
            if (entries.isEmpty()) return@Tool """{"error":"没有可导出的错题"}"""
            val file = sheetExporter.export(entries)
                ?: return@Tool """{"error":"导出失败"}"""
            JsonObject().apply {
                addProperty("count", entries.size)
                addProperty("file", file.name)
            }.toString()
        }

        return ToolRegistry(
            listOf(
                extractText,
                createEntry,
                scheduleReview,
                searchEntries,
                errorStats,
                exportSheet
            )
        )
    }

    private fun schema(props: Map<String, JsonObject>, required: List<String>): JsonObject =
        JsonObject().apply {
            addProperty("type", "object")
            add("properties", JsonObject().apply { props.forEach { (k, v) -> add(k, v) } })
            add("required", JsonArray().apply { required.forEach { add(it) } })
        }

    private fun strProp(desc: String): JsonObject = JsonObject().apply {
        addProperty("type", "string")
        addProperty("description", desc)
    }

    private fun intProp(desc: String): JsonObject = JsonObject().apply {
        addProperty("type", "integer")
        addProperty("description", desc)
    }

    fun isArchived(entry: com.zhengxu.snapreview.data.db.Entry) = entry.status == EntryStatus.ARCHIVED
}
