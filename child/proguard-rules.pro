# NanoHTTPD and kotlinx.serialization reflectively construct classes; keep DTOs.
-keep class com.bradguard.common.** { *; }
-keepclassmembers class com.bradguard.child.data.db.** { *; }
-keep class org.nanohttpd.** { *; }
