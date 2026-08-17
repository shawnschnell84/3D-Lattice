package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.cloud.CloudProvider
import com.example.data.ScanEntity
import com.example.model.CloudSyncStatus
import com.example.ui.components.MetricDisplayBox
import com.example.ui.components.TacticalBadge
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalHeaderTape
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.theme.LatticeAmber
import com.example.ui.theme.LatticeBlack
import com.example.ui.theme.LatticeBorder
import com.example.ui.theme.LatticeBorderBright
import com.example.ui.theme.LatticeCard
import com.example.ui.theme.LatticeCyan
import com.example.ui.theme.LatticeCyanDim
import com.example.ui.theme.LatticeEmerald
import com.example.ui.theme.LatticeRed
import com.example.ui.theme.LatticeSurface
import com.example.ui.theme.LatticeTextMuted
import com.example.ui.theme.LatticeTextPrimary
import com.example.ui.theme.LatticeTextSecondary
import com.example.ui.viewmodel.TacticalViewModel
import java.util.Locale

@Composable
fun CloudArchiveScreen(
    viewModel: TacticalViewModel,
    modifier: Modifier = Modifier
) {
    val allScans by viewModel.allScans.collectAsStateWithLifecycle()
    val provider by viewModel.cloudProvider.collectAsStateWithLifecycle()
    val syncProgress by viewModel.cloudSyncProgress.collectAsStateWithLifecycle()
    val cloudJobs by viewModel.cloudJobs.collectAsStateWithLifecycle()

    val cloudSyncedCount = allScans.count { it.cloudSyncStatus == CloudSyncStatus.CLOUD_STORED.name }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LatticeBlack)
    ) {
        TacticalHeaderTape(
            title = "TACTICAL CLOUD C2 // REPOSITORY",
            subtitle = "ENCRYPTION: AES-256-GCM // TLS 1.3 // MUTUAL AUTH",
            badgeText = "${cloudSyncedCount}/${allScans.size} REPOSITORIED",
            badgeColor = LatticeEmerald
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // 1. Cloud Provider Selector Card
            item {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CLOUD ENDPOINT PROFILE",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = LatticeTextSecondary
                            )
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = LatticeCyan,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            CloudProvider.values().forEach { p ->
                                val isSelected = p == provider
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) LatticeCyan.copy(alpha = 0.15f) else LatticeCard, RoundedCornerShape(2.dp))
                                        .border(1.dp, if (isSelected) LatticeCyan else LatticeBorder, RoundedCornerShape(2.dp))
                                        .clickable { viewModel.cloudManager.selectProvider(p) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = p.providerName,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) LatticeCyan else LatticeTextPrimary
                                        )
                                        Text(
                                            text = p.endpoint,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            color = LatticeTextMuted
                                        )
                                    }
                                    if (isSelected) {
                                        TacticalBadge(text = "ACTIVE", color = LatticeCyan)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TacticalButton(
                                text = "BATCH SYNC ALL TO CLOUD",
                                icon = Icons.Default.CloudSync,
                                onClick = { viewModel.batchSyncAll() },
                                color = LatticeCyan,
                                modifier = Modifier.weight(1f),
                                testTag = "btn_batch_sync"
                            )
                        }
                    }
                }
            }

            // 2. Active Cloud Transfer Telemetry
            if (syncProgress.isUploading || syncProgress.progressPercent in 1..99) {
                item {
                    TacticalCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = LatticeAmber,
                        backgroundColor = LatticeCard
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "ENCRYPTED UPLOAD IN PROGRESS",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LatticeAmber
                                )
                                Text(
                                    text = "${syncProgress.progressPercent}%",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = LatticeAmber
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            LinearProgressIndicator(
                                progress = { syncProgress.progressPercent / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = LatticeAmber,
                                trackColor = LatticeBorder
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = syncProgress.currentStatusText,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.sp,
                                color = LatticeTextSecondary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                if (syncProgress.sha256Checksum != null) {
                                    Text(
                                        text = "SHA-256: ${syncProgress.sha256Checksum}...",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 8.sp,
                                        color = LatticeTextMuted
                                    )
                                }
                                Text(
                                    text = "TACTILE: CHUNK TICK + COMMIT BURST",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 8.sp,
                                    color = LatticeCyan
                                )
                            }
                        }
                    }
                }
            }

            // 3. Remote Cloud GPU Compute Jobs
            item {
                TacticalCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = "CLOUD MESH COMPUTE JOBS",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = LatticeTextSecondary
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            TacticalOutlinedButton(
                                text = "CAD DEVIATION",
                                icon = Icons.Default.Hub,
                                onClick = { viewModel.triggerCloudCADJob("CAD DEVIATION ANALYSIS") },
                                modifier = Modifier.weight(1f)
                            )
                            TacticalOutlinedButton(
                                text = "AI DEFECT CHECK",
                                icon = Icons.Default.Shield,
                                onClick = { viewModel.triggerCloudCADJob("AI DEFECT & CRACK DETECTION") },
                                modifier = Modifier.weight(1f)
                            )
                            TacticalOutlinedButton(
                                text = "REMESH HD",
                                icon = Icons.Default.Memory,
                                onClick = { viewModel.triggerCloudCADJob("ULTRA-RES POISSON REMESH") },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (cloudJobs.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            cloudJobs.take(3).forEach { job ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(LatticeBlack, RoundedCornerShape(2.dp))
                                        .border(1.dp, LatticeBorder, RoundedCornerShape(2.dp))
                                        .padding(6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${job.taskType} // ${job.scanName}",
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = LatticeCyan
                                        )
                                        Text(
                                            text = job.resultMetrics ?: job.status,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 8.sp,
                                            color = if (job.resultMetrics != null) LatticeEmerald else LatticeAmber
                                        )
                                    }
                                    TacticalBadge(
                                        text = "${job.progress}%",
                                        color = if (job.progress == 100) LatticeEmerald else LatticeAmber
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                            }
                        }
                    }
                }
            }

            // 4. Stored Mission Scans List
            item {
                Text(
                    text = "REPOSITORIED 3D MISSION SCANS (${allScans.size})",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = LatticeTextMuted
                )
            }

            items(allScans, key = { it.id }) { scan ->
                ScanItemCard(
                    scan = scan,
                    onSelect = { viewModel.selectMeshById(scan.id) },
                    onSync = {
                        viewModel.selectMeshById(scan.id)
                        viewModel.uploadActiveMeshToCloud()
                    }
                )
            }
        }
    }
}

