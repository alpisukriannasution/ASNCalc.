/*
 * ASN Calc. — kalkulator Android, bagian dari ASN Suite (ASN Project).
 *
 * Copyright (C) 2026 Alpi Sukrian Nasution (modifikasi dan pengembangan baru)
 *
 * Berasal dari OpenCalc (https://github.com/clementwzk/OpenCalc),
 * Copyright (C) Darkempire78 dan kontributor OpenCalc, GPL-3.0,
 * dengan modifikasi oleh Alpi Sukrian Nasution.
 *
 * Program ini adalah perangkat lunak bebas: Anda dapat mendistribusikan dan/atau
 * memodifikasinya berdasarkan ketentuan GNU General Public License versi 3
 * sebagaimana diterbitkan oleh Free Software Foundation. Lihat berkas LICENSE.
 */

package com.asnproject.asncalc

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.widget.doOnTextChanged
import com.asnproject.asncalc.calculator.CalculationFlags
import com.asnproject.asncalc.calculator.Calculator
import com.asnproject.asncalc.calculator.parser.Expression
import com.asnproject.asncalc.calculator.parser.NumberFormatter
import com.asnproject.asncalc.ui.AsnSnack
import com.asnproject.asncalc.ui.CaretEditText
import com.asnproject.asncalc.ui.KeyPressFeedback
import com.asnproject.asncalc.ui.KeypadLayout
import com.asnproject.asncalc.ui.TextFit
import com.asnproject.asncalc.ui.applySystemBarPadding
import com.asnproject.asncalc.ui.enableDarkEdgeToEdge
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormatSymbols

class MainActivity : AppCompatActivity() {
    private class Evaluation(val value: BigDecimal, val flags: CalculationFlags)

    private lateinit var input: CaretEditText
    private lateinit var result: TextView
    private lateinit var inputFit: TextFit
    private lateinit var resultFit: TextFit

    // Di SDK 35 EditText.getText() bertipe Editable? meski sebenarnya tidak pernah null.
    private val inputText: Editable get() = input.text!!

    private val symbols = DecimalFormatSymbols.getInstance()
    private val decimalSeparator = symbols.decimalSeparator.toString()
    private val groupingSeparator = symbols.groupingSeparator.toString()

    private var isEqualLastAction = false
    private var isShowingError = false
    private var resultValue: String? = null

    private var colorAnimator: ValueAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        enableDarkEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        findViewById<View>(R.id.root).applySystemBarPadding(findViewById(R.id.keypad))

        input = findViewById(R.id.input)
        result = findViewById(R.id.result)
        input.showSoftInputOnFocus = false
        input.filters = arrayOf(InputFilter.LengthFilter(INPUT_LIMIT))
        // Sebelum API 29 kursor bawaan tidak dapat disamarkan, jadi disembunyikan; CaretEditText menggambar kursornya sendiri.
        input.isCursorVisible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        val res = resources
        inputFit = TextFit(input, res.getDimension(R.dimen.input_text_min), res.getDimension(R.dimen.input_text_max))
        resultFit = TextFit(result, res.getDimension(R.dimen.result_text_min), res.getDimension(R.dimen.result_text_max))

        setUpKeys()

        result.setOnLongClickListener {
            val value = resultValue
            if (value.isNullOrEmpty() || isShowingError) {
                false
            } else {
                copyToClipboard(value)
                true
            }
        }

        input.doOnTextChanged { _, _, _, _ ->
            updateResult()
            inputFit.fit()
        }
        result.doOnTextChanged { _, _, _, _ -> resultFit.fit() }

