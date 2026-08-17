package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.TacticalBadge
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeBorderBright
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary
import com.example.ui.viewmodel.AppWorkspaceTab
import com.example.ui.viewmodel.TacticalViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainLatticeScreen(
    viewModel: TacticalViewModel
) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val connState by viewModel.scannerConnection.collectAsStateWithLifecycle()
    val telemetry by viewModel.scannerTelemetry.collectAsStateWithLifecycle()
    val operationProgress by viewModel.operationProgress.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val timeStamp = remember {
        SimpleDateFormat("HH:mm:ss'Z'", Locale.US).format(Date())
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(LatticeBlack),
        containerColor = LatticeBlack,
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LatticeSurface)
                    .statusBarsPadding()
                    .border(1.dp, LatticeBorder)
            ) {
                // Anduril Lattice Header HUD Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(LatticeCyan, RoundedCornerShape(2.dp))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "LATTICE // 3D LIDAR C2",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = LatticeTextPrimary,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = timeStamp,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            color = LatticeTextMuted
                        )
                        TacticalBadge(
                            text = "EINSTAR 3D",
                            color = Color(connState.colorHex)
                        )
                    }
                }

                // Global Operation Progress Bar
                if (operationProgress.isRunning) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(LatticeCard)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = operationProgress.opName,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeAmber
                            )
                            Text(
                                text = "${operationProgress.progressPercent}%",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = LatticeAmber
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        LinearProgressIndicator(
                            progress = { operationProgress.progressPercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp),
                            color = LatticeAmber,
                            trackColor = LatticeBorder
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(LatticeSurface)
                    .navigationBarsPadding()
                    .border(1.dp, LatticeBorder)
            ) {
                // Feedback Status Ribbon
                AnimatedVisibility(
                    visible = feedbackMessage != null,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    feedbackMessage?.let { msg ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(LatticeCard)
                                .border(1.dp, LatticeBorderBright)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SYS: $msg",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = LatticeCyan,
                                maxLines = 1
                            )
                            Text(
                                text = "[ACK]",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeAmber,
                                modifier = Modifier.clickable { viewModel.clearFeedback() }
                            )
                        }
                    }
                }

                // Tactical Workspace Navigation Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    WorkspaceNavTab(
                        tab = AppWorkspaceTab.SCANNER_HUD,
                        icon = Icons.Default.Sensors,
                        isSelected = currentTab == AppWorkspaceTab.SCANNER_HUD,
                        onClick = { viewModel.selectTab(AppWorkspaceTab.SCANNER_HUD) },
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceNavTab(
                        tab = AppWorkspaceTab.MESH_STUDIO,
                        icon = Icons.Default.ViewInAr,
                        isSelected = currentTab == AppWorkspaceTab.MESH_STUDIO,
                        onClick = { viewModel.selectTab(AppWorkspaceTab.MESH_STUDIO) },
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceNavTab(
                        tab = AppWorkspaceTab.AI_INTEL,
                        icon = Icons.Default.AutoAwesome,
                        isSelected = currentTab == AppWorkspaceTab.AI_INTEL,
                        onClick = { viewModel.selectTab(AppWorkspaceTab.AI_INTEL) },
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceNavTab(
                        tab = AppWorkspaceTab.CLOUD_ARCHIVE,
                        icon = Icons.Default.Cloud,
                        isSelected = currentTab == AppWorkspaceTab.CLOUD_ARCHIVE,
                        onClick = { viewModel.selectTab(AppWorkspaceTab.CLOUD_ARCHIVE) },
                        modifier = Modifier.weight(1f)
                    )
                    WorkspaceNavTab(
                        tab = AppWorkspaceTab.DIAGNOSTICS,
                        icon = Icons.Default.Memory,
                        isSelected = currentTab == AppWorkspaceTab.DIAGNOSTICS,
                        onClick = { viewModel.selectTab(AppWorkspaceTab.DIAGNOSTICS) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                AppWorkspaceTab.SCANNER_HUD -> ScannerHudScreen(viewModel = viewModel)
                AppWorkspaceTab.MESH_STUDIO -> MeshStudioScreen(viewModel = viewModel)
                AppWorkspaceTab.AI_INTEL -> GeminiIntelScreen(viewModel = viewModel)
                AppWorkspaceTab.CLOUD_ARCHIVE -> CloudArchiveScreen(viewModel = viewModel)
                AppWorkspaceTab.DIAGNOSTICS -> DiagnosticsScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun WorkspaceNavTab(
    tab: AppWorkspaceTab,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .testTag("tab_${tab.name.lowercase(Locale.US)}")
            .background(
                if (isSelected) LatticeCyan.copy(alpha = 0.12f) else Color.Transparent,
                RoundedCornerShape(2.dp)
            )
            .border(
                1.dp,
                if (isSelected) LatticeCyan else Color.Transparent,
                RoundedCornerShape(2.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = tab.label,
            tint = if (isSelected) LatticeCyan else LatticeTextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.code,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) LatticeCyan else LatticeTextMuted
        )
    }
}
