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

/**
 * شاشة إدارة الصلاحيات والشفافية الأمنية:
 * تشرح للمستخدم سبب طلب كل صلاحية حسب إصدار أندرويد الحالي، وتوفر بدائل تعمل حتى عند رفض الصلاحيات.
 */
@Composable
fun PermissionsScreen(
    permissions: AppPermissionsStatus,
    onRequestFullStorage: () -> Unit,
    onRequestRuntimeMedia: () -> Unit,
    onRequestSafFolder: () -> Unit,
    onRequestUsageStats: () -> Unit
) {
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
                        text = "إصدار النظام على هاتفك: Android API ${permissions.sdkInt}. جميع عمليات الفحص والتجزئة (SHA-256) تتم محلياً على جهازك بالكامل دون أي اتصال بالإنترنت.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        // 1. صلاحية إدارة كل الملفات أو التخزين القياسي
        item {
            val title = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                "1. صلاحية الوصول الشامل للملفات (MANAGE_EXTERNAL_STORAGE)"
            } else {
                "1. صلاحية قراءة وكتابة التخزين (READ/WRITE_EXTERNAL_STORAGE)"
            }
            PermissionExplanationCard(
                title = title,
                isGranted = permissions.hasFullFileAccess,
                whyNeeded = "تُستخدم لمسح جميع مجلدات التخزين المشترك وتصنيف المستندات وملفات APK والملفات المؤقتة واكتشاف المكررات عبر كامل الهاتف.",
                ifDeclined = "عند رفضها لا يتوقف التطبيق؛ يمكنك استخدام البديل أدناه (اختيار مجلد محدد عبر SAF أو فحص الوسائط فقط).",
                actionLabel = if (permissions.hasFullFileAccess) "ممنوحة بالفعل" else "منح صلاحية الملفات",
                onAction = onRequestFullStorage
            )
        }

        // 2. بديل Storage Access Framework الخصوصي
        item {
            PermissionExplanationCard(
                title = "2. البديل الخصوصي: إطار الوصول للملفات (Storage Access Framework)",
                isGranted = permissions.hasSafTreeAccess,
                whyNeeded = if (permissions.safTreeLabel != null) {
                    "المجلد المرتبط حالياً: «${permissions.safTreeLabel}». يتيح فحص وحذف المكررات داخل المجلد المختار فقط دون منح وصول لبقية الهاتف."
                } else {
                    "خيار مثالي إذا رغبت في فحص مجلد بعينه فقط (مثل المستندات أو مجلد عمل) دون تفعيل صلاحية كل الملفات."
                },
                ifDeclined = "اختياري بالكامل ولا يُطلب إلا عند رغبتك في تحديد مجلد بعينه.",
                actionLabel = "اختيار مجلد عبر النظام (SAF)",
                onAction = onRequestSafFolder,
                alwaysAllowAction = true
            )
        }

        // 3. صلاحية الوسائط الجزئية في أندرويد 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                PermissionExplanationCard(
                    title = "3. صلاحيات الوسائط الانتقائية (أندرويد 13+)",
                    isGranted = permissions.hasMediaAccess,
                    whyNeeded = "تسمح بتحليل الصور والفيديوهات والصوتيات فقط عبر MediaStore إذا لم ترغب بمنح صلاحية إدارة كل الملفات.",
                    ifDeclined = "يمكنك الاستغناء عنها تماماً إذا منحت صلاحية إدارة كل الملفات أو اخترت مجلداً عبر SAF.",
                    actionLabel = if (permissions.hasMediaAccess) "مفعلة" else "طلب صلاحية الوسائط",
                    onAction = onRequestRuntimeMedia
                )
            }
        }

        // 4. صلاحية إحصاءات الاستخدام لقراءة كاش التطبيقات
        item {
            PermissionExplanationCard(
                title = "4. صلاحية إحصاءات الاستخدام (PACKAGE_USAGE_STATS)",
                isGranted = permissions.hasUsageStatsAccess,
                whyNeeded = "ضرورية في أندرويد 8.0+ لتمكين خدمة النظام StorageStatsManager من حساب حجم الكاش المؤقت لكل تطبيق مثبت.",
                ifDeclined = "عند رفضها تظل قادراً على تنظيف كاش التطبيق المباشر والملفات المؤقتة وتشغيل نافذة مسح كاش النظام الكلي، لكن لن يظهر تفصيل حجم الكاش لكل تطبيق على حدة.",
                actionLabel = if (permissions.hasUsageStatsAccess) "ممنوحة بالفعل" else "فتح إعدادات الاستخدام",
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
                text = "لماذا نطلبها؟ $whyNeeded",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "عند الرفض: $ifDeclined",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isGranted) "الحالة: ممنوحة" else "الحالة: غير مفعلة",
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
