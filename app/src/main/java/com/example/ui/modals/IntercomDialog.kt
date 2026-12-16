package com.example.ui.modals

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.StaffEntity
import com.example.ui.theme.AtelierBlue
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldDark
import com.example.ui.theme.LocalKifafColors
import com.example.ui.theme.NavyObsidian
import com.example.ui.theme.PureWhite
import com.example.util.AtelierPrintManager
import com.example.util.IntercomCallDto
import com.example.util.IntercomManager
import kotlinx.coroutines.delay

private data class IntercomTargetOption(
    val key: String,
    val role: String,
    val label: String
)

private val INTERCOM_TARGETS = listOf(
    IntercomTargetOption("cutting_master", "cutting_master", "Cutting Master"),
    IntercomTargetOption("front_desk", "front_desk", "Sales Counter"),
    IntercomTargetOption("admin", "admin", "Owner / Admin"),
    IntercomTargetOption("delivery", "delivery", "POS / Delivery"),
    IntercomTargetOption("tailor", "tailor", "Tailoring Room")
)

private val INTERCOM_QUICK_MESSAGES = listOf(
    "Please come to counter",
    "Client waiting for fitting",
    "Urgent alteration check",
    "Cutting pass ready"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntercomDialog(
    activeStaff: StaffEntity?,
    staffList: List<StaffEntity>,
    calls: List<IntercomCallDto>,
    staffPhones: Map<String, String>,
    playingCallId: String?,
    onDismiss: () -> Unit,
    onSendCall: (
        targetRole: String,
        targetName: String,
        message: String,
        orderRef: String,
        audioB64: String,
        isReply: Boolean
    ) -> Unit,
    onSavePhone: (key: String, phone: String) -> Unit,
    onTogglePlayAudio: (IntercomCallDto) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val kc = LocalKifafColors.current

    val defaultTargetKey = remember(activeStaff?.role) {
        if (activeStaff?.role == "cutting_master") "front_desk" else "cutting_master"
    }
    var selectedTargetKey by remember { mutableStateOf(defaultTargetKey) }
    var messageInput by remember { mutableStateOf("") }
    var orderRefInput by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var editingPhoneTarget by remember { mutableStateOf<IntercomTargetOption?>(null) }
    var phoneDraft by remember { mutableStateOf("") }

    val selectedTarget = INTERCOM_TARGETS.firstOrNull { it.key == selectedTargetKey } ?: INTERCOM_TARGETS.first()
    val savedPhone = staffPhones[selectedTarget.key].orEmpty()

    fun finishAndSendRecording() {
        isRecording = false
        val audioUri = IntercomManager.stopRecordingToDataUri()
        if (audioUri != null) {
            onSendCall(
                selectedTarget.role,
                selectedTarget.label,
                messageInput.trim().ifBlank { "Voice Note" },
                orderRefInput.trim(),
                audioUri,
                false
            )
            messageInput = ""
            orderRefInput = ""
        } else {
            onToast("Voice note empty or too long (>10s)")
        }
    }

    fun startVoiceNote() {
        val started = IntercomManager.startRecording(context)
        if (started) {
            recordingSeconds = 0
            isRecording = true
        } else {
            isRecording = false
            onToast("Microphone unavailable on this device")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceNote()
        } else {
            onToast("Allow Microphone permission to record voice notes")
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            while (isRecording && recordingSeconds < 10) {
                delay(1000)
                if (!isRecording) break
                recordingSeconds += 1
            }
            if (isRecording && recordingSeconds >= 10) {
                finishAndSendRecording()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            IntercomManager.cancelRecording()
        }
    }

    Dialog(
        onDismissRequest = {
            IntercomManager.cancelRecording()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .widthIn(max = 680.dp)
                .heightIn(max = 700.dp),
            shape = RoundedCornerShape(16.dp),
            color = kc.cardBg
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyObsidian)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                "Atelier Intercom & Voice Paging",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.5.sp,
                                color = PureWhite
                            )
                            Text(
                                "Signed in: ${activeStaff?.name ?: "Staff"} (${activeStaff?.roleLabel ?: "Staff"})",
                                fontSize = 11.sp,
                                color = BurnishedGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            IntercomManager.cancelRecording()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("intercom_close_button")
                    ) {
                        Icon(Icons.Default.Clear, contentDescription = "Close Intercom", tint = PureWhite)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Call Department / Station", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = kc.textPrimary)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            INTERCOM_TARGETS.forEach { target ->
                                val selected = target.key == selectedTargetKey
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { selectedTargetKey = target.key }
                                        .testTag("intercom_target_${target.key}"),
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) AtelierBlue else kc.subtleBg,
                                    border = BorderStroke(1.dp, if (selected) AtelierBlue else kc.slateBorder)
                                ) {
                                    Text(
                                        text = target.label,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhite else kc.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = kc.subtleBg,
                        border = BorderStroke(1.dp, kc.sandBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${selectedTarget.label} Direct Line",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = kc.textPrimary
                                )
                                Text(
                                    if (savedPhone.isNotBlank()) savedPhone else "No phone saved yet",
                                    fontSize = 11.sp,
                                    color = kc.textMuted
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        phoneDraft = savedPhone
                                        editingPhoneTarget = selectedTarget
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(34.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Number", modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (savedPhone.isBlank()) "Add #" else "Edit", fontSize = 11.sp)
                                }
                                if (savedPhone.isNotBlank()) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$savedPhone"))
                                                )
                                            }.onFailure {
                                                onToast("Unable to open phone dialer")
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Default.Call, contentDescription = "Call Phone", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = messageInput,
                            onValueChange = { messageInput = it },
                            label = { Text("Message to ${selectedTarget.label}") },
                            placeholder = { Text("e.g. Fitting client waiting at counter") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("intercom_msg_input")
                        )
                        OutlinedTextField(
                            value = orderRefInput,
                            onValueChange = { orderRefInput = it },
                            label = { Text("Order #") },
                            placeholder = { Text("KFF-...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("intercom_order_input")
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        INTERCOM_QUICK_MESSAGES.forEach { preset ->
                            OutlinedButton(
                                onClick = {
                                    onSendCall(
                                        selectedTarget.role,
                                        selectedTarget.label,
                                        preset,
                                        orderRefInput.trim(),
                                        "",
                                        false
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text(preset, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isRecording) {
                                    finishAndSendRecording()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        startVoiceNote()
                                    } else {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRecording) CrimsonError else (if (kc.isDark) BurnishedGold else GoldDark),
                                contentColor = if (!isRecording && kc.isDark) NavyObsidian else PureWhite
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("intercom_record_button")
                        ) {
                            Icon(
                                if (isRecording) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (isRecording) "Stop & Send (${recordingSeconds}s/10s)" else "Voice Note",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }

                        Button(
                            onClick = {
                                onSendCall(
                                    selectedTarget.role,
                                    selectedTarget.label,
                                    messageInput.trim().ifBlank { "Please respond to intercom" },
                                    orderRefInput.trim(),
                                    "",
                                    false
                                )
                                messageInput = ""
                                orderRefInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("intercom_send_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ring Station", fontSize = 12.5.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    HorizontalDivider(color = kc.sandBorder)

                    Text(
                        "Recent Atelier Calls (${calls.size})",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        color = kc.textPrimary
                    )

                    if (calls.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No intercom rings yet.", fontSize = 12.sp, color = kc.textMuted)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            calls.take(20).forEach { call ->
                                val isPlaying = playingCallId == call.id
                                val isIncomingToMe = call.targetRole == activeStaff?.role ||
                                    (activeStaff?.role == "admin" && call.senderRole != "admin")
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isIncomingToMe) kc.amberSoft else kc.subtleBg,
                                    border = BorderStroke(1.dp, if (isIncomingToMe) (if (kc.isDark) BurnishedGold else GoldDark) else kc.sandBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "${call.senderName} → ${call.targetName}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Black,
                                                color = kc.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                AtelierPrintManager.formatDateTime(call.dateIso),
                                                fontSize = 10.sp,
                                                color = kc.textMuted
                                            )
                                        }
                                        Text(
                                            call.message + if (call.orderRef.isNotBlank()) " • Order #${call.orderRef}" else "",
                                            fontSize = 12.sp,
                                            color = kc.textPrimary
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (call.audioB64.isNotBlank()) {
                                                OutlinedButton(
                                                    onClick = { onTogglePlayAudio(call) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Icon(
                                                        if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                                        contentDescription = if (isPlaying) "Stop Voice Note" else "Play Voice Note",
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(if (isPlaying) "Stop" else "Play Voice", fontSize = 11.sp)
                                                }
                                            }
                                            if (call.senderName != activeStaff?.name) {
                                                OutlinedButton(
                                                    onClick = {
                                                        onSendCall(
                                                            call.senderRole,
                                                            call.senderName,
                                                            "On my way / Noted ✓",
                                                            call.orderRef,
                                                            "",
                                                            true
                                                        )
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    modifier = Modifier.height(34.dp)
                                                ) {
                                                    Icon(Icons.Default.Reply, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Quick Ack ✓", fontSize = 11.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingPhoneTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { editingPhoneTarget = null },
            title = { Text("${target.label} Phone #", fontWeight = FontWeight.Black) },
            text = {
                OutlinedTextField(
                    value = phoneDraft,
                    onValueChange = { phoneDraft = it },
                    label = { Text("Phone / WhatsApp Number") },
                    placeholder = { Text("+971 50 ...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSavePhone(target.key, phoneDraft.trim())
                        editingPhoneTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AtelierBlue)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPhoneTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
