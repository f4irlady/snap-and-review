package com.zhengxu.snapreview.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.zhengxu.snapreview.R
import com.zhengxu.snapreview.SnapReviewApp
import com.zhengxu.snapreview.databinding.ActivityMainBinding
import com.zhengxu.snapreview.ui.agent.AgentFragment
import com.zhengxu.snapreview.ui.capture.CaptureFragment
import com.zhengxu.snapreview.ui.stats.StatsFragment
import com.zhengxu.snapreview.ui.today.TodayFragment

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        (application as SnapReviewApp).container.notificationHelper.ensureChannel()

        if (savedInstanceState == null) {
            showTab(TAG_CAPTURE)
        }

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_capture -> { showTab(TAG_CAPTURE); true }
                R.id.nav_today -> { showTab(TAG_TODAY); true }
                R.id.nav_stats -> { showTab(TAG_STATS); true }
                R.id.nav_agent -> { showTab(TAG_AGENT); true }
                else -> false
            }
        }

        requestNotificationPermission()
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getIntExtra(EXTRA_OPEN_TAB, -1) == TAB_TODAY) {
            binding.bottomNav.selectedItemId = R.id.nav_today
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    /** hide/show instead of replace, so the agent conversation survives tab switches. */
    private fun showTab(tag: String) {
        val manager = supportFragmentManager
        val transaction = manager.beginTransaction()
        manager.fragments.forEach { transaction.hide(it) }
        val existing = manager.findFragmentByTag(tag)
        if (existing != null) {
            transaction.show(existing)
        } else {
            transaction.add(R.id.fragmentContainer, createFragment(tag), tag)
        }
        transaction.commit()
    }

    private fun createFragment(tag: String): Fragment = when (tag) {
        TAG_TODAY -> TodayFragment()
        TAG_STATS -> StatsFragment()
        TAG_AGENT -> AgentFragment()
        else -> CaptureFragment()
    }

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_TODAY = 1

        private const val TAG_CAPTURE = "capture"
        private const val TAG_TODAY = "today"
        private const val TAG_STATS = "stats"
        private const val TAG_AGENT = "agent"
    }
}
