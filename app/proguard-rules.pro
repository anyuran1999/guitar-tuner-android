# 吉他调音器混淆规则
# Compose / Kotlin 协程由库自带 consumer-rules 处理，这里仅做必要补充

# 保留注解，Compose 运行时需要
-keepattributes *Annotation*
-keepattributes SourceFile,LineNumberTable

# 保留 Compose 可组合函数入口（GlobalSignature 混淆可能破坏 @Composable 元数据）
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# 协程 dispatcher 工厂由反射查找
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}

# 本应用数据类仅内存使用、不序列化，无需额外 keep
