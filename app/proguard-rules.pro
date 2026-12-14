# Project-specific R8 rules. Room, DataStore and Compose ship their own consumer rules.

# PdfBox-Android (race results PDFs): JPEG 2000 images need an optional library Karvo leaves out; it only reads text.
-dontwarn com.gemalto.jp2.**
# It loads its font and glyph tables by name.
-keep class com.tom_roush.pdfbox.** { *; }
-keep class com.tom_roush.fontbox.** { *; }
