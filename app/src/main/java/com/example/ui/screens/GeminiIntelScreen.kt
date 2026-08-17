package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.IntelAnalysisType
import com.example.ai.IntelChatMessage
import com.example.ai.IntelReport
import com.example.ui.components.MetricDisplayBox
import com.example.ui.components.TacticalBadge
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeBorderBright
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary
import com.example.ui.viewmodel.AppWorkspaceTab
import com.example.ui.viewmodel.TacticalViewModel
import java.util.Locale

@Composable
fun GeminiIntelScreen(
    viewModel: TacticalViewModel
) {
    val activeMesh by viewModel.activeMesh.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedAnalysisType.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeIntelReport.collectAsStateWithLifecycle()
    val reportsList by viewModel.intelReports.collectAsStateWithLifecycle()
    val isAnalyzing by viewModel.isAnalyzingIntel.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val telemetry by viewModel.scannerTelemetry.collectAsStateWithLifecycle()

    var customQuestionText by remember { mutableStateOf("") }
    val chatListState = rememberLazyListState()

    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    val isKeyConfigured = viewModel.geminiService.isApiKeyConfigured

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LatticeBlack)
            .padding(8.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. GEMINI ENGINE STATUS & TARGET CARD
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = LatticeCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GEMINI 3.5 FLASH // SPATIAL INTELLIGENCE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = LatticeTextPrimary,
                            letterSpacing = 0.8.sp
                        )
                    }

                    TacticalBadge(
                        text = if (isKeyConfigured) "LIVE API // ARMED" else "SPATIAL SYNTHESIS ENGINE",
                        color = if (isKeyConfigured) LatticeEmerald else LatticeAmber
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                val bbox = activeMesh?.boundingBox
                val dimStr = if (bbox != null) String.format(Locale.US, "%.1f x %.1f x %.1f mm", bbox.sizeX, bbox.sizeY, bbox.sizeZ) else "NO ACTIVE BUFFER"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MetricDisplayBox(
                        label = "TARGET 3D MESH",
                        value = activeMesh?.name?.take(18) ?: "STANDBY",
                        accentColor = LatticeCyan,
                        subValue = "VERTS: ${activeMesh?.vertexCount ?: 0} | FACETS: ${activeMesh?.triangleCount ?: 0}",
                        modifier = Modifier.weight(1.4f)
                    )
                    MetricDisplayBox(
                        label = "MANIFOLD STATE",
                        value = if (activeMesh?.isWatertight == true) "WATERTIGHT" else "${activeMesh?.holesCount ?: 0} VOIDS",
                        accentColor = if (activeMesh?.isWatertight == true) LatticeEmerald else LatticeAmber,
                        subValue = dimStr,
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }

        // 2. DIRECTIVE SELECTOR CAROUSEL
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Text(
                    text = "SELECT REASONING DIRECTIVE:",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LatticeTextMuted
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IntelAnalysisType.values().forEach { type ->
                        val isSelected = selectedType == type
                        Box(
                            modifier = Modifier
                                .testTag("btn_directive_${type.code.lowercase(Locale.US)}")
                                .background(
                                    if (isSelected) LatticeCyan.copy(alpha = 0.15f) else LatticeSurface,
                                    RoundedCornerShape(2.dp)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) LatticeCyan else LatticeBorder,
                                    RoundedCornerShape(2.dp)
                                )
                                .clickable { viewModel.selectAnalysisType(type) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = type.code,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) LatticeCyan else LatticeTextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Directive Description Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LatticeBlack, RoundedCornerShape(2.dp))
                        .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                        .padding(8.dp)
                ) {
                    Column {
                        Text(
                            text = selectedType.title,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = LatticeCyan
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedType.description,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.sp,
                            color = LatticeTextSecondary,
                            lineHeight = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Run Analysis Button
                TacticalButton(
                    text = if (isAnalyzing) "GEMINI REASONING IN PROGRESS..." else "EXECUTE GEMINI SPATIAL REASONING",
                    icon = Icons.Default.Insights,
                    onClick = { viewModel.runIntelAnalysis(selectedType) },
                    enabled = !isAnalyzing && activeMesh != null,
                    color = LatticeCyan,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "btn_run_gemini_analysis"
                )
            }
        }

        // 3. INTEL REPORT VIEWER (WHEN AVAILABLE)
        if (activeReport != null) {
            val report = activeReport!!
            TacticalCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (report.integrityScore >= 90) LatticeEmerald else LatticeAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "LATTICE INTEL REPORT // ${report.analysisType.code}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = LatticeTextPrimary
                            )
                        }

                        TacticalBadge(
                            text = "SCORE: ${report.integrityScore}/100",
                            color = if (report.integrityScore >= 90) LatticeEmerald else if (report.integrityScore >= 70) LatticeAmber else LatticeRed
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Executive Summary Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LatticeSurface, RoundedCornerShape(2.dp))
                            .border(1.dp, LatticeBorderBright, RoundedCornerShape(2.dp))
                            .padding(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "EXECUTIVE SUMMARY:",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeTextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = report.summary,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = LatticeTextPrimary,
                                lineHeight = 14.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Full Assessment Log Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LatticeBlack, RoundedCornerShape(2.dp))
                            .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = report.fullAssessmentText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 8.5.sp,
                            color = LatticeTextSecondary,
                            lineHeight = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Actionable Pipeline Recommendation Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TacticalButton(
                            text = "APPLY RECOMMENDED ACTION",
                            icon = Icons.Default.Hardware,
                            onClick = {
                                if (activeMesh?.isWatertight == false) {
                                    viewModel.runPoissonReconstruction()
                                    viewModel.selectTab(AppWorkspaceTab.MESH_STUDIO)
                                } else {
                                    viewModel.selectTab(AppWorkspaceTab.CLOUD_ARCHIVE)
                                }
                            },
                            color = LatticeEmerald,
                            modifier = Modifier.weight(1f),
                            testTag = "btn_apply_ai_action"
                        )
                    }
                }
            }
        }

        // 4. INTERACTIVE SPATIAL COPILOT CHAT PANEL
        TacticalCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Psychology,
                            contentDescription = null,
                            tint = LatticeCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "TACTICAL 3D SPATIAL COPILOT",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = LatticeTextPrimary
                        )
                    }

                    IconButton(
                        onClick = { viewModel.clearCopilotChat() },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Reset Chat",
                            tint = LatticeTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Quick Prompt Chips
                Text(
                    text = "QUICK TACTICAL PROMPTS:",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 9.sp,
                    color = LatticeTextMuted
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "Optimal Poisson octree depth?",
                        "SATCOM decimation target?",
                        "Watertight 3D print check",
                        "GD&T tolerance analysis",
                        "Sensor stand-off accuracy"
                    ).forEach { promptChip ->
                        Box(
                            modifier = Modifier
                                .background(LatticeSurface, RoundedCornerShape(2.dp))
                                .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                                .clickable { viewModel.sendCopilotQuery(promptChip) }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = promptChip,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = LatticeCyan
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Chat Messages Container
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(LatticeBlack, RoundedCornerShape(2.dp))
                        .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                        .padding(6.dp)
                ) {
                    LazyColumn(
                        state = chatListState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(chatMessages) { msg ->
                            ChatBubble(msg)
                        }
                        if (isAnalyzing) {
                            item {
                                Row(
                                    modifier = Modifier.padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        color = LatticeCyan,
                                        strokeWidth = 1.5.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "GEMINI 3.5 FLASH GENERATING SPATIAL REASONING...",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 9.sp,
                                        color = LatticeCyan
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Input Field & Send Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customQuestionText,
                        onValueChange = { customQuestionText = it },
                        placeholder = {
                            Text(
                                "Ask Gemini about 3D geometry, CAD, or SATCOM...",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = LatticeTextMuted
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_gemini_query"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = LatticeSurface,
                            unfocusedContainerColor = LatticeBlack,
                            focusedBorderColor = LatticeCyan,
                            unfocusedBorderColor = LatticeBorder,
                            focusedTextColor = LatticeTextPrimary,
                            unfocusedTextColor = LatticeTextPrimary
                        ),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (customQuestionText.isNotBlank()) {
                                    viewModel.sendCopilotQuery(customQuestionText)
                                    customQuestionText = ""
                                }
                            }
                        )
                    )

                    TacticalButton(
                        text = "QUERY",
                        icon = Icons.AutoMirrored.Filled.Send,
                        onClick = {
                            if (customQuestionText.isNotBlank()) {
                                viewModel.sendCopilotQuery(customQuestionText)
                                customQuestionText = ""
                            }
                        },
                        enabled = !isAnalyzing && customQuestionText.isNotBlank(),
                        color = LatticeCyan,
                        testTag = "btn_send_gemini_query"
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(msg: IntelChatMessage) {
    val isUser = msg.isUser
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = if (isUser) "OPERATOR" else "GEMINI 3.5 FLASH",
                fontFamily = FontFamily.Monospace,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = if (isUser) LatticeAmber else LatticeCyan
            )
            Text(
                text = msg.timestamp,
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                color = LatticeTextMuted
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .background(
                    if (isUser) LatticeSurface else LatticeCard,
                    RoundedCornerShape(2.dp)
                )
                .border(
                    1.dp,
                    if (msg.isError) LatticeRed else if (isUser) LatticeBorderBright else LatticeCyan.copy(alpha = 0.4f),
                    RoundedCornerShape(2.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = msg.message,
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                color = if (msg.isError) LatticeRed else LatticeTextPrimary,
                lineHeight = 13.sp
            )
        }
    }
}
