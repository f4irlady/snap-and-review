package com.zhengxu.snapreview.agent

import com.google.gson.JsonObject

class ToolRegistry(private val tools: List<Tool>) {

    private val byName: Map<String, Tool> = tools.associateBy { it.name }

    fun find(name: String): Tool? = byName[name]

    fun all(): List<Tool> = tools

    fun schemaNames(): List<String> = tools.map { it.name }

    companion object {
        fun obj(build: JsonObject.() -> Unit): JsonObject = JsonObject().apply(build)
    }
}
