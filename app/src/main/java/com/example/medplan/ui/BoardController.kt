package com.example.medplan.ui

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.medplan.data.DayClock
import com.example.medplan.data.DoseItem
import com.example.medplan.data.MedPlanContract
import com.example.medplan.data.MedPlanStore
import com.example.medplan.data.Medicine
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class BoardController(context: Context) {
    private val app = context.applicationContext
    private val store = MedPlanStore(app)

    var doses by mutableStateOf<List<DoseItem>>(emptyList())
        private set
    var span by mutableStateOf<List<DoseItem>>(emptyList())
        private set
    var medicines by mutableStateOf<List<Medicine>>(emptyList())
        private set
    var now by mutableLongStateOf(System.currentTimeMillis())
        private set
    var selectedDate by mutableStateOf(LocalDate.now())
    var month by mutableStateOf(YearMonth.now())

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = reload()
        override fun onChange(selfChange: Boolean, uri: Uri?) = reload()
    }

    fun start() {
        app.contentResolver.registerContentObserver(MedPlanContract.BASE, true, observer)
        reload()
    }

    fun stop() {
        app.contentResolver.unregisterContentObserver(observer)
    }

    fun tick() {
        now = System.currentTimeMillis()
    }

    fun reload() {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val from = DayClock.startOfDay(today.minusDays(6), zone)
        val until = DayClock.startOfDay(DayClock.planEnd(today).plusDays(1), zone)
        span = store.dosesBetween(from, until)
        doses = span.filter { DayClock.dateOf(it.scheduledAt, zone) == today }
        medicines = store.medicines()
        now = System.currentTimeMillis()
    }
}
