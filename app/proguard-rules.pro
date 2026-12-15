# Room resolves the generated database implementation by name.
-keepnames class app.acqua.AcquaDb
-keep class app.acqua.AcquaDb_Impl { <init>(); }
# WorkManager persists worker class names across app updates.
-keepnames class app.acqua.** extends androidx.work.ListenableWorker
-keepclassmembers class app.acqua.** extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keepattributes SourceFile,LineNumberTable

-keep class com.google.ai.edge.litertlm.** { *; }
