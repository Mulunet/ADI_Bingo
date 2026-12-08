package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.BingoColumn
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.RobotoSlabFontFamily

@Composable
fun CallSheetDialog(
    drawnNumbers: Set<Int>,
    lastCalledNumber: Int? = null,
    maxTurns: Int = 75,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFF13182B),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("call_sheet_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.callSheetTitle,
                        fontFamily = RobotoSlabFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        color = CreamText
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = Color(0xFF9BA4C2), fontSize = 11.sp)) {
                                append("${strings.drawnLabel} ")
                            }
                            withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)) {
                                append("${drawnNumbers.size}")
                            }
                            withStyle(SpanStyle(color = Color(0xFF9BA4C2), fontSize = 11.sp)) {
                                append("/$maxTurns")
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BingoColumn.entries.forEach { col ->
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(col.color)
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = col.letter,
                                    fontFamily = RobotoSlabFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            for (num in col.min..col.max) {
                                val isDrawn = num in drawnNumbers
                                val isLast = num == lastCalledNumber
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(
                                            if (isDrawn) col.color else Color(0xFF22283E)
                                        )
                                        .border(
                                            width = if (isLast) 1.8.dp else 0.5.dp,
                                            color = when {
                                                isLast -> Color.White
                                                isDrawn -> col.color
                                                else -> Color.White.copy(alpha = 0.08f)
                                            },
                                            shape = RoundedCornerShape(5.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = num.toString(),
                                        fontSize = 11.sp,
                                        fontWeight = if (isDrawn) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isDrawn) Color.White else Color(0xFFA2ACC8),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF293253)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("call_sheet_close_button")
                ) {
                    Text(strings.close, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