@Composable
private fun ScanItemCard(
    scan: ScanEntity,
    onSelect: () -> Unit,
    onSync: () -> Unit
) {
    val isSynced = scan.cloudSyncStatus == CloudSyncStatus.CLOUD_STORED.name
    TacticalCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("scan_item_${scan.id}")
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = scan.name,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = LatticeTextPrimary
                    )
                    Text(
                        text = "${scan.category} // ${scan.scannerModel}",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        color = LatticeTextMuted
                    )
                }
                TacticalBadge(
                    text = if (isSynced) "CLOUD ENCLAVE" else "LOCAL ONLY",
                    color = if (isSynced) LatticeEmerald else LatticeAmber
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MetricDisplayBox(
                    label = "POINTS",
                    value = "${scan.vertexCount}",
                    modifier = Modifier.weight(1f)
                )
                MetricDisplayBox(
                    label = "FACETS",
                    value = "${scan.triangleCount}",
                    modifier = Modifier.weight(1f)
                )
                MetricDisplayBox(
                    label = "RES",
                    value = "%.2f".format(Locale.US, scan.resolutionMm),
                    unit = "mm",
                    modifier = Modifier.weight(0.8f)
                )
                MetricDisplayBox(
                    label = "WATERTIGHT",
                    value = if (scan.isWatertight) "YES" else "OPEN",
                    accentColor = if (scan.isWatertight) LatticeEmerald else LatticeAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            if (scan.cloudUri != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "URI: ${scan.cloudUri}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.sp,
                    color = LatticeCyanDim
                )
            }
        }
    }
}
