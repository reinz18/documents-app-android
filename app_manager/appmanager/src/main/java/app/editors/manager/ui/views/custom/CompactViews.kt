package app.editors.manager.ui.views.custom

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.AttributeSet
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.view.View
import android.transition.AutoTransition
import android.transition.TransitionManager
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import app.editors.manager.R

object CompactColors {
    private val labels = intArrayOf(R.string.compact_palette_system, R.string.compact_palette_blue,
        R.string.compact_palette_green, R.string.compact_palette_orange)
    fun preference(context: Context) = context.getSharedPreferences("compact_visuals", Context.MODE_PRIVATE)
    fun index(context: Context) = preference(context).getInt("palette", 0).coerceIn(0, 3)
    fun label(context: Context) = labels[index(context)]
    fun choose(context: Context) {
        androidx.appcompat.app.AlertDialog.Builder(context)
            .setTitle(R.string.compact_select_palette)
            .setSingleChoiceItems(labels.map { context.getString(it) }.toTypedArray(), index(context)) { dialog, which ->
                preference(context).edit().putInt("palette", which).apply()
                dialog.dismiss()
                var current = context
                while (current is android.content.ContextWrapper && current !is android.app.Activity) {
                    current = current.baseContext
                }
                (current as? android.app.Activity)?.recreate()
            }.setNegativeButton(android.R.string.cancel, null).show()
    }
    fun accent(context: Context, container: Boolean = false): Int {
        val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        val choices = if (container) {
            if (night) arrayOf("#2D405F", "#29483C", "#4D332D") else arrayOf("#DCE5FC", "#D4EADC", "#FCE0D1")
        } else {
            if (night) arrayOf("#B3C8F9", "#A2D8B4", "#FFC2A8") else arrayOf("#435F9B", "#286B4A", "#9B4C35")
        }
        val selection = index(context)
        return if (selection == 0) ContextCompat.getColor(context, if (container) R.color.compact_accent_container else R.color.compact_accent)
        else Color.parseColor(choices[selection - 1])
    }
}

private fun Context.dp(value: Int) = (value * resources.displayMetrics.density + .5f).toInt()
private fun rounded(color: Int, radius: Float) = GradientDrawable().apply { setColor(color); cornerRadius = radius }

class CompactBrandView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dp(16), 0, context.dp(16), 0)
        val accent = CompactColors.accent(context)
        val icon = ImageView(context).apply {
            setImageResource(R.drawable.ic_compact_document)
            setColorFilter(if (ColorUtils.calculateLuminance(accent) > .5) Color.BLACK else Color.WHITE)
            background = rounded(accent, context.dp(12).toFloat())
            setPadding(context.dp(7), context.dp(7), context.dp(7), context.dp(7))
        }
        addView(icon, LayoutParams(context.dp(35), context.dp(35)))
        val brand = TextView(context).apply {
            text = SpannableString(context.getString(R.string.dokumenku_brand_name)).apply {
                setSpan(ForegroundColorSpan(accent), 7, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            textSize = 26f
            setTextColor(ContextCompat.getColor(context, R.color.compact_primary_text))
            typeface = ResourcesCompat.getFont(context, R.font.dokumenku_brand)
            includeFontPadding = false
            maxLines = 1
        }
        addView(brand, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = context.dp(9) })
        addView(TextView(context).apply {
            text = "• " + context.getString(R.string.compact_offline)
            textSize = 11f
            typeface = ResourcesCompat.getFont(context, R.font.dokumenku_sans)
            setTextColor(ContextCompat.getColor(context, R.color.compact_secondary_text))
        }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    }
}

class CompactNavigationView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val tabs = listOf(
        Triple(R.id.menu_item_on_device, R.drawable.ic_compact_home, R.string.compact_home),
        Triple(R.id.menu_item_recent, R.drawable.ic_compact_clock, R.string.compact_recent),
        Triple(R.id.menu_item_settings, R.drawable.ic_compact_settings, R.string.compact_settings)
    )
    private var listener: ((Int) -> Boolean)? = null
    private var selection = R.id.menu_item_on_device
    var selectedItemId: Int
        get() = selection
        set(value) { if (listener?.invoke(value) != false) setSelectionSilently(value) }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(context.dp(3), context.dp(3), context.dp(3), context.dp(3))
        render()
    }
    fun setOnItemSelectedListener(callback: (Int) -> Boolean) { listener = callback }
    fun setSelectionSilently(id: Int) {
        if (selection != id && tabs.any { it.first == id }) {
            TransitionManager.beginDelayedTransition(this, AutoTransition().apply { duration = 180L })
            selection = id
            updateTabs()
        }
    }
    private fun render() {
        tabs.forEach { (id, icon, label) ->
            val tab = LinearLayout(context).apply {
                this.id = id
                gravity = Gravity.CENTER
                orientation = HORIZONTAL
                isFocusable = true
                contentDescription = context.getString(label)
                setOnClickListener { selectedItemId = id }
            }
            tab.addView(ImageView(context).apply { setImageResource(icon) }, LayoutParams(context.dp(22), context.dp(22)))
            tab.addView(TextView(context).apply {
                text = context.getString(label)
                textSize = 12f
                typeface = ResourcesCompat.getFont(context, R.font.dokumenku_sans)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                maxLines = 1
                includeFontPadding = false
            }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = context.dp(5) })
            addView(tab, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
        updateTabs()
    }

    private fun updateTabs() {
        tabs.forEachIndexed { index, (id, _, _) ->
            val tab = getChildAt(index) as LinearLayout
            val active = id == selection
            val tint = if (active) CompactColors.accent(context) else ContextCompat.getColor(context, R.color.compact_secondary_text)
            tab.isSelected = active
            tab.background = if (active) rounded(CompactColors.accent(context, true), context.dp(30).toFloat()) else null
            (tab.getChildAt(0) as ImageView).setColorFilter(tint)
            (tab.getChildAt(1) as TextView).apply {
                setTextColor(tint)
                visibility = if (active) View.VISIBLE else View.GONE
            }
            tab.layoutParams = LayoutParams(0, LayoutParams.MATCH_PARENT, if (active) 1.85f else 1f)
        }
    }
}
