package com.goldenshine.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/**
 * The approvals list. One tap decides one row, and the row shows «تم» only when the server's own row
 * came back settled the way this tap asked. Every answer is kept against its own row id, so two taps
 * on two rows can never read each other's result.
 */
@Composable
fun AdminApprovalsScreen(
    load: suspend () -> List<ApprovalRow>,
    decide: suspend (String, Boolean) -> DecisionOutcome,
    onBack: () -> Unit,
) {
    var rows by remember { mutableStateOf<List<ApprovalRow>?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    val outcomes = remember { mutableStateMapOf<String, DecisionOutcome>() }
    val busy = remember { mutableStateMapOf<String, Boolean>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        try {
            rows = load()
        } catch (e: Exception) {
            loadError = e.message ?: "تعذر تحميل الطلبات"
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(GsAdmin.Bg)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(GsAdmin.Card).padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("رجوع", color = GsAdmin.BlueDark, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { onBack() })
            Spacer(Modifier.width(12.dp))
            Text("الموافقات", color = GsAdmin.Navy, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        }
        Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(GsAdmin.Gold))

        val list = rows
        when {
            loadError != null -> CenterNote(loadError!!)
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = GsAdmin.Navy)
            }
            list.isEmpty() -> CenterNote("مفيش طلبات مستنية")
            else -> LazyColumn(
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(list, key = { it.id }) { row ->
                    ApprovalCard(
                        row = row,
                        outcome = outcomes[row.id],
                        busy = busy[row.id] == true,
                        onDecide = { approve ->
                            busy[row.id] = true
                            scope.launch {
                                val result = runCatching { decide(row.id, approve) }
                                    .getOrElse { DecisionOutcome.REFUSED }
                                outcomes[row.id] = result
                                busy[row.id] = false
                                if (result == DecisionOutcome.APPLIED) {
                                    rows = rows?.filterNot { it.id == row.id }
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CenterNote(text: String) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(text, color = GsAdmin.Muted, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ApprovalCard(
    row: ApprovalRow,
    outcome: DecisionOutcome?,
    busy: Boolean,
    onDecide: (Boolean) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(GsAdmin.Card).padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(row.employeeName.ifBlank { "موظف" }, color = GsAdmin.Navy, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Text(kindLabel(row.kind), color = GsAdmin.BlueDark, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        val amount = row.amountPiasters
        Text(
            if (amount != null) "${formatPiasters(amount)} ج.م" else row.detail.ifBlank { "—" },
            color = GsAdmin.Ink,
            fontSize = 13.sp,
        )
        if (row.detail.isNotBlank() && amount != null) {
            Text(row.detail, color = GsAdmin.Muted, fontSize = 11.5.sp)
        }
        Spacer(Modifier.height(10.dp))
        val shown = outcome
        if (shown != null) {
            Text(outcomeText(shown), color = outcomeColor(shown), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DecisionButton("موافقة", GsAdmin.Success, enabled = !busy, Modifier.weight(1f)) { onDecide(true) }
            DecisionButton("رفض", GsAdmin.Danger, enabled = !busy, Modifier.weight(1f)) { onDecide(false) }
        }
    }
}

@Composable
private fun DecisionButton(text: String, color: Color, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (enabled) color else GsAdmin.Disabled)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

internal fun kindLabel(kind: String): String = when (kind) {
    "advance" -> "مصاريف"
    "material_request" -> "خامات"
    else -> kind.ifBlank { "طلب" }
}

internal fun trimAmount(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format(java.util.Locale.US, "%.2f", value)

/** The sentence for one tap's outcome. «تم» is reserved for the case the server's row confirms. */
internal fun outcomeText(outcome: DecisionOutcome): String = when (outcome) {
    DecisionOutcome.APPLIED -> "تم"
    DecisionOutcome.ALREADY_DECIDED -> "الطلب ده اتقرر من حد تاني"
    DecisionOutcome.NOT_FOUND -> "الطلب مش موجود خلاص"
    DecisionOutcome.REFUSED -> "السيرفر رفض العملية، ما اتغيرش حاجة"
}

internal fun outcomeColor(outcome: DecisionOutcome): Color = when (outcome) {
    DecisionOutcome.APPLIED -> GsAdmin.Success
    DecisionOutcome.ALREADY_DECIDED -> GsAdmin.Warning
    DecisionOutcome.NOT_FOUND -> GsAdmin.Muted
    DecisionOutcome.REFUSED -> GsAdmin.Danger
}