        input.requestFocus()
    }

    private fun setUpKeys() {
        val keypad = findViewById<KeypadLayout>(R.id.keypad)
        findViewById<TextView>(R.id.point).text = decimalSeparator

        val onClick = View.OnClickListener { onKey(it) }
        for (i in 0 until keypad.childCount) {
            val key = keypad.getChildAt(i)
            key.setOnClickListener(onClick)
            key.setOnTouchListener(KeyPressFeedback)
        }
        findViewById<View>(R.id.backspace).setOnLongClickListener {
            performHaptic(it)
            clearInput()
            true
        }
    }

    private fun onKey(view: View) {
        performHaptic(view)
        when (val tag = view.tag as String) {
            "clear" -> clearInput()
            "parens" -> onParentheses()
            "point" -> onPoint()
            "backspace" -> onBackspace()
            "equals" -> onEquals()
            "+", "-", "÷", "×", "%" -> onOperator(tag)
            else -> insert(tag)
        }
    }

    private fun performHaptic(view: View) {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 27) HapticFeedbackConstants.KEYBOARD_TAP
            else HapticFeedbackConstants.VIRTUAL_KEY
        )
    }

    private fun clearInput() {
        isEqualLastAction = false
        input.setText("")

        inputFit.resetNow()
        resultFit.resetNow()
        input.setCaretShown(true)
        setResultValue(null)
    }

    private fun insert(value: String) {
        val isDigit = value.length == 1 && value[0].isDigit()

        if (isEqualLastAction) {
            if (isDigit || value.startsWith(decimalSeparator) || value.startsWith("0")) {
                input.setText("")
            } else {
                input.setSelection(inputText.length)
            }
            isEqualLastAction = false
        }
        input.setCaretShown(true)

        val former = inputText.toString()
        val cursor = input.selectionStart.coerceIn(0, former.length)
        val left = former.substring(0, cursor)
        val right = former.substring(cursor)
        val raw = left + value + right

        val formatted = format(raw)
        if (formatted.length > INPUT_LIMIT) return
        input.setText(formatted)

        val desired = if (isDigit) {
            cursor + value.length + (formatted.length - raw.length)
        } else {
            format(left).length + value.length
        }
        input.setSelection(desired.coerceIn(0, inputText.length))
    }

    private fun onOperator(symbol: String) {
        val text = inputText
        val length = text.length

        if (length == 0) {
            if (symbol == "-") insert(symbol)
            return
        }

        val cursor = input.selectionStart.coerceIn(0, length)
        val next = if (length - cursor > 0) text[cursor].toString() else "0"
        val previous = if (cursor > 0) text[cursor - 1].toString() else "0"
        val beforePrevious = if (cursor > 1) text[cursor - 2].toString() else "0"

        val blocked = symbol == previous || symbol == next ||
            previous == decimalSeparator ||
            (previous == "(" && symbol != "-") ||
            (beforePrevious in OPERATORS && previous in OPERATORS)
        if (blocked) return

        if (previous.matches(OPERATOR_REGEX)) {
            val leftString = text.subSequence(0, cursor - 1).toString()
            val rightString = text.subSequence(cursor, length).toString()

            if (symbol == "-") {
                if (previous in "+-") {
                    input.setText(leftString + symbol + rightString)
                    input.setSelection(cursor)
                } else {
                    input.setText(leftString + previous + symbol + rightString)
                    input.setSelection(cursor + 1)
                }
            } else if (cursor > 1 && text[cursor - 2] != '(') {
                input.setText(leftString + symbol + rightString)
                input.setSelection(cursor)
            } else if (symbol == "+") {
                input.setText(leftString + rightString)
                input.setSelection(leftString.length)
            }
        } else if (next.matches(OPERATOR_AFTER_REGEX) && symbol != "%") {
            val leftString = text.subSequence(0, cursor).toString()
            val rightString = text.subSequence(cursor + 1, length).toString()

            if (cursor > 0 && previous != "(") {
                input.setText(leftString + symbol + rightString)
                input.setSelection(cursor + 1)
            } else if (symbol == "+") {
                input.setText(leftString + rightString)
                input.setSelection(leftString.length)
            }
        } else if (cursor > 0 || (next != "0" && symbol == "-")) {
            insert(symbol)
        }
    }

    private fun onPoint() {
        if (isEqualLastAction) {
            insert(ZERO + decimalSeparator)
            return
        }
        val text = inputText
        val cursor = input.selectionStart.coerceIn(0, text.length)

        fun isNumberChar(index: Int): Boolean {
            val char = text[index]
            val s = char.toString()
            return char.isDigit() || s == decimalSeparator || s == groupingSeparator
        }

        var start = cursor
        while (start > 0 && isNumberChar(start - 1)) start--
        var end = cursor
        while (end < text.length && isNumberChar(end)) end++

        if (decimalSeparator in text.substring(start, end)) return
        val startsNumber = cursor == 0 || !isNumberChar(cursor - 1)
        insert(if (startsNumber) ZERO + decimalSeparator else decimalSeparator)
    }

    private fun onParentheses() {
        val text = inputText.toString()
        val cursor = input.selectionStart.coerceIn(0, text.length)

        var open = 0
        var close = 0
        for (i in 0 until cursor) {
            if (text[i] == '(') open++
            if (text[i] == ')') close++
        }

        val nextIsOperator = cursor < text.length && text[cursor] in "×÷+-"
        val previous = if (cursor > 0) text[cursor - 1] else null
        val shouldOpen = !nextIsOperator &&
            (open == close || previous == '(' || (previous != null && previous in "×÷+-"))

        insert(if (shouldOpen) "(" else ")")
    }

    private fun onBackspace() {
        val text = inputText
        val length = text.length
        var cursor = input.selectionStart.coerceIn(0, length)

        if (isEqualLastAction) {
            cursor = length
            isEqualLastAction = false
            input.setCaretShown(true)
        }
        if (cursor == 0 || length == 0) return

        val leftPart = text.subSequence(0, cursor).toString()
        val rightPart = text.subSequence(cursor, length).toString()

        val leftWithoutSeparators = leftPart.replace(groupingSeparator, "")
        val removedSeparators = leftPart.length - leftWithoutSeparators.length
        val newValue = leftWithoutSeparators.dropLast(1) + rightPart
        val isDecimal = leftPart.last() == decimalSeparator[0]

        var rightSideSeparators = 0
        if (isDecimal) {
            var digitsOnRight = 0
            var index = cursor
            while (index < length && text[index].isDigit()) {
                index++
                digitsOnRight++
            }
            if (digitsOnRight > 3) rightSideSeparators = digitsOnRight / 3
        }

        val formatted = format(newValue)
        val offset = (formatted.length - newValue.length - rightSideSeparators).coerceAtLeast(0)

        input.setText(formatted)
        input.setSelection((cursor - 1 + offset - removedSeparators).coerceIn(0, inputText.length))
    }

    private fun format(expression: String): String =
        NumberFormatter.format(expression, decimalSeparator, groupingSeparator)

    private fun evaluate(calculation: String): Evaluation {
        val flags = CalculationFlags()
        val clean = Expression(flags).getCleanExpression(calculation, decimalSeparator, groupingSeparator)
        val value = if (flags.hasError) BigDecimal.ZERO else Calculator(flags).evaluate(clean)
        return Evaluation(value, flags)
    }

    private fun formatResult(value: BigDecimal): String {
        var rounded = value.setScale(PRECISION, RoundingMode.HALF_EVEN)
        if (rounded.signum() == 0) rounded = BigDecimal.ZERO
        var text = rounded.toPlainString()
        if (text.indexOf('.') >= 0) text = text.trimEnd('0').trimEnd('.')
        return format(text.replace(".", decimalSeparator))
    }

    private fun updateResult() {
        setErrorState(false)

        val calculation = inputText.toString()
        if (calculation.isEmpty()) {
            setResultValue(null)
            return
        }

        val evaluation = evaluate(calculation)
        if (evaluation.flags.hasError) {
            setResultValue(null)
        } else {
            val formatted = formatResult(evaluation.value)
            setResultValue(if (formatted != calculation) formatted else null)
        }
    }

    private fun onEquals() {
        val calculation = inputText.toString()
        if (calculation.isEmpty()) return

        val evaluation = evaluate(calculation)
        val flags = evaluation.flags

        if (!flags.hasError) {
            val formatted = formatResult(evaluation.value)
            if (formatted.length <= INPUT_LIMIT) {
                input.setText(formatted)
                input.setSelection(input.length())
                setResultValue(null)
                isEqualLastAction = true
                playResultCommitted()
                return
            }
            flags.overflow = true
        }

        val message = when {
            flags.syntaxError -> R.string.syntax_error
            flags.divisionByZero -> R.string.division_by_0
            else -> R.string.value_too_large
        }
        setErrorState(true)
        resultValue = null
        setResultText(getString(message))
        input.kick(CaretEditText.Kick.REJECT)
        performReject()
    }

    private fun setErrorState(error: Boolean) {
        if (error == isShowingError) return
        isShowingError = error
        val target = ContextCompat.getColor(this, if (error) R.color.asn_error else R.color.asn_text_secondary)
        colorAnimator?.cancel()
        if (result.text.isEmpty()) {
            result.setTextColor(target)
            return
        }
        colorAnimator = ValueAnimator.ofObject(ArgbEvaluator(), result.currentTextColor, target).apply {
            duration = 150L
            addUpdateListener { result.setTextColor(it.animatedValue as Int) }
            start()
        }
    }

    /** Menampilkan hasil sementara dengan awalan "= "; salinan ke papan klip tetap hanya angkanya. */
    private fun setResultValue(value: String?) {
        resultValue = value
        setResultText(if (value == null) "" else RESULT_PREFIX + value)
    }

    private fun setResultText(text: String) {
        val wasEmpty = result.text.isEmpty()
        if (result.text.toString() == text) return
        result.text = text
        result.animate().cancel()
        if (text.isNotEmpty() && wasEmpty) {
            result.alpha = 0f
            result.translationY = RESULT_RISE_DP * resources.displayMetrics.density
            result.animate().alpha(1f).translationY(0f)
                .setDuration(180L).setInterpolator(DecelerateInterpolator()).start()
            input.kick(CaretEditText.Kick.RESULT)
        } else {
            result.alpha = 1f
            result.translationY = 0f
        }
    }

    /** Hasil naik ke baris ekspresi dengan transisi singkat, kursor berdenyut lalu menutup. */
    private fun playResultCommitted() {
        input.animate().cancel()
        input.alpha = 0.35f
        input.translationY = COMMIT_RISE_DP * resources.displayMetrics.density
        input.animate().alpha(1f).translationY(0f)
            .setDuration(180L).setInterpolator(DecelerateInterpolator()).start()
        input.kick(CaretEditText.Kick.COMMIT)
        input.setCaretShown(false)
    }

    private fun performReject() {
        if (Build.VERSION.SDK_INT >= 30) {
            result.performHapticFeedback(HapticFeedbackConstants.REJECT)
        }
    }

    private fun copyToClipboard(text: CharSequence) {
        val manager = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        manager.setPrimaryClip(ClipData.newPlainText(getString(R.string.clip_label), text))
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            AsnSnack.show(this, R.string.result_copied)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_EQUAL_LAST, isEqualLastAction)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        isEqualLastAction = savedInstanceState.getBoolean(STATE_EQUAL_LAST)
        input.setCaretShown(!isEqualLastAction)
    }

    private companion object {
        const val STATE_EQUAL_LAST = "equal_last"
        const val INPUT_LIMIT = 500
        const val ZERO = "0"
        const val RESULT_RISE_DP = 6f
        const val COMMIT_RISE_DP = 10f
        const val PRECISION = 10
        const val RESULT_PREFIX = "= "
        const val OPERATORS = "+-÷×"
        val OPERATOR_REGEX = "[+\\-÷×]".toRegex()
        val OPERATOR_AFTER_REGEX = "[+\\-÷×%]".toRegex()
    }
}
