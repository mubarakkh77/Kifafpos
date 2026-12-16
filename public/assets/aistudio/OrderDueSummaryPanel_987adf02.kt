package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.OrderEntity
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.KifafColors
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.util.DueDateUtils
import com.example.util.DueUrgency
import com.example.util.OrderDueInfo
import com.example.util.OrderProgressStats

@Composable
fun OrderProgressSummaryRow(
    stats: OrderProgressStats,
    onClickCompleted: (() -> Unit)? = null,
    onClickPending: (() -> Unit)? = null,
    onClickDueSoon: (() -> Unit)? = null
) {
    val kc = LocalKifafColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_progress_summary_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SummaryStatBox(
            label = "Total Orders",
            value = stats.totalOrders.toString(),
            accentColor = kc.textPrimary,
            bgColor = kc.cardBg,
            borderColor = kc.sandBorder,
            modifier = Modifier.weight(1f).testTag("summary_total_orders")
        )
        SummaryStatBox(
            label = "Completed",
            value = stats.completedOrders.toString(),
            accentColor = kc.emerald,
            bgColor = kc.emeraldSoft,
            borderColor = kc.emerald.copy(alpha = 0.45f),
            onClick = onClickCompleted,
            modifier = Modifier.weight(1f).testTag("summary_completed_orders")
        )
        SummaryStatBox(
            label = "Pending",
            value = stats.pendingOrders.toString(),
            accentColor = kc.blue,
            bgColor = kc.cardBg,
            borderColor = kc.sandBorder,
            onClick = onClickPending,
            modifier = Modifier.weight(1f).testTag("summary_pending_orders")
        )
        SummaryStatBox(
            label = "Due ≤3 Days",
            value = stats.nearDueThreeDayOrders.size.toString(),
            accentColor = if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimson else kc.amber,
            bgColor = if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimsonSoft else kc.amberSoft,
            borderColor = if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimson.copy(alpha = 0.5f) else BurnishedGold,
            onClick = onClickDueSoon,
            modifier = Modifier.weight(1f).testTag("summary_near_due_orders")
        )
    }
}

@Composable
fun WorkshopProgressSummaryRow(
    stats: OrderProgressStats,
    onClickPendingCutting: (() -> Unit)? = null,
    onClickProcessing: (() -> Unit)? = null,
    onClickReady: (() -> Unit)? = null,
    onClickDueSoon: (() -> Unit)? = null
) {
    val kc = LocalKifafColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workshop_progress_summary_row"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryStatBox(
                label = "Pending (Cut)",
                value = stats.inCuttingCount.toString(),
                accentColor = kc.blue,
                bgColor = kc.cardBg,
                borderColor = kc.sandBorder,
                onClick = onClickPendingCutting,
                modifier = Modifier.weight(1f).testTag("kot_summary_pending")
            )
            SummaryStatBox(
                label = "Processing",
                value = stats.inStitchingCount.toString(),
                accentColor = kc.amber,
                bgColor = kc.amberSoft,
                borderColor = BurnishedGold,
                onClick = onClickProcessing,
                modifier = Modifier.weight(1f).testTag("kot_summary_processing")
            )
            SummaryStatBox(
                label = "Ready / Done",
                value = "${stats.readyCount + stats.completedOrders}",
                accentColor = kc.emerald,
                bgColor = kc.emeraldSoft,
                borderColor = kc.emerald.copy(alpha = 0.45f),
                onClick = onClickReady,
                modifier = Modifier.weight(1f).testTag("kot_summary_ready")
            )
            SummaryStatBox(
                label = "Due ≤3 Days",
                value = stats.nearDueThreeDayOrders.size.toString(),
                accentColor = if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimson else kc.amber,
                bgColor = if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimsonSoft else kc.amberSoft,
                borderColor = if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimson.copy(alpha = 0.5f) else BurnishedGold,
                onClick = onClickDueSoon,
                modifier = Modifier.weight(1f).testTag("kot_summary_due_soon")
            )
        }
        Text(
            text = "Workshop Active: ${stats.inCuttingCount + stats.inStitchingCount} (Pending Cutting: ${stats.inCuttingCount} • Processing Stitching: ${stats.inStitchingCount} • Ready Pickup: ${stats.readyCount})",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = kc.textPrimary,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    accentColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val kc = LocalKifafColors.current
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = accentColor
            )
            Text(
                text = label.uppercase(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = kc.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DueDateNotificationBanner(
    urgentTwoDayOrders: List<OrderDueInfo>,
    onOrderClick: (OrderEntity) -> Unit,
    onSendReminder: ((OrderEntity) -> Unit)? = null
) {
    if (urgentTwoDayOrders.isEmpty()) return
    val kc = LocalKifafColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_date_2day_notification_banner"),
        shape = RoundedCornerShape(12.dp),
        color = kc.crimsonSoft,
        border = BorderStroke(1.5.dp, kc.crimson)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = "Due Date Alert",
                    tint = kc.crimson,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Due Date Alert! (${urgentTwoDayOrders.size} order${if (urgentTwoDayOrders.size == 1) "" else "s"} ≤2 Days / Date Reached)",
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp,
                    color = kc.crimson
                )
            }
            urgentTwoDayOrders.take(4).forEach { info ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(kc.cardBg.copy(alpha = 0.88f))
                        .clickable { onOrderClick(info.order) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "#${info.order.invoiceNo} • ${info.order.customerName}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = kc.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${info.formattedDueDate} (${info.badgeText})",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.crimson
                    )
                    if (onSendReminder != null && info.order.mobile.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSendReminder(info.order) },
                            shape = RoundedCornerShape(999.dp),
                            color = kc.emeraldSoft,
                            border = BorderStroke(1.dp, kc.emerald)
                        ) {
                            Text(
                                text = "⏰ WA",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = kc.emerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
            if (urgentTwoDayOrders.size > 4) {
                Text(
                    text = "+${urgentTwoDayOrders.size - 4} more urgent due order(s) listed in Due Date column below",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = kc.crimson
                )
            }
        }
    }
}

