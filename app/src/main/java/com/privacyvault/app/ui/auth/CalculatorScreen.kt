package com.privacyvault.app.ui.auth

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.privacyvault.app.ui.util.appViewModel
import com.privacyvault.app.ui.util.findActivity
import com.privacyvault.app.ui.util.vaultApp
import java.math.BigDecimal
import java.math.RoundingMode

/** A small recursive-descent evaluator: + − × ÷ %, unary minus, decimals. */
object CalculatorEngine {
    fun evaluate(input: String): String? = try {
        val p = Parser(input.replace('×', '*').replace('÷', '/').replace('−', '-'))
        val v = p.expression()
        if (p.pos != p.s.length || v.isNaN() || v.isInfinite()) null else format(v)
    } catch (e: Exception) {
        null
    }

    private fun format(v: Double): String =
        BigDecimal(v).setScale(8, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

    private class Parser(val s: String) {
        var pos = 0

        fun expression(): Double {
            var v = term()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = term()
                v = if (op == '+') v + r else v - r
            }
            return v
        }

        private fun term(): Double {
            var v = factor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
                val op = s[pos++]
                val r = factor()
                if (op == '*') v *= r else {
                    if (r == 0.0) throw ArithmeticException("div0")
                    v /= r
                }
            }
            return v
        }

        private fun factor(): Double {
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -factor()
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("number expected")
            var v = s.substring(start, pos).toDouble()
            while (pos < s.length && s[pos] == '%') {
                pos++
                v /= 100.0
            }
            return v
        }
    }
}

private val KEY_ROWS = listOf(
    listOf("AC", "⌫", "%", "÷"),
    listOf("7", "8", "9", "×"),
    listOf("4", "5", "6", "−"),
    listOf("1", "2", "3", "+"),
    listOf("0", "00", ".", "=")
)
private const val OPERATORS = "+−×÷"

/**
 * A fully working calculator. Typing the secret PIN and pressing "=" unlocks the vault
 * (real PIN → real vault, decoy PIN → decoy vault). Long-press "AC" opens the PIN-reset dialog.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalculatorScreen() {
    val ctx = LocalContext.current
    val container = ctx.vaultApp().container
    val activity = ctx.findActivity()
    val vm = appViewModel<AuthViewModel>()
    var expr by remember { mutableStateOf("") }
    var showReset by remember { mutableStateOf(false) }

    val preview = remember(expr) {
        if (expr.any { it in OPERATORS || it == '%' }) CalculatorEngine.evaluate(expr) else null
    }

    fun press(key: String) {
        when (key) {
            "AC" -> expr = ""
            "⌫" -> expr = expr.dropLast(1)
            "=" -> {
                if (expr.isNotEmpty() && expr.all { it.isDigit() } && expr.length in 4..6) {
                    val r = vm.attempt(expr)
                    if (r is AuthResult.Wrong && r.captureIntruder && activity != null) {
                        container.intruder.capture(activity)
                    }
                    if (r !is AuthResult.Wrong) return
                }
                if (expr.isNotEmpty()) expr = CalculatorEngine.evaluate(expr) ?: ""
            }
            "." -> {
                val lastNumber = expr.takeLastWhile { it.isDigit() || it == '.' }
                if (!lastNumber.contains('.')) expr += if (lastNumber.isEmpty()) "0." else "."
            }
            "+", "−", "×", "÷" -> {
                if (expr.isEmpty()) {
                    if (key == "−") expr = "−"
                } else if (expr.last() in OPERATORS) {
                    if (expr.length > 1) expr = expr.dropLast(1) + key
                } else expr += key
            }
            "%" -> if (expr.isNotEmpty() && expr.last().isDigit()) expr += "%"
            else -> if (expr.length < 40) expr += key
        }
    }

    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Column(
            Modifier.weight(0.8f).fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Bottom
        ) {
            Text(
                preview?.let { "= $it" } ?: " ",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                expr.ifEmpty { "0" },
                fontSize = 48.sp,
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(Modifier.weight(1.5f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            KEY_ROWS.forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        val isOp = key.length == 1 && key in "+−×÷÷"
                        val bg = when {
                            key == "=" -> MaterialTheme.colorScheme.primary
                            isOp -> MaterialTheme.colorScheme.primaryContainer
                            key == "AC" || key == "⌫" || key == "%" -> MaterialTheme.colorScheme.secondaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                        val fg = when {
                            key == "=" -> MaterialTheme.colorScheme.onPrimary
                            isOp -> MaterialTheme.colorScheme.onPrimaryContainer
                            key == "AC" || key == "⌫" || key == "%" -> MaterialTheme.colorScheme.onSecondaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Box(
                            Modifier.weight(1f).fillMaxHeight()
                                .clip(RoundedCornerShape(24.dp))
                                .background(bg)
                                .combinedClickable(
                                    onClick = { press(key) },
                                    onLongClick = { if (key == "AC") showReset = true }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(key, fontSize = 26.sp, color = fg)
                        }
                    }
                }
            }
        }
    }
    if (showReset) RecoveryDialog(vm) { showReset = false }
}
