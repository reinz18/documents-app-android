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
import android.animation.ValueAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.RippleDrawable
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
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

/**
 * A continuous expanding navigation bar. The label width, weight, color and
 * selected shape share the same progress value, so nothing snaps on selection.
 */
class CompactNavigationView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val tabs = listOf(
        Triple(R.id.menu_item_on_device, R.drawable.ic_compact_home, R.string.compact_home),
        Triple(R.id.menu_item_recent, R.drawable.ic_compact_clock, R.string.compact_recent),
        Triple(R.id.menu_item_settings, R.drawable.ic_compact_settings, R.string.compact_settings)
    )
    private data class TabView(
        val root: LinearLayout,
        val icon: ImageView,
        val labelContainer: FrameLayout,
        val label: TextView,
        val indicator: GradientDrawable,
        val fullLabelWidth: Int
    )
    private val items = mutableListOf<TabView>()
    private val progress = floatArrayOf(1f, 0f, 0f)
    private val accent = CompactColors.accent(context)
    private val accentContainer = CompactColors.accent(context, true)
    private val muted = ContextCompat.getColor(context, R.color.compact_secondary_text)
    private var animator: ValueAnimator? = null
    private var listener: ((Int) -> Boolean)? = null
    private var selection = R.id.menu_item_on_device
    var selectedItemId: Int
        get() = selection
        set(value) { if (tabs.any { it.first == value } && listener?.invoke(value) != false) setSelectionSilently(value) }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(context.dp(3), context.dp(3), context.dp(3), context.dp(3))
        render()
        applyProgress()
    }

    fun setOnItemSelectedListener(callback: (Int) -> Boolean) { listener = callback }

    fun setSelectionSilently(id: Int, animate: Boolean = true) {
        if (selection == id || tabs.none { it.first == id }) return
        animator?.cancel()
        selection = id
        items.forEachIndexed { i, item -> item.root.isSelected = tabs[i].first == selection }
        val initial = progress.copyOf()
        val target = FloatArray(tabs.size) { if (tabs[it].first == id) 1f else 0f }
        val motionEnabled = android.os.Build.VERSION.SDK_INT < 26 || ValueAnimator.areAnimatorsEnabled()
        if (!animate || !isLaidOut || !motionEnabled) {
            target.copyInto(progress)
            applyProgress()
            return
        }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 285L
            interpolator = PathInterpolator(.2f, 0f, 0f, 1f)
            addUpdateListener { animation ->
                val fraction = animation.animatedValue as Float
                for (i in progress.indices) progress[i] = initial[i] + (target[i] - initial[i]) * fraction
                applyProgress()
            }
            start()
        }
    }

    private fun render() {
        tabs.forEach { (id, iconRes, title) ->
            val indicator = rounded(accentContainer, context.dp(30).toFloat())
            val tab = LinearLayout(context).apply {
                this.id = id
                gravity = Gravity.CENTER
                orientation = HORIZONTAL
                isFocusable = true
                contentDescription = context.getString(title)
                background = RippleDrawable(
                    ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 30)),
                    indicator, rounded(Color.WHITE, context.dp(30).toFloat())
                )
                setOnClickListener { selectedItemId = id }
            }
            val icon = ImageView(context).apply {
                setImageResource(iconRes)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            val label = TextView(context).apply {
                text = context.getString(title)
                textSize = 12f
                typeface = ResourcesCompat.getFont(context, R.font.dokumenku_sans)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                isSingleLine = true
                includeFontPadding = false
                gravity = Gravity.CENTER_VERTICAL
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            label.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
            val labelWidth = label.measuredWidth
            val labelContainer = FrameLayout(context).apply {
                clipChildren = true
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                addView(label, FrameLayout.LayoutParams(labelWidth, LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
            }
            tab.addView(icon, LayoutParams(context.dp(22), context.dp(22)))
            tab.addView(labelContainer, LayoutParams(0, LayoutParams.WRAP_CONTENT))
            addView(tab, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
            tab.isSelected = id == selection
            items += TabView(tab, icon, labelContainer, label, indicator, labelWidth)
        }
    }

    private fun applyProgress() {
        items.forEachIndexed { i, item ->
            val f = progress[i].coerceIn(0f, 1f)
            val tint = ColorUtils.blendARGB(muted, accent, f)
            val tabParams = item.root.layoutParams as LayoutParams
            val newWeight = 1f + 1.25f * f
            if (tabParams.weight != newWeight) {
                tabParams.weight = newWeight
                item.root.layoutParams = tabParams
            }
            val labelParams = item.labelContainer.layoutParams as LayoutParams
            val labelWidth = (item.fullLabelWidth * f).toInt()
            val startMargin = (context.dp(5) * f).toInt()
            if (labelParams.width != labelWidth || labelParams.marginStart != startMargin) {
                labelParams.width = labelWidth
                labelParams.marginStart = startMargin
                item.labelContainer.layoutParams = labelParams
            }
            item.indicator.setColor(ColorUtils.setAlphaComponent(accentContainer, (255 * f).toInt()))
            item.icon.setColorFilter(tint)
            item.icon.scaleX = 1f + .06f * f
            item.icon.scaleY = 1f + .06f * f
            item.label.setTextColor(tint)
            item.label.alpha = f
        }
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        for (i in progress.indices) progress[i] = if (tabs[i].first == selection) 1f else 0f
        applyProgress()
        super.onDetachedFromWindow()
    }
}
