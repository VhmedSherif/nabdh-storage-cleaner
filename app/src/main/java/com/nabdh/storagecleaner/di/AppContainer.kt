package com.nabdh.storagecleaner.di
import android.content.Context
import com.nabdh.storagecleaner.data.repository.AppInspectorRepositoryImpl
import com.nabdh.storagecleaner.data.repository.FilePreviewRepositoryImpl
import com.nabdh.storagecleaner.data.repository.PreferencesRepositoryImpl
import com.nabdh.storagecleaner.data.repository.StorageRepositoryImpl
import com.nabdh.storagecleaner.domain.repository.*
import com.nabdh.storagecleaner.domain.usecase.*
class AppContainer(appContext: Context) {
  val classifyFileUseCase = ClassifyFileUseCase()
  val findDuplicatesUseCase = FindDuplicatesUseCase()
  val buildSmartCleanInsightsUseCase = BuildSmartCleanInsightsUseCase(classifyFileUseCase)
  val prepareSafeDeleteUseCase = PrepareSafeDeleteUseCase()
  val sortAndFilterFilesUseCase = SortAndFilterFilesUseCase()
  val preferencesRepository: PreferencesRepository = PreferencesRepositoryImpl(appContext)
  val storageRepository: StorageRepository = StorageRepositoryImpl(appContext, classifyFileUseCase)
  val appInspectorRepository: AppInspectorRepository = AppInspectorRepositoryImpl(appContext)
  val filePreviewRepository: FilePreviewRepository = FilePreviewRepositoryImpl(
    context = appContext,
    appInspectorRepository = appInspectorRepository,
    classifyFileUseCase = classifyFileUseCase
  )
}
