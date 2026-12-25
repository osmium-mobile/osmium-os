# Osmium: libraries are trimmed, the calendar's own code is kept whole because it is also reached by name.
-keep class com.android.calendar.** { *; }
-keep class os.osmium.calendar.** { *; }
# Osmium.map() walks these fields to find every colour of the app.
-keepclassmembers class ws.xsoh.etar.R$color { public static int *; }
-keep class ws.xsoh.etar.R$color
-dontobfuscate
