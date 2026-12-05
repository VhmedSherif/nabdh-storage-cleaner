package com.nabdh.storagecleaner.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Pending
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.model.AppPermissionsStatus
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings

@Composable
fun PermissionsScreen(
    permissions: AppPermissionsStatus,
    onRequestFullStorage: () -> Unit,
    onRequestRuntimeMedia: () -> Unit,
    onRequestSafFolder: () -> Unit,
    onRequestUsageStats: () -> Unit
) {
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${strings.sdkPrivacyBannerPrefix}${permissions.sdkInt}${strings.sdkPrivacyBannerSuffix}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            val title = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                strings.perm1TitleRPlus
            } else {
                strings.perm1TitleLegacy
            }
            PermissionExplanationCard(
                title = title,
                isGranted = permissions.hasFullFileAccess,
                whyNeeded = strings.perm1Why,
                ifDeclined = strings.perm1Declined,
                actionLabel = if (permissions.hasFullFileAccess) strings.alreadyGrantedBtn else strings.grantFilesAccessBtn,
                onAction = onRequestFullStorage
            )
        }

        item {
            PermissionExplanationCard(
                title = strings.perm2Title,
                isGranted = permissions.hasSafTreeAccess,
                whyNeeded = if (permissions.safTreeLabel != null) {
                    strings.safLinkedFolderDesc(permissions.safTreeLabel)
                } else {
                    strings.perm2WhyDefault
                },
                ifDeclined = strings.perm2Declined,
                actionLabel = strings.pickFolderViaSafBtn,
                onAction = onRequestSafFolder,
                alwaysAllowAction = true
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionExplanationCard(
                    title = strings.perm3Title,
                    isGranted = permissions.hasMediaAccess,
                    whyNeeded = strings.perm3Why,
                    ifDeclined = strings.perm3Declined,
                    actionLabel = if (permissions.hasMediaAccess) strings.alreadyGrantedBtn else strings.requestMediaPermBtn,
                    onAction = onRequestRuntimeMedia
                )
            }
        }

        item {
            PermissionExplanationCard(
                title = strings.perm4Title,
                isGranted = permissions.hasUsageStatsAccess,
                whyNeeded = strings.perm4Why,
                ifDeclined = strings.perm4Declined,
                actionLabel = if (permissions.hasUsageStatsAccess) strings.alreadyGrantedBtn else strings.openUsageSettingsBtn,
                onAction = onRequestUsageStats
            )
        }
    }
}

@Composable
private fun PermissionExplanationCard(
    title: String,
    isGranted: Boolean,
    whyNeeded: String,
    ifDeclined: String,
    actionLabel: String,
    onAction: () -> Unit,
    alwaysAllowAction: Boolean = false
) {
    val strings = LocalAppStrings.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isGranted) Icons.Outlined.CheckCircle else Icons.Outlined.Pending,
                    contentDescription = null,
                    tint = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "${strings.whyNeededPrefix}$whyNeeded",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${strings.ifDeclinedPrefix}$ifDeclined",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGranted) strings.statusGranted else strings.statusNotGranted,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isGranted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alwaysAllowAction) {
                    OutlinedButton(onClick = onAction) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(actionLabel)
                    }
                } else {
                    Button(onClick = onAction, enabled = !isGranted) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}
