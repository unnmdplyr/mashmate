# Keep rules for the release build's R8 shrinking. Libraries bring their own rules (Room, Compose,
# kotlinx.serialization, Koin, AboutLibraries); these cover what is only reached by name.

# FastExcel's reader finds its XML parser (Aalto) through the StAX API, which reads the class names from
# META-INF/services and creates them by reflection: keep them under their names, with their constructors.
-keep class com.fasterxml.aalto.stax.InputFactoryImpl { <init>(); }
-keep class com.fasterxml.aalto.stax.OutputFactoryImpl { <init>(); }
-keep class com.fasterxml.aalto.stax.EventFactoryImpl { <init>(); }

# Apache Commons Compress (used by FastExcel) refers to optional zstd and xz codecs that the app does not include
# and never uses: an XLSX file is plain ZIP.
-dontwarn com.github.luben.zstd.ZstdInputStream
-dontwarn org.tukaani.xz.MemoryLimitException
-dontwarn org.tukaani.xz.SingleXZInputStream
-dontwarn org.tukaani.xz.XZInputStream
