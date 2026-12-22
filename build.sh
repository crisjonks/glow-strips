set -e
J=sdk.jar
[ -f $J ] || curl -fLo $J https://raw.githubusercontent.com/Sable/android-platforms/master/android-33/android.jar
rm -rf build; mkdir -p build/classes
javac -nowarn -source 8 -target 8 -bootclasspath $J -d build/classes src/com/crisjonks/glow/*.java
dalvik-exchange --dex --output=build/classes.dex build/classes
aapt package -f -M AndroidManifest.xml -S res -A assets -I $J -0 arsc -F build/u.apk
(cd build && aapt add u.apk classes.dex >/dev/null)
zipalign -f 4 build/u.apk build/a.apk
[ -f glow.keystore ] || keytool -genkeypair -keystore glow.keystore -storepass glowstrips -keypass glowstrips -alias glow -keyalg RSA -keysize 2048 -validity 10000 -dname CN=crisjonks
apksigner sign --ks glow.keystore --ks-pass pass:glowstrips --out docs/glow-strips.apk build/a.apk
apksigner verify docs/glow-strips.apk
