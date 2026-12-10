package com.zhengxu.snapreview.di

import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.zhengxu.snapreview.SnapReviewApp

/** Tiny factory so fragments can build ViewModels with constructor arguments (no Hilt). */
class VmFactory(private val creator: () -> ViewModel) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
}

val Fragment.appContainer: AppContainer
    get() = (requireActivity().application as SnapReviewApp).container
