package com.barisdincer.circlekeep.ui

import com.barisdincer.circlekeep.data.NetworkBackup

data class SyncUiState(
    val isSyncing: Boolean = false,
    val permissionGranted: Boolean = true,
    val matchedCalls: Int = 0,
    val lastSyncedAt: Long? = null,
    val message: String? = null,
)

data class BackupUiState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val pendingRestore: NetworkBackup? = null,
)
