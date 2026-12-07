package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.CreamText
import com.example.ui.theme.DeepRoyalViolet
import com.example.ui.theme.WarmWheat
import kotlinx.coroutines.delay

@Composable
fun WinPatternsPreview(
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            tick++
        }
    }

    val activeRow = tick % 5
    val activeCol = tick % 5
    val diagPhase = tick % 3

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DeepRoyalViolet.copy(alpha = 0.72f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PatternMiniGrid(
                label = strings.patternRows,
                isHighlighted = { r, _ -> r == activeRow }
            )
            PatternMiniGrid(
                label = strings.patternCols,
                isHighlighted = { _, c -> c == activeCol }
            )
            PatternMiniGrid(
                label = when (diagPhase) {
                    0 -> strings.patternDiagLeft
                    1 -> strings.patternDiagRight
                    else -> strings.patternCorners
                },
                isHighlighted = { r, c ->
                    when (diagPhase) {
                        0 -> r == c
                        1 -> r + c == 4
                        else -> (r == 0 || r == 4) && (c == 0 || c == 4)
                    }
                }
            )
        }
    }
}

@Composable
private fun PatternMiniGrid(
    label: String,
    isHighlighted: (row: Int, col: Int) -> Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Column(
            modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
        ) {
            for (r in 0 until 5) {
                Row {
                    for (c in 0 until 5) {
                        val lit = isHighlighted(r, c)
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(if (lit) WarmWheat else Color.White.copy(alpha = 0.12f))
                                .border(0.4.dp, Color.White.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CreamText.copy(alpha = 0.9f)
        )
    }
}
