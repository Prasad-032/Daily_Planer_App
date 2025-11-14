package com.example.dailyplannerapp

import android.Manifest
import android.R
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager // Required for permission check
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresPermission
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
// Unused imports for getValue and setValue are removed.
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.example.dailyplannerapp.ui.theme.DailyPlannerAppTheme
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

// Function to check and request the overlay permission
fun checkAndRequestOverlayPermission(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(context)) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}")
        )
        context.startActivity(intent)
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // **FIX 2: Add runtime check for POST_NOTIFICATIONS permission**
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        // Create the notification channel required for Android 8.0+
        val channelId = "task_reminder_channel"
        val channelName = "Task Reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_HIGH)
            channel.description = "Channel for task reminder notifications"
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            channel.setSound(defaultSoundUri, null)
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
        setContent {
            DailyPlannerAppTheme {
                TaskListScreen(context = this)
            }
        }
    }
}

// loadTasks and saveTasks functions remain unchanged
private fun loadTasks(context: Context): List<Map<String, Any>> {
    val prefs = context.getSharedPreferences("planner_prefs", Context.MODE_PRIVATE)
    val jsonString = prefs.getString("tasks", null) ?: return emptyList()
    val tasks = mutableListOf<Map<String, Any>>()
    val jsonArray = JSONArray(jsonString)
    for (i in 0 until jsonArray.length()) {
        val jsonObject = jsonArray.getJSONObject(i)
        tasks.add(
            mapOf(
                "title" to jsonObject.getString("title"),
                "description" to jsonObject.getString("description"),
                "time" to jsonObject.getString("time"),
                "done" to jsonObject.getBoolean("done")
            )
        )
    }
    return tasks
}

