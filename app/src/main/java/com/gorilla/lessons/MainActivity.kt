package com.gorilla.lessons

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        scheduleBackupRefresh(this)

        val text = TextView(this).apply {
            text = "Виджет «Уроки»\n\nНажми кнопку ниже или: долгий тап по рабочему столу → Виджеты → Уроки"
            textSize = 16f
            gravity = Gravity.CENTER
        }
        val button = Button(this).apply {
            this.text = "Добавить виджет на рабочий стол"
            setOnClickListener {
                val mgr = AppWidgetManager.getInstance(this@MainActivity)
                val provider = ComponentName(this@MainActivity, LessonWidgetReceiver::class.java)
                if (mgr.isRequestPinAppWidgetSupported) {
                    mgr.requestPinAppWidget(provider, null, null)
                } else {
                    Toast.makeText(
                        this@MainActivity,
                        "Лаунчер не поддерживает. Добавь вручную через список виджетов",
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            addView(text)
            addView(button)
        })
    }
}
