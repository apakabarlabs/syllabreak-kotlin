beforeSettings {
    caches {
        cleanup = Cleanup.ALWAYS
        releasedWrappers { setRemoveUnusedEntriesAfterDays(3) }
        snapshotWrappers { setRemoveUnusedEntriesAfterDays(3) }
        downloadedResources { setRemoveUnusedEntriesAfterDays(3) }
        createdResources { setRemoveUnusedEntriesAfterDays(1) }
        buildCache { setRemoveUnusedEntriesAfterDays(1) }
    }
}
