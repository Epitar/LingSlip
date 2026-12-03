# 青苓笺 R8 规则
# Room 生成的实现类
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.paging.**

# Kotlin 元数据
-keepattributes *Annotation*, InnerClasses, Signature, SourceFile, LineNumberTable

# Compose 由 AGP 与 Compose 自带 consumer rules 处理
