# ==============================================================================
# AGP 9 / R8 Full Mode hardened rules
# ==============================================================================

# 1. Room & WorkManager (CRITICAL: Glance pulls WorkManager transitively; AGP 9 R8 Full Mode strips WorkDatabase_Impl.<init>()!)
-keep class * extends androidx.room.RoomDatabase {
    public <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }
-keep class * implements androidx.startup.Initializer {
    public <init>();
}
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class * extends androidx.work.InputMerger {
    public <init>();
}

# 2. DataStore Preferences & Glance Protobuf reflection fields
-keepclassmembers class * extends androidx.datastore.preferences.protobuf.GeneratedMessageLite {
    <fields>;
}
-keepclassmembers class * extends androidx.glance.appwidget.protobuf.GeneratedMessageLite {
    <fields>;
}

# 3. Lifecycle ViewModels (prevent R8 full-mode vertical class merging of AndroidViewModel)
-keep class androidx.lifecycle.ViewModel { *; }
-keep class androidx.lifecycle.AndroidViewModel { *; }
-keep class * extends androidx.lifecycle.ViewModel {
    <init>(...);
}
-keep class * extends androidx.lifecycle.AndroidViewModel {
    <init>(...);
}

# 4. Jetpack Glance widgets, receivers & ActionCallbacks instantiated via reflection
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class * implements androidx.glance.appwidget.action.ActionCallback {
    public <init>();
}

# 5. NotificationListenerService
-keep class * extends android.service.notification.NotificationListenerService { *; }

# 6. Kotlinx Serialization models, enums & serializers
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kyrylo.conversationswidget.m3.data.model.**$$serializer { *; }
-keepclassmembers class com.kyrylo.conversationswidget.m3.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.kyrylo.conversationswidget.m3.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers enum com.kyrylo.conversationswidget.m3.data.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 7. App entry points
-keep class com.kyrylo.conversationswidget.m3.ConversationsWidgetApp { *; }
-keep class com.kyrylo.conversationswidget.m3.MainActivity { *; }
-keep class com.kyrylo.conversationswidget.m3.launch.OpenConversationActivity { *; }
-keep class com.kyrylo.conversationswidget.m3.service.ConversationsNotificationListener { *; }
-keep class com.kyrylo.conversationswidget.m3.widget.ConversationsWidgetReceiver { *; }
-keep class com.kyrylo.conversationswidget.m3.widget.ConversationsGlanceWidget { *; }
