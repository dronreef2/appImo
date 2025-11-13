# ProGuard/R8 Configuration for Imóvel Pro
# Otimização e ofuscação para produção

# Mantém classes do Firebase
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }

# Mantém modelos de dados
-keep class com.imovelpro.domain.model.** { *; }
-keep class com.imovelpro.data.model.** { *; }

# Mantém enums
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Mantém construtores de classes de dados
-keepclassmembers class * {
    @androidx.compose.runtime.Composable <methods>;
}

# Remove logs em produção
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int i(...);
    public static int w(...);
    public static int d(...);
    public static int e(...);
}

# Otimização de classes Compose
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-allowaccessmodification
-dontpreverify

# Mantém classes de análise
-keep class * {
    public static native <methods>;
}

# Otimizações específicas para Kotlin
-keep class kotlin.** { *; }
-keep class kotlin.Metadata { *; }
-dontwarn kotlin.**
-keepclassmembers class **$WhenMappings {
    <fields>;
}

# Otimizações para Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-dontwarn androidx.room.paging.**

# Otimizações para Retrofit/Gson
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.google.gson.** { *; }
-dontwarn com.google.gson.**

# Manter classes de navegação
-keep class androidx.navigation.** { *; }

# Otimização para изображения
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5