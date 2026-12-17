package com.example.homealbum.utils

import com.example.homealbum.model.AutoUploadFrequency
import com.example.homealbum.workers.AutoUploadCoordinatorScheduler

class FakeCoordinatorScheduler : AutoUploadCoordinatorScheduler {
    var coordinatorScheduled = false
    var workerId = ""
    var coordinatorCancelled = false
    var autoUploadFrequency = AutoUploadFrequency.DAILY
    override fun scheduleSyncUpload(workerId: String, frequency: AutoUploadFrequency) {
        coordinatorScheduled = true
        this.workerId = workerId
        this.autoUploadFrequency = frequency
    }

    override fun cancelCoordinator() {
        coordinatorCancelled = true
    }
}