@Composable
fun DueDateColumnCard(
    stats: OrderProgressStats,
    onOrderClick: (OrderEntity) -> Unit
) {
    val kc = LocalKifafColors.current
    var showAllPending by remember { mutableStateOf(false) }
    val displayRows = if (showAllPending) stats.allPendingByDueDate else stats.nearDueThreeDayOrders

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("due_date_column_card"),
        shape = RoundedCornerShape(14.dp),
        color = kc.cardBg,
        border = BorderStroke(1.5.dp, if (stats.urgentTwoDayOrders.isNotEmpty()) kc.crimson.copy(alpha = 0.45f) else BurnishedGold)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = kc.goldText,
                        modifier = Modifier.size(16.dp)
                    )
                    Column {
                        Text(
                            text = "Due Date (Near Delivery Tracker)",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.5.sp,
                            color = kc.textPrimary
                        )
                        Text(
                            text = "${stats.nearDueThreeDayOrders.size} due within 3 days • ${stats.pendingOrders} pending • ${stats.completedOrders} completed",
                            fontSize = 10.5.sp,
                            color = kc.textMuted
                        )
                    }
                }
                if (stats.allPendingByDueDate.size > stats.nearDueThreeDayOrders.size || showAllPending) {
                    TextButton(
                        onClick = { showAllPending = !showAllPending },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (showAllPending) "Near Only (≤3d)" else "All Pending (${stats.allPendingByDueDate.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = kc.blue
                        )
                    }
                }
            }

            // Column Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(NavyObsidian)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ORDER / CLIENT",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = PureWhite,
                    modifier = Modifier.weight(1.3f)
                )
                Text(
                    text = "DUE DATE",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = BurnishedGold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            if (displayRows.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = kc.subtleBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (stats.pendingOrders == 0) {
                            "All orders completed! No pending due dates."
                        } else {
                            "No pending orders due within the next 3 days."
                        },
                        fontSize = 11.5.sp,
                        color = kc.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                displayRows.forEachIndexed { idx, info ->
                    val pillColors = urgencyColors(info.urgency, kc)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onOrderClick(info.order) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(
                                text = "#${info.order.invoiceNo} • ${info.order.customerName}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = kc.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${info.order.status} • ${info.order.mobile}",
                                fontSize = 10.5.sp,
                                color = kc.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = info.formattedDueDate,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = kc.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = pillColors.first,
                                border = BorderStroke(1.dp, pillColors.second.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = info.badgeText,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = pillColors.second,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (idx < displayRows.lastIndex) {
                        HorizontalDivider(color = kc.sandBorder)
                    }
                }
            }
        }
    }
}

@Composable
fun DueDateStatusPill(order: OrderEntity) {
    val kc = LocalKifafColors.current
    val info = remember(order.invoiceNo, order.deliveryDate, order.status) {
        DueDateUtils.evaluateOrderDue(order)
    } ?: return
    val colors = urgencyColors(info.urgency, kc)
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.first,
        border = BorderStroke(1.dp, colors.second.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Schedule,
                contentDescription = null,
                tint = colors.second,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = "Due ${info.formattedDueDate} • ${info.badgeText}",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = colors.second
            )
        }
    }
}

private fun urgencyColors(urgency: DueUrgency, kc: KifafColors): Pair<Color, Color> = when (urgency) {
    DueUrgency.OVERDUE, DueUrgency.DUE_TODAY, DueUrgency.WITHIN_TWO_DAYS -> kc.crimsonSoft to kc.crimson
    DueUrgency.THREE_DAYS -> kc.amberSoft to kc.amber
    DueUrgency.UPCOMING -> kc.subtleBg to kc.textMuted
}
