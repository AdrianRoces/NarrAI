    package com.narrai.app.presentation.home

    import android.app.Application
    import androidx.lifecycle.AndroidViewModel
    import androidx.lifecycle.viewModelScope
    import com.narrai.app.data.local.prefs.ReminderManager
    import com.narrai.app.data.repository.WorkRepository
    import com.narrai.app.presentation.editor.model.CanvasWork
    import dagger.hilt.android.lifecycle.HiltViewModel
    import kotlinx.coroutines.flow.SharingStarted
    import kotlinx.coroutines.flow.StateFlow
    import kotlinx.coroutines.flow.map
    import kotlinx.coroutines.flow.stateIn
    import kotlinx.coroutines.launch
    import java.text.SimpleDateFormat
    import java.util.*
    import javax.inject.Inject

    data class StreakInfo(
        val currentStreak: Int = 0,
        val longestStreak: Int = 0,
        val totalDays: Int = 0,
        val totalEntries: Int = 0,
        val datesWithEntries: Set<String> = emptySet()
    )

    @HiltViewModel
    class DashboardViewModel @Inject constructor(
        private val repository: WorkRepository,
        application: Application
    ) : AndroidViewModel(application) {

        // ReminderManager used only to keep the streak cache fresh for BroadcastReceiver
        private val reminderManager = ReminderManager(application)

        val works: StateFlow<List<CanvasWork>> = repository.works
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val trashedWorks: StateFlow<List<com.narrai.app.data.repository.TrashedWork>> =
            repository.trashedWorks
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

        val streakInfo: StateFlow<StreakInfo> = repository.works
            .map { computeStreak(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreakInfo())

        init {
            viewModelScope.launch {
                repository.loadAll()
                repository.cleanOldTrash()
            }
            // Keep streak cache updated so DailyReminderReceiver has fresh data
            viewModelScope.launch {
                streakInfo.collect { info ->
                    reminderManager.updateStreakCache(info.currentStreak, info.totalEntries)
                }
            }
        }

        fun deleteWork(id: String) {
            viewModelScope.launch { repository.delete(id) }
        }

        fun restoreWork(id: String) {
            viewModelScope.launch {
                repository.restoreFromTrash(id)
                refreshWorks()
            }
        }

        fun permanentlyDeleteWork(id: String) {
            viewModelScope.launch {
                repository.permanentlyDelete(id)
                refreshWorks()
            }
        }

        fun emptyTrash() {
            viewModelScope.launch {
                repository.emptyTrash()
                refreshWorks()
            }
        }

        fun refreshWorks() {
            viewModelScope.launch { repository.loadAll() }
        }

        private fun computeStreak(works: List<CanvasWork>): StreakInfo {
            val fmt   = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val today = fmt.format(Date())

            val datesWithEntries: Set<String> = works
                .map { fmt.format(Date(it.createdAt)) }
                .toSet()

            val totalDays    = datesWithEntries.size
            val totalEntries = works.size

            val sortedDates = datesWithEntries
                .map { fmt.parse(it)!! }
                .sortedDescending()

            var currentStreak = 0
            val cal = Calendar.getInstance()
            cal.time = fmt.parse(today)!!

            for (date in sortedDates) {
                if (fmt.format(date) == fmt.format(cal.time)) {
                    currentStreak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else break
            }

            var longestStreak = 0
            var streak        = 1
            val sortedAsc     = sortedDates.sortedAscending()
            for (i in 1 until sortedAsc.size) {
                val diff = ((sortedAsc[i].time - sortedAsc[i - 1].time) / (1000L * 60 * 60 * 24)).toInt()
                if (diff == 1) {
                    streak++
                    if (streak > longestStreak) longestStreak = streak
                } else {
                    streak = 1
                }
            }
            if (sortedAsc.isNotEmpty() && longestStreak == 0) longestStreak = 1

            return StreakInfo(
                currentStreak    = currentStreak,
                longestStreak    = longestStreak,
                totalDays        = totalDays,
                totalEntries     = totalEntries,
                datesWithEntries = datesWithEntries
            )
        }

        private fun List<Date>.sortedAscending() = this.sortedWith(compareBy { it.time })
    }