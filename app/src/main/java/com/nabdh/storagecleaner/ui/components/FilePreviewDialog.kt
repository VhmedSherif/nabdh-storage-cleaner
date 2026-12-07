package com.nabdh.storagecleaner.ui.components
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nabdh.storagecleaner.domain.model.*
import com.nabdh.storagecleaner.ui.i18n.LocalAppStrings
import com.nabdh.storagecleaner.util.FileFormatUtils
@Composable
fun FilePreviewDialog(
  targetItem: AnalyzedFileItem,
  previewData: FilePreviewData?,
  isLoading: Boolean,
  isComputingHash: Boolean,
  isSelectedForDelete: Boolean,
  isProtected: Boolean,
  onComputeSha256: () -> Unit,
  onOpenExternally: () -> Unit,
  onToggleProtect: () -> Unit,
  onToggleSelectForDelete: () -> Unit,
  onDismiss: () -> Unit
) {
  val strings = LocalAppStrings.current
  val lang = strings.language
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Outlined.RemoveRedEye,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary
      )
    },
    title = {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = strings.previewModalTitle,
          style = MaterialTheme.typography.titleMedium
        )
        Text(
          text = targetItem.name,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 460.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
      ) {
        if (isLoading) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(140.dp),
            contentAlignment = Alignment.Center
          ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator()
              Spacer(modifier = Modifier.height(8.dp))
              Text(strings.loadingPreviewMsg, style = MaterialTheme.typography.bodyMedium)
            }
          }
        } else if (previewData != null) {
          when (previewData.kind) {
            PreviewKind.IMAGE, PreviewKind.VIDEO, PreviewKind.PDF_DOCUMENT -> {
              val bmp = previewData.previewBitmap
              if (bmp != null) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 140.dp, max = 230.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (previewData.kind == PreviewKind.PDF_DOCUMENT) Color.White
                      else MaterialTheme.colorScheme.surfaceVariant
                    ),
                  contentAlignment = Alignment.Center
                ) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = targetItem.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth()
                  )
                }
              }
            }
            PreviewKind.APK_ARCHIVE -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                  .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                val bmp = previewData.previewBitmap
                if (bmp != null) {
                  Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = targetItem.name,
                    modifier = Modifier
                      .size(54.dp)
                      .clip(RoundedCornerShape(12.dp))
                  )
                  Spacer(modifier = Modifier.width(12.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                  val meta = previewData.apkMetadata
                  if (meta != null) {
                    Text(
                      text = meta.appLabel,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = FontWeight.Bold
                    )
                    Text(
                      text = meta.installStatus.badge(lang),
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                      text = strings.apkVersionLine(
                        meta.packageName,
                        meta.versionName,
                        meta.installedVersionName
                      ),
                      style = MaterialTheme.typography.bodyMedium
                    )
                  }
                }
              }
            }
            PreviewKind.AUDIO -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .background(MaterialTheme.colorScheme.secondaryContainer)
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Icon(
                  imageVector = Icons.Outlined.AudioFile,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(36.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                  Text(
                    text = previewData.audioMetadataLine ?: targetItem.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                  )
                  if (previewData.durationFormatted != null) {
                    Text(
                      text = "${strings.previewDurationLabel} ${previewData.durationFormatted}",
                      style = MaterialTheme.typography.bodyMedium
                    )
                  }
                }
              }
            }
            PreviewKind.TEXT_SNIPPET -> {
              if (!previewData.textSnippet.isNullOrEmpty()) {
                Text(
                  text = strings.previewTextHeader,
                  style = MaterialTheme.typography.labelLarge
                )
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(10.dp)
                ) {
                  Text(
                    text = previewData.textSnippet,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
                  )
                }
              }
            }
            PreviewKind.ARCHIVE_ZIP -> {
              Text(
                text = strings.archiveEntriesCountHeader(previewData.archiveTotalEntries ?: previewData.archiveEntries.size),
                style = MaterialTheme.typography.labelLarge
              )
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
              ) {
                previewData.archiveEntries.forEach { entry ->
                  Text(text = entry, style = MaterialTheme.typography.bodyMedium)
                }
              }
            }
            PreviewKind.DIRECTORY_INFO -> {
              Text(
                text = strings.previewDirectoryHeader,
                style = MaterialTheme.typography.labelLarge
              )
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .padding(10.dp)
              ) {
                if (previewData.directoryChildrenPreview.isEmpty()) {
                  Text(strings.previewEmptyDirNote, style = MaterialTheme.typography.bodyMedium)
                } else {
                  Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    previewData.directoryChildrenPreview.forEach { child ->
                      Text(child, style = MaterialTheme.typography.bodyMedium)
                    }
                  }
                }
              }
            }
            PreviewKind.GENERIC_BINARY -> Unit
          }
          HorizontalDivider()
          MetadataLine(strings.previewPathLabel, targetItem.displayPath)
          MetadataLine(
            strings.previewSizeLabel,
            "${FileFormatUtils.formatSize(targetItem.sizeBytes, lang)} (${targetItem.sizeBytes} B)"
          )
          MetadataLine(
            strings.previewModifiedLabel,
            FileFormatUtils.formatDate(targetItem.lastModifiedMillis, lang)
          )
          MetadataLine(strings.previewMimeLabel, previewData.mimeType)
          previewData.resolution?.let { MetadataLine(strings.previewResolutionLabel, it) }
          previewData.durationFormatted?.let { MetadataLine(strings.previewDurationLabel, it) }
          previewData.pdfPageCount?.let {
            MetadataLine(strings.previewPdfPagesLabel, strings.pdfPagesCountValue(it))
          }
          if (!targetItem.isDirectory) {
            if (previewData.sha256Hash != null) {
              MetadataLine("SHA-256:", previewData.sha256Hash)
            } else {
              OutlinedButton(
                onClick = onComputeSha256,
                enabled = !isComputingHash,
                modifier = Modifier.fillMaxWidth()
              ) {
                Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (isComputingHash) strings.computingSha256Msg else strings.computeSha256Btn)
              }
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
          ) {
            if (!targetItem.isDirectory) {
              OutlinedButton(
                onClick = onOpenExternally,
                modifier = Modifier.weight(1f)
              ) {
                Icon(
                  Icons.AutoMirrored.Outlined.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(strings.openExternallyBtn)
              }
            }
            FilledTonalButton(
              onClick = onToggleProtect,
              modifier = Modifier.weight(1f)
            ) {
              Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(4.dp))
              Text(if (isProtected) strings.removeProtectionBtn else strings.protectFromDeleteBtn)
            }
          }
        }
      }
    },
    confirmButton = {
      if (!isProtected) {
        Button(
          onClick = onToggleSelectForDelete,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (isSelectedForDelete) {
              MaterialTheme.colorScheme.secondary
            } else {
              MaterialTheme.colorScheme.error
            }
          )
        ) {
          Icon(
            imageVector = if (isSelectedForDelete) Icons.Outlined.CheckCircle else Icons.Outlined.DeleteOutline,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(if (isSelectedForDelete) strings.unmarkDeleteBtn else strings.markForDeleteBtn)
        }
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text(strings.closeBtn)
      }
    }
  )
}
@Composable
private fun MetadataLine(label: String, value: String) {
  Column(modifier = Modifier.fillMaxWidth()) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.Medium
    )
  }
}
