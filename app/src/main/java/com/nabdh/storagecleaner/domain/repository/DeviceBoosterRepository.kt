package com.nabdh.storagecleaner.domain.repository
import com.nabdh.storagecleaner.domain.model.*
interface DeviceBoosterRepository {
  fun readRamStatus(): RamStatus
  suspend fun performQuickBoost(protectedPaths: Set<String>): BoostReport
}
