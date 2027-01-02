package com.endroid.latch.engine

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/**
 * Second line of defence behind the watchdog alarm: a persisted periodic job that brings the monitor
 * back. Android 12+ only lets it start the service when battery optimization is off for Latch.
 */
class MonitorJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        LatchMonitorService.refresh(applicationContext)
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false

    companion object {
        private const val JOB_ID = 4201

        fun sync(context: Context, wanted: Boolean) {
            val js = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            try {
                if (!wanted) {
                    js.cancel(JOB_ID)
                } else if (js.getPendingJob(JOB_ID) == null) {
                    js.schedule(
                        JobInfo.Builder(JOB_ID, ComponentName(context, MonitorJobService::class.java))
                            .setPeriodic(15L * 60_000L)
                            .setPersisted(true)
                            .build(),
                    )
                }
            } catch (_: Exception) { }
        }
    }
}
