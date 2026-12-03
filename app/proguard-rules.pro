# Room, WorkManager and Compose ship their own consumer rules.
# Keep WorkManager workers instantiated by reflection.
-keep class * extends androidx.work.ListenableWorker { *; }
