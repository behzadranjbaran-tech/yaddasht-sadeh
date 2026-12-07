package com.example.yaddashtsadeh

import android.app.Activity
import android.os.Bundle
import android.content.ContentValues
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.graphics.Typeface
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

private const val EMAIL_TO = "behzad.ranjbaran@gmail.com"

class NotesDb(context: android.content.Context) :
    SQLiteOpenHelper(context, "notes.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, body TEXT NOT NULL, created TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun add(body: String) {
        val values = ContentValues().apply {
            put("body", body)
            put("created", java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date()))
        }
        writableDatabase.insert("notes", null, values)
    }

    fun all(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery("SELECT body, created FROM notes ORDER BY id DESC", null).use { c ->
            while (c.moveToNext()) result.add(c.getString(0) to c.getString(1))
        }
        return result
    }

    fun clear() { writableDatabase.delete("notes", null, null) }
}

class MainActivity : Activity() {
    private lateinit var db: NotesDb
    private lateinit var input: EditText
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        db = NotesDb(this)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 20)
            layoutParams = ViewGroup.LayoutParams(-1, -1)
        }
        val title = TextView(this).apply {
            text = "یادداشت ساده"
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        val info = TextView(this).apply {
            text = "متن را در این برنامه وارد کنید؛ نوشته‌ها فقط روی همین گوشی ذخیره می‌شوند."
            textSize = 14f
            setPadding(0, 12, 0, 14)
        }
        input = EditText(this).apply {
            hint = "متن یادداشت..."
            minLines = 3
            gravity = Gravity.TOP
            setTextIsSelectable(true)
        }
        val save = Button(this).apply { text = "ذخیره یادداشت" }
        val send = Button(this).apply { text = "ارسال یادداشت‌ها به ایمیل" }
        val clear = Button(this).apply { text = "حذف همه یادداشت‌ها" }
        val heading = TextView(this).apply {
            text = "یادداشت‌های ذخیره‌شده"
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 12, 0, 6)
        }
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = ScrollView(this).apply { addView(list) }

        save.setOnClickListener {
            val text = input.text.toString().trim()
            if (text.isEmpty()) {
                Toast.makeText(this, "ابتدا متنی وارد کنید.", Toast.LENGTH_SHORT).show()
            } else {
                db.add(text)
                input.setText("")
                refresh()
                Toast.makeText(this, "ذخیره شد.", Toast.LENGTH_SHORT).show()
            }
        }
        send.setOnClickListener { sendEmail() }
        clear.setOnClickListener {
            db.clear()
            refresh()
            Toast.makeText(this, "همه یادداشت‌ها حذف شدند.", Toast.LENGTH_SHORT).show()
        }

        page.addView(title)
        page.addView(info)
        page.addView(input, LinearLayout.LayoutParams(-1, 0, 1f).apply { weight = 0f; height = dp(120) })
        page.addView(save)
        page.addView(send)
        page.addView(clear)
        page.addView(heading)
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(page)
        refresh()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun refresh() {
        list.removeAllViews()
        val notes = db.all()
        if (notes.isEmpty()) {
            list.addView(TextView(this).apply {
                text = "هنوز یادداشتی ذخیره نشده است."
                textSize = 14f
                setPadding(0, 12, 0, 12)
            })
        }
        notes.forEachIndexed { index, note ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(12, 10, 12, 10)
                setBackgroundColor(0xFFF1F1F1.toInt())
            }
            card.addView(TextView(this).apply {
                text = note.first
                textSize = 16f
                setTextIsSelectable(true)
            })
            card.addView(TextView(this).apply {
                text = note.second
                textSize = 12f
                setPadding(0, 6, 0, 0)
            })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            })
        }
    }

    private fun sendEmail() {
        val notes = db.all()
        if (notes.isEmpty()) {
            Toast.makeText(this, "چیزی برای ارسال وجود ندارد.", Toast.LENGTH_SHORT).show()
            return
        }
        val body = notes.joinToString("\n\n--------------------\n\n") {
            "${it.second}\n${it.first}"
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_EMAIL, arrayOf(EMAIL_TO))
            putExtra(Intent.EXTRA_SUBJECT, "یادداشت‌های ذخیره‌شده")
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            startActivity(Intent.createChooser(intent, "ارسال با برنامه ایمیل"))
        } catch (_: Exception) {
            Toast.makeText(this, "برنامه ایمیل روی گوشی پیدا نشد.", Toast.LENGTH_LONG).show()
        }
    }
}
