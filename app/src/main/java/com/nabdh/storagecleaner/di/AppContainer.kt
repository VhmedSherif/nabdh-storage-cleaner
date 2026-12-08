package com.nabdh.storagecleaner.di
import android.content.Context
import com.nabdh.storagecleaner.data.repository.AppInspectorRepositoryImpl
import com.nabdh.storagecleaner.data.repository.DeviceBoosterRepositoryImpl
import com.nabdh.storagecleaner.data.repository.FilePreviewRepositoryImpl
import com.nabdh.storagecleaner.data.repository.PreferencesRepositoryImpl
import com.nabdh.storagecleaner.data.repository.StorageRepositoryImpl
import com.nabdh.storagecleaner.domain.repository.AppInspectorRepository
import com.nabdh.storagecleaner.domain.repository.DeviceBoosterRepository
import com.nabdh.storagecleaner.domain.repository.FilePreviewRepository
import com.nabdh.storagecleaner.domain.repository.PreferencesRepository
import com.nabdh.storagecleaner.domain.repository.StorageRepository
import com.nabdh.storagecleaner.domain.usecase.BoostDeviceUseCase
import com.nabdh.storagecleaner.domain.usecase.BuildSmartCleanInsightsUseCase
import com.nabdh.storagecleaner.domain.usecase.ClassifyFileUseCase
import com.nabdh.storagecleaner.domain.usecase.FindDuplicatesUseCase
import com.nabdh.storagecleaner.domain.usecase.PrepareSafeDeleteUseCase
import com.nabdh.storagecleaner.domain.usecase.SortAndFilterFilesUseCase
class AppContainer(appContext: Context) {
  val classifyFileUseCase = ClassifyFileUseCase()
  val findDuplicatesUseCase = FindDuplicatesUseCase()
  val buildSmartCleanInsightsUseCase = BuildSmartCleanInsightsUseCase(classifyFileUseCase)
  val prepareSafeDeleteUseCase = PrepareSafeDeleteUseCase()
  val sortAndFilterFilesUseCase = SortAndFilterFilesUseCase()
  val preferencesRepository: PreferencesRepository = PreferencesRepositoryImpl(appContext)
  val storageRepository: StorageRepository = StorageRepositoryImpl(appContext, classifyFileUseCase)
  val appInspectorRepository: AppInspectorRepository = AppInspectorRepositoryImpl(appContext)
  val deviceBoosterRepository: DeviceBoosterRepository = DeviceBoosterRepositoryImpl(appContext)
  val filePreviewRepository: FilePreviewRepository = FilePreviewRepositoryImpl(
    context = appContext,
    appInspectorRepository = appInspectorRepository,
    classifyFileUseCase = classifyFileUseCase
  )
  val boostDeviceUseCase = BoostDeviceUseCase(
    deviceBoosterRepository = deviceBoosterRepository,
    preferencesRepository = preferencesRepository
  )
}
