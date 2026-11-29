package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.CalculatorEngine
import com.example.core.InrFormatter
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassBorderDim
import com.example.ui.theme.GlassSurfaceSubtle
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianDeep
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorModalSheet(
    initialValue: String = "",
    onDismiss: () -> Unit,
    onConfirmAmount: ((String) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expression by remember { mutableStateOf(initialValue.filter { it.isDigit() || it == '.' }) }
    val eval = remember(expression) { CalculatorEngine.evaluate(expression) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianElevated,
        scrimColor = Color.Black.copy(alpha = 0.65f),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INR Calculator",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Offline Tool",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldMint
                )
            }

            Spacer(Modifier.height(12.dp))

            // Display Panel
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(GlassSurfaceSubtle)
                    .border(1.dp, GlassBorderBright, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = expression.ifEmpty { "0" },
                    fontFamily = JetBrainsMono,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.testTag("calc_expression_display")
                )
                Spacer(Modifier.height(6.dp))
                val previewText = when {
                    eval.error != null -> eval.error
                    eval.paise != null -> InrFormatter.format(eval.paise, showDecimals = eval.paise % 100L != 0L)
                    else -> "₹0"
                }
                Text(
                    text = previewText,
                    fontFamily = JetBrainsMono,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (eval.error != null) CoralRose else EmeraldMint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("calc_result_display")
                )
            }

            Spacer(Modifier.height(14.dp))

            val rows = listOf(
                listOf("C", "⌫", "%", "÷"),
                listOf("7", "8", "9", "×"),
                listOf("4", "5", "6", "-"),
                listOf("1", "2", "3", "+"),
                listOf("00", "0", ".", "=")
            )

            rows.forEach { rowKeys ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowKeys.forEach { key ->
                        val isOperator = key in listOf("÷", "×", "-", "+", "%")
                        val isEquals = key == "="
                        val isClear = key == "C" || key == "⌫"

                        val bgColor = when {
                            isEquals -> EmeraldMint
                            isOperator -> SapphireBlue.copy(alpha = 0.20f)
                            isClear -> CoralRose.copy(alpha = 0.16f)
                            else -> GlassSurfaceSubtle
                        }
                        val textColor = when {
                            isEquals -> ObsidianDeep
                            isOperator -> SapphireBlue
                            isClear -> CoralRose
                            else -> TextPrimary
                        }
                        val borderColor = when {
                            isEquals -> EmeraldMint
                            isOperator -> SapphireBlue.copy(alpha = 0.40f)
                            isClear -> CoralRose.copy(alpha = 0.35f)
                            else -> GlassBorderDim
                        }

                        Surface(
                            onClick = {
                                when (key) {
                                    "C" -> expression = ""
                                    "⌫" -> if (expression.isNotEmpty()) expression = expression.dropLast(1)
                                    "=" -> {
                                        val res = CalculatorEngine.evaluate(expression)
                                        if (res.value != null && res.error == null) {
                                            expression = CalculatorEngine.formatValue(res.value)
                                        }
                                    }
                                    else -> {
                                        val ops = setOf('+', '-', '×', '÷')
                                        val last = expression.lastOrNull()
                                        if (key.length == 1 && key[0] in ops && last != null && last in ops) {
                                            expression = expression.dropLast(1) + key
                                        } else {
                                            expression += key
                                        }
                                    }
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("calc_key_$key")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = key,
                                    fontFamily = JetBrainsMono,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }

            if (onConfirmAmount != null) {
                Spacer(Modifier.height(14.dp))
                val canUse = eval.error == null && (eval.paise ?: 0L) > 0L
                Button(
                    onClick = {
                        eval.value?.let { v ->
                            if (v > 0.0) {
                                onConfirmAmount(CalculatorEngine.formatValue(v))
                                onDismiss()
                            }
                        }
                    },
                    enabled = canUse,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberGold,
                        contentColor = ObsidianDeep,
                        disabledContainerColor = GlassSurfaceSubtle,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("calc_use_amount_btn")
                ) {
                    val label = if (canUse && eval.paise != null) {
                        "Use Amount (${InrFormatter.format(eval.paise)})"
                    } else {
                        "Enter an amount above ₹0"
                    }
                    Text(label, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}
