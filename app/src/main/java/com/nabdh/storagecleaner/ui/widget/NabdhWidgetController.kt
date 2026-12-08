package com.nabdh.storagecleaner.ui.widget
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import com.nabdh.storagecleaner.MainActivity
import com.nabdh.storagecleaner.NabdhApplication
import com.nabdh.storagecleaner.R
import com.nabdh.storagecleaner.di.AppContainer
import com.nabdh.storagecleaner.ui.i18n.AppLanguage
import com.nabdh.storagecleaner.util.FileFormatUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
object NabdhWidgetController {
  const val ACTION_WIDGET_BOOST = "com.nabdh.storagecleaner.ACTION_WIDGET_BOOST"
  private fun resolveContainer(context: Context): AppContainer {
    val app = context.applicationContext
    return (app as? NabdhApplication)?.container ?: AppContainer(app)
  }
  fun handleBoostBroadcast(context: Context, pendingResult: BroadcastReceiver.PendingResult) {
    val appContext = context.applicationContext
    refreshAllWidgets(appContext, isBoosting = true)
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val container = resolveContainer(appContext)
        val lang = container.preferencesRepository.getSavedLanguage()
        val report = container.boostDeviceUseCase.execute()
        val badgeText = container.boostDeviceUseCase.formatBoostBadge(report).get(lang)
        refreshAllWidgets(appContext, isBoosting = false)
        withContext(Dispatchers.Main) {
          val prefix = if (lang == AppLanguage.AR) "⚡ نبض التخزين: " else "⚡ Nabdh Booster: "
          Toast.makeText(appContext, "$prefix$badgeText", Toast.LENGTH_LONG).show()
        }
      } catch (_: Throwable) {
        refreshAllWidgets(appContext, isBoosting = false)
      } finally {
        runCatching { pendingResult.finish() }
      }
    }
  }
  fun refreshAllWidgets(context: Context, isBoosting: Boolean = false) {
    runCatching {
      val appContext = context.applicationContext
      val manager = AppWidgetManager.getInstance(appContext)
      val dashboardComponent = ComponentName(appContext, NabdhBoostWidgetProvider::class.java)
      val dashboardIds = manager.getAppWidgetIds(dashboardComponent)
      if (dashboardIds.isNotEmpty()) {
        val views = buildDashboardRemoteViews(appContext, isBoosting)
        for (id in dashboardIds) {
          manager.updateAppWidget(id, views)
        }
      }
      val compactComponent = ComponentName(appContext, NabdhCompactBoostWidgetProvider::class.java)
      val compactIds = manager.getAppWidgetIds(compactComponent)
      if (compactIds.isNotEmpty()) {
        val views = buildCompactRemoteViews(appContext, isBoosting)
        for (id in compactIds) {
          manager.updateAppWidget(id, views)
        }
      }
    }
  }
  fun buildDashboardRemoteViews(context: Context, isBoosting: Boolean): RemoteViews {
    val container = resolveContainer(context)
    val lang = container.preferencesRepository.getSavedLanguage()
    val isAr = lang == AppLanguage.AR
    val ram = container.deviceBoosterRepository.readRamStatus()
    val storage = container.storageRepository.readStorageOverview()
    val lastBadge = container.preferencesRepository.getLastBoostBadge()?.get(lang)
    val views = RemoteViews(context.packageName, R.layout.widget_nabdh_boost_dashboard)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      views.setInt(
        R.id.widget_root,
        "setLayoutDirection",
        if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
      )
    }
    val titleText = if (isAr) "نبض التخزين • مسرّع الهاتف" else "Nabdh Cleaner • Turbo Booster"
    val defaultHint = if (isAr) "اضغط «تسريع» لتفريغ الرام والكاش" else "Tap Boost to free RAM & temp cache"
    val boostingStatus = if (isAr) "⚡ جارٍ إيقاف عمليات الخلفية وتفريغ الكاش..." else "⚡ Freeing background RAM & temp cache..."
    val btnLabel = when {
      isBoosting && isAr -> "جارٍ التسريع..."
      isBoosting -> "Boosting..."
      isAr -> "تسريع الآن"
      else -> "Boost Now"
    }
    views.setTextViewText(R.id.widget_title, titleText)
    views.setTextViewText(
      R.id.widget_status_line,
      if (isBoosting) boostingStatus else (lastBadge ?: defaultHint)
    )
    views.setTextViewText(R.id.widget_btn_boost_text, btnLabel)
    views.setViewVisibility(R.id.widget_boost_icon, if (isBoosting) View.GONE else View.VISIBLE)
    views.setViewVisibility(R.id.widget_boost_spinner, if (isBoosting) View.VISIBLE else View.GONE)
    val ramPct = ram.usedPercent
    val ramAvailStr = FileFormatUtils.formatSize(ram.availableRamBytes, lang)
    val ramTotalStr = FileFormatUtils.formatSize(ram.totalRamBytes, lang)
    views.setTextViewText(R.id.widget_ram_label, if (isAr) "الرام (RAM)" else "RAM Memory")
    views.setTextViewText(R.id.widget_ram_percent, "$ramPct%")
    views.setProgressBar(R.id.widget_ram_progress, 100, ramPct, false)
    views.setTextViewText(
      R.id.widget_ram_detail,
      if (isAr) "متاح: $ramAvailStr من $ramTotalStr" else "Free: $ramAvailStr / $ramTotalStr"
    )
    val storagePct = (storage.usedFraction * 100f).toInt().coerceIn(0, 100)
    val storageAvailStr = FileFormatUtils.formatSize(storage.availableBytes, lang)
    views.setTextViewText(R.id.widget_storage_label, if (isAr) "التخزين" else "Storage")
    views.setTextViewText(R.id.widget_storage_percent, "$storagePct%")
    views.setProgressBar(R.id.widget_storage_progress, 100, storagePct, false)
    views.setTextViewText(
      R.id.widget_storage_detail,
      if (isAr) "متاح: $storageAvailStr" else "Free: $storageAvailStr"
    )
    val boostPendingIntent = buildBoostBroadcastPendingIntent(context, NabdhBoostWidgetProvider::class.java, 101)
    val openAppPendingIntent = buildOpenAppPendingIntent(context, 102)
    views.setOnClickPendingIntent(R.id.widget_btn_boost, boostPendingIntent)
    views.setOnClickPendingIntent(R.id.widget_header_open_app, openAppPendingIntent)
    views.setOnClickPendingIntent(R.id.widget_ram_box, boostPendingIntent)
    views.setOnClickPendingIntent(R.id.widget_storage_box, openAppPendingIntent)
    return views
  }
  fun buildCompactRemoteViews(context: Context, isBoosting: Boolean): RemoteViews {
    val container = resolveContainer(context)
    val lang = container.preferencesRepository.getSavedLanguage()
    val isAr = lang == AppLanguage.AR
    val ram = container.deviceBoosterRepository.readRamStatus()
    val ramPct = ram.usedPercent
    val ramAvailStr = FileFormatUtils.formatSize(ram.availableRamBytes, lang)
    val views = RemoteViews(context.packageName, R.layout.widget_nabdh_boost_compact)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
      views.setInt(
        R.id.widget_compact_root,
        "setLayoutDirection",
        if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
      )
    }
    val title = when {
      isBoosting && isAr -> "جارٍ التسريع..."
      isBoosting -> "Boosting..."
      isAr -> "⚡ تسريع الهاتف"
      else -> "⚡ Turbo Boost"
    }
    val subtitle = when {
      isBoosting && isAr -> "تفريغ الرام والكاش"
      isBoosting -> "Freeing RAM & cache"
      isAr -> "رام $ramPct% • متاح $ramAvailStr"
      else -> "RAM $ramPct% • $ramAvailStr free"
    }
    views.setTextViewText(R.id.widget_compact_title, title)
    views.setTextViewText(R.id.widget_compact_subtitle, subtitle)
    views.setViewVisibility(R.id.widget_compact_icon, if (isBoosting) View.GONE else View.VISIBLE)
    views.setViewVisibility(R.id.widget_compact_spinner, if (isBoosting) View.VISIBLE else View.GONE)
    val boostPendingIntent = buildBoostBroadcastPendingIntent(context, NabdhCompactBoostWidgetProvider::class.java, 201)
    views.setOnClickPendingIntent(R.id.widget_compact_root, boostPendingIntent)
    return views
  }
  fun requestPinWidgetToHomeScreen(context: Context, compact: Boolean): Boolean {
    return runCatching {
      val manager = AppWidgetManager.getInstance(context)
      if (!manager.isRequestPinAppWidgetSupported) return false
      val provider = if (compact) {
        ComponentName(context, NabdhCompactBoostWidgetProvider::class.java)
      } else {
        ComponentName(context, NabdhBoostWidgetProvider::class.java)
      }
      manager.requestPinAppWidget(provider, null, null)
    }.getOrDefault(false)
  }
  private fun buildBoostBroadcastPendingIntent(
    context: Context,
    receiverClass: Class<*>,
    requestCode: Int
  ): PendingIntent {
    val intent = Intent(context, receiverClass).apply {
      action = ACTION_WIDGET_BOOST
    }
    val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getBroadcast(context, requestCode, intent, flags)
  }
  private fun buildOpenAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    return PendingIntent.getActivity(context, requestCode, intent, pFlags)
  }
}
