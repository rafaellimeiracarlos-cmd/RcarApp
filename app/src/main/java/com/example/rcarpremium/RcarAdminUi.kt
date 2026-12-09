package com.example.rcarpremium

import android.content.Context
import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.FrameLayout
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Componentes visuais compartilhados pelos módulos internos RH e Financeiro. */
object RcarAdminUi {
    val bg = Color.rgb(9, 11, 14)
    val surface = Color.rgb(23, 26, 31)
    val neutral = Color.rgb(33, 37, 44)
    val border = Color.rgb(54, 60, 68)
    val muted = Color.rgb(166, 174, 184)
    val orange = Color.rgb(243, 145, 58)
    val green = Color.rgb(111, 224, 158)
    val red = Color.rgb(255, 129, 129)
    val white = Color.rgb(248, 250, 252)

    fun dp(ctx: Context, value: Int) = (ctx.resources.displayMetrics.density * value).toInt()
    fun shape(ctx: Context, fill: Int, line: Int = border, radius: Int = 16): GradientDrawable = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(ctx, radius).toFloat(); setStroke(dp(ctx, 1), line)
    }
    fun col(ctx: Context) = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
    fun row(ctx: Context) = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
    fun lp(ctx: Context, top: Int = 0): LinearLayout.LayoutParams = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(ctx, top) }
    fun text(ctx: Context, label: String, size: Float = 13f, color: Int = white, bold: Boolean = false): TextView =
        TextView(ctx).apply {
            text = label; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    fun card(ctx: Context): LinearLayout = col(ctx).apply {
        setPadding(dp(ctx, 14), dp(ctx, 14), dp(ctx, 14), dp(ctx, 14))
        background = shape(ctx, surface)
    }
    fun button(ctx: Context, label: String, accent: Boolean = false, action: () -> Unit): Button =
        Button(ctx).apply {
            text = label; textSize = 13f; isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD; setTextColor(white)
            background = shape(ctx, if (accent) Color.rgb(126, 76, 33) else neutral,
                if (accent) Color.rgb(190, 124, 64) else border, 14)
            stateListAnimator = null; elevation = 0f
            minHeight = dp(ctx, 46); minimumHeight = dp(ctx, 46)
            setOnClickListener { action() }
        }
    fun spinner(ctx: Context, options: List<String>): Spinner = Spinner(ctx).apply {
        adapter = object : ArrayAdapter<String>(ctx, android.R.layout.simple_spinner_item, options) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
                styledOption(ctx, getItem(position).orEmpty(), false)
            override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
                styledOption(ctx, getItem(position).orEmpty(), true)
        }
        setPopupBackgroundDrawable(shape(ctx, surface, border, 12))
    }

    private fun styledOption(ctx: Context, value: String, dropdown: Boolean): TextView =
        text(ctx, value, 14f, white, true).apply {
            setPadding(dp(ctx, 14), dp(ctx, if (dropdown) 14 else 12), dp(ctx, 12), dp(ctx, if (dropdown) 14 else 12))
            background = shape(ctx, neutral, border, 12)
        }

    fun field(ctx: Context, hintText: String, inputTypeValue: Int = android.text.InputType.TYPE_CLASS_TEXT): EditText =
        EditText(ctx).apply {
            hint = hintText; inputType = inputTypeValue; textSize = 14f
            setTextColor(white); setHintTextColor(Color.rgb(162, 170, 183))
            background = shape(ctx, neutral)
            setPadding(dp(ctx, 13), dp(ctx, 12), dp(ctx, 13), dp(ctx, 12))
            minHeight = dp(ctx, 52)
        }

    /** Rodapé administrativo flutuante, com destinos restritos conforme a sessão. */
    fun page(activity: Activity, body: LinearLayout, active: String): FrameLayout {
        body.setPadding(dp(activity, 16), dp(activity, 18), dp(activity, 16), dp(activity, 112))
        val frame = FrameLayout(activity).apply { setBackgroundColor(bg) }
        frame.addView(scrollRoot(activity, body), FrameLayout.LayoutParams(-1, -1))
        val accent = when (active) {
            "RH" -> Color.rgb(47, 128, 237)
            "Financeiro" -> Color.rgb(83, 197, 138)
            else -> Color.rgb(176, 119, 65)
        }
        val footer = row(activity).apply {
            setPadding(dp(activity, 5), dp(activity, 5), dp(activity, 5), dp(activity, 5))
            background = shape(activity, Color.rgb(16, 19, 23), accent, 22)
            elevation = dp(activity, 12).toFloat()
        }
        val destinations = mutableListOf<Pair<String, Class<out Activity>>>("Painel" to MainActivityPainelInterno::class.java)
        if (RcarRhFinanceiroStore.permiteRh(activity)) destinations.add("RH" to MainActivityRh::class.java)
        if (RcarRhFinanceiroStore.permiteFinanceiro(activity)) destinations.add("Financeiro" to MainActivityFinanceiro::class.java)
        destinations.forEachIndexed { i, entry ->
            val b = button(activity, entry.first, active == entry.first) {
                if (active != entry.first) {
                    activity.startActivity(Intent(activity, entry.second))
                    activity.finish()
                }
            }
            b.textSize = 12f
            b.setTextColor(if (active == entry.first && active == "Financeiro") Color.rgb(6, 31, 18) else Color.WHITE)
            b.background = shape(activity,
                if (active == entry.first) accent else Color.rgb(30, 33, 38),
                if (active == entry.first) accent else Color.rgb(57, 65, 76), 16)
            footer.addView(b, LinearLayout.LayoutParams(0, dp(activity, 52), 1f).apply {
                if (i > 0) leftMargin = dp(activity, 5)
            })
        }
        frame.addView(footer, FrameLayout.LayoutParams(-1, dp(activity, 64), Gravity.BOTTOM).apply {
            leftMargin = dp(activity, 12); rightMargin = dp(activity, 12); bottomMargin = dp(activity, 10)
        })
        return frame
    }

    fun scrollRoot(ctx: Context, main: LinearLayout): ScrollView = ScrollView(ctx).apply {
        setBackgroundColor(bg); isFillViewport = true
        addView(main)
    }
}
