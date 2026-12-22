package com.lessphone.launcher.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Process
import com.lessphone.launcher.data.model.AppUsageItem
import com.lessphone.launcher.data.model.DailyUsageSummary
import com.lessphone.launcher.data.model.WellbeingReport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class UsageStatsRepository(
    private val context: Context,
    private val appRepository: AppRepository
) {

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    suspend fun getWellbeingReport(): WellbeingReport = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) {
            return@withContext WellbeingReport(hasPermission = false)
        }
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return@withContext WellbeingReport(hasPermission = true)

        val now = System.currentTimeMillis()
        val todayStart = startOfDayMillis(0)
        val todayUsageMap = aggregateUsage(usm, todayStart, now)
        val myPkg = context.packageName

        val todayApps = todayUsageMap.entries
            .filter { (pkg, pair) -> pkg != myPkg && pair.first > 10_000L }
            .map { (pkg, pair) ->
                AppUsageItem(
                    packageName = pkg,
                    label = appRepository.getAppLabel(pkg),
                    durationMillis = pair.first,
                    lastTimeUsed = pair.second
                )
            }
            .sortedByDescending { it.durationMillis }

        val todayTotal = todayApps.sumOf { it.durationMillis }

        val dayFmt = SimpleDateFormat("EEE", Locale.getDefault())
        val weeklySummaries = (6 downTo 0).map { daysAgo ->
            val start = startOfDayMillis(-daysAgo)
            val end = if (daysAgo == 0) now else startOfDayMillis(-(daysAgo - 1))
            val map = aggregateUsage(usm, start, end)
            val total = map.entries
                .filter { it.key != myPkg }
                .sumOf { it.value.first }
            DailyUsageSummary(
                dateMillis = start,
                dayLabel = if (daysAgo == 0) "Today" else dayFmt.format(Date(start)),
                totalMillis = total
            )
        }

        WellbeingReport(
            hasPermission = true,
            todayTotalMillis = todayTotal,
            todayApps = todayApps,
            weeklySummaries = weeklySummaries,
            weeklyTotalMillis = weeklySummaries.sumOf { it.totalMillis }
        )
    }

    suspend fun getTodayUsageForPackage(packageName: String): Long = withContext(Dispatchers.IO) {
        if (!hasUsageStatsPermission()) return@withContext 0L
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return@withContext 0L
        val map = aggregateUsage(usm, startOfDayMillis(0), System.currentTimeMillis())
        map[packageName]?.first ?: 0L
    }

    private fun aggregateUsage(
        usm: UsageStatsManager,
        startMillis: Long,
        endMillis: Long
    ): Map<String, Pair<Long, Long>> {
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMillis, endMillis)
            ?: return emptyMap()
        val result = mutableMapOf<String, Pair<Long, Long>>()
        for (stat in stats) {
            val time = stat.totalTimeInForeground
            if (time <= 0L) continue
            val existing = result[stat.packageName]
            if (existing == null) {
                result[stat.packageName] = time to stat.lastTimeUsed
            } else {
                result[stat.packageName] = (existing.first + time) to maxOf(existing.second, stat.lastTimeUsed)
            }
        }
        return result
    }

    private fun startOfDayMillis(dayOffset: Int): Long {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }
}