private fun saveTasks(context: Context, tasks: List<Map<String, Any>>) {
    val prefs = context.getSharedPreferences("planner_prefs", Context.MODE_PRIVATE)
    val jsonArray = JSONArray()
    tasks.forEach { task ->
        val jsonObject = JSONObject()
        jsonObject.put("title", task["title"])
        jsonObject.put("description", task["description"])
        jsonObject.put("time", task["time"])
        jsonObject.put("done", task["done"])
        jsonArray.put(jsonObject)
    }
    prefs.edit { putString("tasks", jsonArray.toString()) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskListScreen(context: Context) {
    var tasks by remember { mutableStateOf(loadTasks(context)) }
    var showDialog by remember { mutableStateOf(false) }

    var hasOverlayPermission by remember {
        mutableStateOf(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(context) else true)
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showDialog = true }) { Text("+") }
        },
        topBar = {
            TopAppBar(title = { Text("Daily Planner") })
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (!hasOverlayPermission) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Permission to draw over other apps is required for full-screen alerts.", modifier = Modifier.weight(1f))
                        Button(onClick = {
                            checkAndRequestOverlayPermission(context)
                            hasOverlayPermission = true
                        }) {
                            Text("Grant")
                        }
                    }
                }
            }

            if (tasks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No tasks yet. Tap + to add one.")
                }
            } else {
                LazyColumn(modifier = Modifier.padding(horizontal = 16.dp)) {
                    itemsIndexed(tasks) { index, task ->
                        val title = task["title"] as String
                        val description = task["description"] as String
                        val time = task["time"] as String
                        val done = task["done"] as Boolean

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (description.isNotEmpty()) {
                                    Text(
                                        text = description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                    )
                                }
                                if (time.isNotEmpty()) {
                                    Text(text = "Reminder: $time", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    TextButton(onClick = {
                                        tasks = tasks.toMutableList().also {
                                            it[index] = it[index].toMutableMap().apply {
                                                this["done"] = !(this["done"] as Boolean)
                                            }
                                        }
                                        saveTasks(context, tasks)
                                    }) { Text(if (done) "Undo" else "Done") }
                                    TextButton(onClick = {
                                        tasks = tasks.toMutableList().also { it.removeAt(index) }
                                        saveTasks(context, tasks)
                                    }) { Text("Delete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddTaskDialog(
            context = context,
            onDismiss = { showDialog = false },
            onAdd = { newTask ->
                val taskWithStatus = newTask + ("done" to false)
                tasks = tasks + taskWithStatus
                saveTasks(context, tasks)
                showDialog = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTaskDialog(
    context: Context,
    onDismiss: () -> Unit,
    onAdd: (Map<String, String>) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var reminderTime by remember { mutableStateOf("") }
    var enableReminder by remember { mutableStateOf(true) }

    val calendar = Calendar.getInstance()
    val datePickerDialog = DatePickerDialog(
        context,
        { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            val sdf = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            reminderTime = sdf.format(calendar.time)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    )

    val timePickerDialog = TimePickerDialog(
        context,
        { _, hourOfDay, minute ->
            calendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
            calendar.set(Calendar.MINUTE, minute)
            val sdf = SimpleDateFormat("MMM d, yyyy hh:mm a", Locale.getDefault())
            reminderTime = sdf.format(calendar.time)
        },
        calendar.get(Calendar.HOUR_OF_DAY),
        calendar.get(Calendar.MINUTE),
        false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotEmpty()) {
                    val timeToSave = if (enableReminder) reminderTime else ""
                    onAdd(mapOf("title" to title, "description" to description, "time" to timeToSave))

                    if (enableReminder && reminderTime.isNotBlank()) {
                        try {
                            val sdf = SimpleDateFormat("MMM d, yyyy hh:mm a", Locale.getDefault())
                            val reminderCalendar = Calendar.getInstance().apply {
                                time = sdf.parse(reminderTime) ?: Date()
                            }
                            if (reminderCalendar.timeInMillis > System.currentTimeMillis()) {
                                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

                                // **FIX 1: Add check for canScheduleExactAlarms()**
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    if (!alarmManager.canScheduleExactAlarms()) {
                                        // Ask user to allow exact alarms
                                        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                                        intent.data = Uri.parse("package:${context.packageName}")
                                        context.startActivity(intent)
                                        return@TextButton // Exit without setting the alarm
                                    }
                                }

                                val intent = Intent(context, ReminderReceiver::class.java).apply {
                                    putExtra("task_title", title)
                                }
                                val pendingIntent = PendingIntent.getBroadcast(
                                    context,
                                    System.currentTimeMillis().toInt(),
                                    intent,
                                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                                )
                                alarmManager.setExact(
                                    AlarmManager.RTC_WAKEUP,
                                    reminderCalendar.timeInMillis,
                                    pendingIntent
                                )
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        title = { Text("Add New Task") },
        text = {
            Column {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Title") })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") })
                Spacer(modifier = Modifier.height(16.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Reminder", modifier = Modifier.weight(1f))
                    Switch(
                        checked = enableReminder,
                        onCheckedChange = { enableReminder = it }
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))

                if (enableReminder) {
                    Text("Reminder Time: ${reminderTime.ifBlank { "None" }}")
                    Spacer(modifier = Modifier.height(8.dp))
                    Row {
                        Button(onClick = { datePickerDialog.show() }) {
                            Text("Set Date")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(onClick = { timePickerDialog.show() }) {
                            Text("Set Time")
                        }
                    }
                }
            }
        }
    )
}

// The top-level receiver class is correctly placed at the end of the file
class ReminderReceiver : BroadcastReceiver() {
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onReceive(context: Context, intent: Intent) {
        val taskTitle = intent.getStringExtra("task_title") ?: "Task Reminder"

        val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, "task_reminder_channel")
            .setContentTitle("Reminder")
            .setContentText("Don't forget: $taskTitle")
            .setSmallIcon(R.drawable.ic_popup_reminder)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(defaultSoundUri)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(System.currentTimeMillis().toInt(), notification)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
