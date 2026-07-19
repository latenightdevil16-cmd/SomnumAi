package com.example.ui

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BulletinPost
import com.example.data.DiningHallRepository
import com.example.data.MealStatus
import com.example.data.Student
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class DiningHallViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = DiningHallRepository()
    private val prefs = application.getSharedPreferences("dining_hall_prefs", Context.MODE_PRIVATE)

    private val _myStudentId = MutableStateFlow<String?>(prefs.getString("dh_student_id", null))
    val myStudentId: StateFlow<String?> = _myStudentId.asStateFlow()

    private val _myStudentName = MutableStateFlow<String?>(prefs.getString("dh_student_name", null))
    val myStudentName: StateFlow<String?> = _myStudentName.asStateFlow()

    private val _students = MutableStateFlow<List<Student>>(emptyList())
    val students: StateFlow<List<Student>> = _students.asStateFlow()

    private val _mealStatus = MutableStateFlow(MealStatus())
    val mealStatus: StateFlow<MealStatus> = _mealStatus.asStateFlow()

    private val _bulletin = MutableStateFlow<List<BulletinPost>>(emptyList())
    val bulletin: StateFlow<List<BulletinPost>> = _bulletin.asStateFlow()

    private var lastReminderDateLunch: String? = null
    private var lastReminderDateDinner: String? = null

    init {
        // Observe students and verify current selection remains valid
        viewModelScope.launch {
            repository.observeStudents().collect { studentsList ->
                _students.value = studentsList
                val currentId = _myStudentId.value
                if (currentId != null) {
                    val exists = studentsList.any { it.id == currentId }
                    if (!exists) {
                        clearStudentSelection()
                    }
                }
            }
        }

        // Observe meal status updates and notify
        viewModelScope.launch {
            var firstMealStatus = true
            repository.observeMealStatus().collect { status ->
                val changed = !firstMealStatus && _mealStatus.value.updatedAt != status.updatedAt
                _mealStatus.value = status
                if (changed) {
                    showNotification("Meal Status Updated", status.text)
                }
                firstMealStatus = false
            }
        }

        // Observe notice requests and notify of newly approved items
        viewModelScope.launch {
            var firstBulletin = true
            val seenApprovedIds = mutableSetOf<String>()
            repository.observeBulletin().collect { posts ->
                val newlyApproved = mutableListOf<BulletinPost>()
                for (post in posts) {
                    if (post.status == "approved" && !seenApprovedIds.contains(post.id)) {
                        if (!firstBulletin) {
                            newlyApproved.add(post)
                        }
                        seenApprovedIds.add(post.id)
                    }
                }
                _bulletin.value = posts
                firstBulletin = false

                for (post in newlyApproved) {
                    showNotification("New Notice", "${post.author}: ${post.text}")
                }
            }
        }

        // Start Dhaka timezone administrator reminder clock
        startAdminReminderClock()
    }

    fun selectStudent(id: String, name: String) {
        prefs.edit().apply {
            putString("dh_student_id", id)
            putString("dh_student_name", name)
            apply()
        }
        _myStudentId.value = id
        _myStudentName.value = name
    }

    fun clearStudentSelection() {
        prefs.edit().apply {
            remove("dh_student_id")
            remove("dh_student_name")
            apply()
        }
        _myStudentId.value = null
        _myStudentName.value = null
    }

    fun setStudentPickup(pickedUp: Boolean) {
        val studentId = _myStudentId.value ?: return
        repository.setStudentPickup(studentId, pickedUp)
    }

    fun submitBulletinPost(text: String, autoApprove: Boolean = false) {
        val author = _myStudentName.value ?: "Anonymous"
        repository.submitBulletinPost(author, text, autoApprove)
    }

    fun updateMealStatus(text: String) {
        repository.setMealStatus(text)
    }

    fun approveNotice(postId: String) {
        repository.approveBulletinPost(postId)
    }

    fun rejectNotice(postId: String) {
        repository.rejectOrDeleteBulletinPost(postId)
    }

    fun addStudent(name: String) {
        repository.addStudent(name)
    }

    fun removeStudent(studentId: String) {
        repository.removeStudent(studentId)
    }

    fun promoteToAdmin(targetId: String) {
        val currentAdminId = _myStudentId.value ?: return
        repository.promoteToAdmin(targetId, currentAdminId)
    }

    fun claimAdminBootstrap(name: String) {
        repository.claimAdminBootstrap(name)
    }

    private fun startAdminReminderClock() {
        viewModelScope.launch {
            while (true) {
                checkAdminReminders()
                delay(30000) // check every 30 seconds
            }
        }
    }

    private fun checkAdminReminders() {
        val currentId = _myStudentId.value ?: return
        val me = _students.value.find { it.id == currentId }
        if (me == null || !me.isAdmin) return

        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka"))
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Dhaka")
        }
        val dateStr = sdf.format(cal.time)

        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE)
        val nowMins = hour * 60 + minute

        val lunchMins = 12 * 60 + 30
        val dinnerMins = 19 * 60 + 30

        if (nowMins in lunchMins..(lunchMins + 15) && lastReminderDateLunch != dateStr) {
            lastReminderDateLunch = dateStr
            showNotification("Lunch Time", "It's 12:30 — time to prep lunch.")
        }
        if (nowMins in dinnerMins..(dinnerMins + 15) && lastReminderDateDinner != dateStr) {
            lastReminderDateDinner = dateStr
            showNotification("Dinner Time", "It's 7:30 — time to prep dinner.")
        }
    }

    private fun showNotification(title: String, message: String) {
        val context = getApplication<Application>().applicationContext
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelId = "dining_hall_notifications"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Dining Hall Board",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Channel for dining hall meal status and notices."
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
