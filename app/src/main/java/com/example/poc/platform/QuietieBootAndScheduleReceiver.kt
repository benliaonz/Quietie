package com.example.poc.platform

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reconciles active Quietie schedules and expired Quick Quiet manual overrides
 * across boot, time change, timezone change, and inexact alarm triggers.
 */
class QuietieBootAndScheduleReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = QuietiePocCoordinator(context)
                coordinator.reconcileSchedulesAndOverride()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_SCHEDULE_RECONCILE = "com.aistudio.quietie.ACTION_SCHEDULE_RECONCILE"

        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            ACTION_SCHEDULE_RECONCILE,
        )
    }
}
