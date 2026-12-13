package com.otgflashtool.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.otgflashtool.app.tools.TerminalLineKind
import com.otgflashtool.app.tools.TerminalMacro
import com.otgflashtool.app.tools.TerminalSessionState
import com.otgflashtool.app.tools.TerminalTransportMode

@Composable
fun TerminalEmulatorSection(
    isFa: Boolean,
    sessions: List<TerminalSessionState>,
    activeSessionId: String,
    targetAdbReady: Boolean,
    hasHostRoot: Boolean,
    shizukuReady: Boolean,
    macros: List<TerminalMacro>,
    onSelectSession: (String) -> Unit,
    onCreateSession: () -> Unit,
    onCloseSession: (String) -> Unit,
    onChangeSessionMode: (String, TerminalTransportMode) -> Unit,
    onRunCommand: (String, String) -> Unit,
    onClearSession: (String) -> Unit,
    onCancelSession: (String) -> Unit,
    onRunMacro: (String, TerminalMacro) -> Unit,
    onSaveMacro: (String, String, TerminalTransportMode) -> Unit,
    onDeleteMacro: (String) -> Unit
) {
    val active = sessions.firstOrNull { it.id == activeSessionId } ?: sessions.firstOrNull()
    val clipboard = LocalClipboardManager.current
    var inputText by remember(active?.id) { mutableStateOf("") }
    var historyCursor by remember(active?.id) { mutableIntStateOf(-1) }
    var copiedNotice by remember { mutableStateOf(false) }
    var showMacroDialog by remember { mutableStateOf(false) }
    var macroNameDraft by remember { mutableStateOf("") }
    var macroCmdDraft by remember { mutableStateOf("") }
    var macroModeDraft by remember { mutableStateOf(TerminalTransportMode.HOST_SHELL) }

    val consoleScroll = rememberScrollState()
    LaunchedEffect(active?.lines?.size, active?.id) {
        consoleScroll.animateScrollTo(consoleScroll.maxValue)
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0B1120)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Terminal,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (isFa) "ترمینال حرفه‌ای (Termux-Style Shell)" else "Terminal Emulator (Termux-Style)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Text(
                            text = if (isFa) {
                                "پشتیبانی از شل محلی، روت su، پل Shizuku و شل مستقیم گوشی دوم (OTG ADB)"
                            } else {
                                "Supports Host shell, su Root, Shizuku bridge & 2nd phone OTG ADB shell"
                            },
                            fontSize = 10.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }
                OutlinedButton(
                    onClick = onCreateSession,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(if (isFa) "تب جدید" else "New Tab", fontSize = 10.sp)
                }
            }

            // Session Tabs Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                sessions.forEach { sess ->
                    val selected = sess.id == active?.id
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(
                                if (selected) Color(0xFF065F46) else Color(0xFF111827),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                if (selected) Color(0xFF34D399) else Color(0xFF1E293B),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Button(
                            onClick = { onSelectSession(sess.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                            modifier = Modifier.height(26.dp)
                        ) {
                            Text(
                                text = "${sess.title} [${sess.mode.badge}]",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }
                        if (sessions.size > 1) {
                            IconButton(
                                onClick = { onCloseSession(sess.id) },
                                modifier = Modifier.size(20.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (active != null) {
                // Transport Mode Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TerminalTransportMode.values().forEach { mode ->
                        val isSel = active.mode == mode
                        val ready = when (mode) {
                            TerminalTransportMode.HOST_SHELL -> true
                            TerminalTransportMode.HOST_ROOT -> hasHostRoot
                            TerminalTransportMode.SHIZUKU -> shizukuReady
                            TerminalTransportMode.TARGET_ADB_OTG -> targetAdbReady
                        }
                        val label = "${if (isFa) mode.labelFa else mode.labelEn}${if (ready) " ●" else ""}"
                        if (isSel) {
                            Button(
                                onClick = { onChangeSessionMode(active.id, mode) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(label, fontSize = 10.sp, maxLines = 1)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onChangeSessionMode(active.id, mode) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 10.sp,
                                    color = if (ready) Color(0xFFE2E8F0) else Color(0xFF64748B),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Terminal Output Canvas (always LTR monospace like Termux)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 230.dp, max = 350.dp)
                            .background(Color(0xFF030508), RoundedCornerShape(10.dp))
                            .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(consoleScroll),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SelectionContainer {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    active.lines.forEach { line ->
                                        val color = when (line.kind) {
                                            TerminalLineKind.BANNER -> Color(0xFF34D399)
                                            TerminalLineKind.PROMPT -> Color(0xFF38BDF8)
                                            TerminalLineKind.STDOUT -> Color(0xFFE2E8F0)
                                            TerminalLineKind.STDERR -> Color(0xFFF87171)
                                            TerminalLineKind.INFO -> Color(0xFFFBBF24)
                                        }
                                        Text(
                                            text = line.text,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (line.kind == TerminalLineKind.PROMPT || line.kind == TerminalLineKind.BANNER) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            color = color
                                        )
                                    }
                                    if (active.isRunning) {
                                        Text(
                                            text = "▋ Running...",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            color = Color(0xFF34D399)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Working directory & Copy/Clear/Ctrl+C bar
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${active.mode.badge}:${active.cwd}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = Color(0xFF34D399),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (active.isRunning) {
                                Button(
                                    onClick = { onCancelSession(active.id) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(26.dp)
                                ) {
                                    Text("Ctrl+C", fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val full = active.lines.joinToString("\n") { it.text }
                                    clipboard.setText(AnnotatedString(full))
                                    copiedNotice = true
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Text(if (copiedNotice) "Copied!" else "Copy", fontSize = 10.sp)
                            }
                            OutlinedButton(
                                onClick = { onClearSession(active.id) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(26.dp)
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Clear", fontSize = 10.sp)
                            }
                        }
                    }
                }

                // Termux Extra-Keys & Preset Bar
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (active.history.isNotEmpty()) {
                                    val nextIdx = (historyCursor + 1).coerceAtMost(active.history.lastIndex)
                                    historyCursor = nextIdx
                                    inputText = active.history[active.history.lastIndex - nextIdx]
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(12.dp))
                        }
                        OutlinedButton(
                            onClick = {
                                if (historyCursor > 0) {
                                    historyCursor -= 1
                                    inputText = active.history[active.history.lastIndex - historyCursor]
                                } else {
                                    historyCursor = -1
                                    inputText = ""
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(12.dp))
                        }

                        listOf("/", "-", "|", "&&").forEach { sym ->
                            OutlinedButton(
                                onClick = { inputText += sym },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(sym, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            }
                        }

                        listOf(
                            "sysinfo",
                            "help",
                            "ls -la",
                            "getprop | head -n 25",
                            "df -h",
                            "ls -l /dev/block/by-name",
                            "dumpsys usb | head -n 30",
                            "pm list packages -3"
                        ).forEach { cmdPreset ->
                            OutlinedButton(
                                onClick = {
                                    copiedNotice = false
                                    onRunCommand(active.id, cmdPreset)
                                },
                                enabled = !active.isRunning,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(cmdPreset, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                    }
                }

                // Persistent Saved Quick Macros Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            macroNameDraft = ""
                            macroCmdDraft = inputText.ifBlank { "getprop | head -n 20" }
                            macroModeDraft = active.mode
                            showMacroDialog = true
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isFa) "ماکرو جدید" else "+ Macro", fontSize = 10.sp)
                    }

                    macros.forEach { m ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(Color(0xFF172554).copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                .border(1.dp, Color(0xFF3B82F6).copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Button(
                                onClick = {
                                    copiedNotice = false
                                    onRunMacro(active.id, m)
                                },
                                enabled = !active.isRunning,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = Color(0xFFBFDBFE)
                                ),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 1.dp),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text(
                                    text = "${m.name} [${m.mode.badge}]",
                                    fontSize = 10.sp,
                                    maxLines = 1
                                )
                            }
                            IconButton(
                                onClick = { onDeleteMacro(m.id) },
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = null,
                                    tint = Color(0xFF94A3B8),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }

                // Command Input & Run Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = {
                            inputText = it
                            copiedNotice = false
                        },
                        placeholder = {
                            Text(
                                text = if (isFa) "دستور لینوکس / ADB را بنویسید..." else "Enter Linux / ADB shell command...",
                                fontSize = 12.sp
                            )
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = Color(0xFF34D399),
                            textDirection = TextDirection.Ltr
                        ),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                val cmd = inputText.trim()
                                if (cmd.isNotEmpty() && !active.isRunning) {
                                    historyCursor = -1
                                    inputText = ""
                                    onRunCommand(active.id, cmd)
                                }
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val cmd = inputText.trim()
                            if (cmd.isNotEmpty() && !active.isRunning) {
                                historyCursor = -1
                                inputText = ""
                                onRunCommand(active.id, cmd)
                            }
                        },
                        enabled = !active.isRunning && inputText.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    if (showMacroDialog) {
        AlertDialog(
            onDismissRequest = { showMacroDialog = false },
            containerColor = Color(0xFF111827),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFCBD5E1),
            title = {
                Text(
                    text = if (isFa) "ذخیره ماکرو دائمی ترمینال" else "Save Persistent Terminal Macro",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = macroNameDraft,
                        onValueChange = { macroNameDraft = it },
                        label = { Text(if (isFa) "نام کوتاه (مثلاً Get Knox)" else "Short Label", fontSize = 11.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = macroCmdDraft,
                        onValueChange = { macroCmdDraft = it },
                        label = { Text(if (isFa) "دستور شل" else "Shell Command", fontSize = 11.sp) },
                        textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 11.sp, textDirection = TextDirection.Ltr),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TerminalTransportMode.values().forEach { tm ->
                            val sel = macroModeDraft == tm
                            if (sel) {
                                Button(
                                    onClick = { macroModeDraft = tm },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF047857)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(tm.badge, fontSize = 10.sp)
                                }
                            } else {
                                OutlinedButton(
                                    onClick = { macroModeDraft = tm },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text(tm.badge, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val n = macroNameDraft.trim()
                        val c = macroCmdDraft.trim()
                        if (n.isNotEmpty() && c.isNotEmpty()) {
                            onSaveMacro(n, c, macroModeDraft)
                            showMacroDialog = false
                        }
                    },
                    enabled = macroNameDraft.isNotBlank() && macroCmdDraft.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669))
                ) {
                    Text(if (isFa) "ذخیره" else "Save")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showMacroDialog = false }) {
                    Text(if (isFa) "انصراف" else "Cancel")
                }
            }
        )
    }
}
