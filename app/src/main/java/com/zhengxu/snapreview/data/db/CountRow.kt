package com.zhengxu.snapreview.data.db

/** Projection used by the statistics queries. */
data class CountRow(
    val label: String,
    val count: Int
)
