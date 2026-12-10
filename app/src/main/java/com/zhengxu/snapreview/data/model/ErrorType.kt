package com.zhengxu.snapreview.data.model

import androidx.annotation.ColorRes
import com.zhengxu.snapreview.R

/**
 * The reason a question was answered wrongly. This is the first-class field of the app:
 * the organising unit is "why", not "which subject" (see proposal, Interface section).
 */
enum class ErrorType(val id: String, val label: String, @ColorRes val colorRes: Int) {
    CARELESS("careless", "粗心", R.color.careless),
    CONCEPT_GAP("concept_gap", "概念不清", R.color.concept_gap),
    UNSEEN_METHOD("unseen_method", "方法没见过", R.color.unseen_method);

    companion object {
        val DEFAULT: ErrorType = CARELESS

        fun fromId(id: String?): ErrorType =
            values().firstOrNull { it.id == id } ?: DEFAULT
    }
}
