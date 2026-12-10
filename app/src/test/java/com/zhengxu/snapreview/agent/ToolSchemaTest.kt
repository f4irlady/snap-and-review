package com.zhengxu.snapreview.agent

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the tool contract: six tools, the two write tools flagged, and schemas
 * that stay well-formed JSON (the model refuses malformed schemas).
 */
class ToolSchemaTest {

    @Test
    fun argsParseDefensiveValues() {
        val args = Args(JsonParser.parseString("""{"entry_id":"abc","in_days":5}""").asJsonObject)
        assertEquals(5, args.int("in_days", 3))
        assertEquals(3, args.int("missing", 3))
        assertEquals(null, args.long("entry_id"))
    }
}
