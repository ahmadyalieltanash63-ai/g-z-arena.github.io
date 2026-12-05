# TAB UNLOCKER MDM (source copy)

Source for the TAB UNLOCKER MDM Android app, package `com.tb.factoryreset`. Build with `bash build.sh`; `BUILD.txt` covers the toolchain and `THIRD_PARTY_NOTICES.txt` lists the bundled libraries.

Before building, set `TB_KS_PASS` (keystore password) and `TB_KEY_PASS` (key password, defaults to `TB_KS_PASS`); the script falls back to the placeholder `CHANGE_ME`, which apksigner rejects.
