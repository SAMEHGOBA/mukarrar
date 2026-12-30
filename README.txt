مكرّر (Mukarrar) — source tree
==============================

package:            com.sam.mukarrar
app label:          مكرّر
version:            versionCode 8 / versionName 1.6.1
minSdk 26, targetSdk 34, compileSdk 34

WHAT IS NEW IN 1.5
------------------
Scan one picked location instead of internal storage: a USB flash drive, an SD card or
any folder. The pick is an ACTION_OPEN_DOCUMENT_TREE grant that is persisted, because
MANAGE_EXTERNAL_STORAGE only covers shared internal storage and never reaches a
removable volume.

  LocationActivity       the new screen: pick / forget a location, filters, scan
  TreeScanService        foreground service that runs the location scan
  TreeScanner            the scan itself, over document URIs (no file paths anywhere)
  SafTreeSource          DocumentsContract walk, stream reads, deletes, "tree gone" checks
  TreeResultsActivity    duplicates found in the location, with delete
  TreeDeleter            per-file delete that reports the ones that fail
  Locations              the one persisted tree grant + label
  TreeResults            last location scan, saved to files/list, separate from last_scan.json

The internal scan (ScanEngine, ScanService, ResultsActivity, AnalysisEngine, BinStore,
BinActivity, AnalysisActivity) is untouched and still writes last_scan.json.

Also added: the About line «تطوير Sameh Goba» -> https://facebook.com/samehgoba on the
main screen.

WHAT IS NEW IN 1.6.1 (versionCode 8)
------------------------------------
The in-app updater, and nothing else in the app changes.

  Updater          asks the GitHub API for the latest release, shows a card on the main
                   screen, downloads the .apk asset to the cache, checks the SHA-256
                   printed in the release notes and only then opens the installer. A
                   release without a SHA-256 line is refused, and so is a file whose
                   hash does not match: the download is deleted and the card says why.
                   The dismissed version code is remembered in the "updater" prefs.
  ApkProvider      serves cache/update.apk to the installer through
                   content://com.sam.mukarrar.apk/update.apk (read-only). Without it the
                   installer has no URI to open.
  MainActivity     one added line at the end of onCreate: Updater.check(this).
  LocationActivity the "forget place" button and its path line are gone; the pick button
                   now reads "غيّر المكان" once a place is set, and picking a different
                   place releases the old persisted grant.

Manifest: added INTERNET and REQUEST_INSTALL_PACKAGES, and the <provider> for
ApkProvider (authorities com.sam.mukarrar.apk, exported=false,
grantUriPermissions=true). android:debuggable is false.

Build 1.6.1 with the same script:
  VC=8 VN=1.6.1 ./build.sh

HOW 1.6.1 WAS REBUILT AND CHECKED
---------------------------------
The 1.6.1 build sandbox was lost with its source. This tree is the v1.5 source plus
the 1.6.1 delta taken from the shipped APK: Updater and ApkProvider added, the
Updater.check call added to MainActivity, and the LocationActivity pick/forget
change. It was then built with build.sh and compared against the shipped APK:
the compiled AndroidManifest.xml and resources.arsc are byte-identical, 798
methods are byte-identical, and there is no instruction-level difference anywhere
in the app. The only difference is line-number tables in Updater.java and
ApkProvider.java, 12 bytes in classes.dex.


SIGNING
-------
The release keystore is NOT in this tree, and neither is its password. Point the
build at a copy of the keystore that lives outside the tree:

  export MUKARRAR_KS=/somewhere/outside/this/tree/mukarrar-release.keystore
  export MUKARRAR_KS_PASS_FILE=/somewhere/outside/this/tree/password.txt
  ./build.sh

Alias mukarrar; store and key password are the same. Sign with this key only: a
different key means the app Sam already has must be uninstalled first.

HOW TO BUILD (no Gradle, about 10 seconds)
------------------------------------------
Needs JDK 17, Android SDK build-tools 34.0.0 and platforms/android-34. Override the SDK
paths with BT= and AJ= if they are not under $HOME/sdk.
  VC=8 VN=1.6.1 ./build.sh
Pipeline inside build.sh:
  aapt2 compile --dir res -o build/res.zip
  aapt2 link ... --java build/gen --min-sdk-version 26 --target-sdk-version 34 --version-code $VC --version-name $VN
  javac -source 11 -target 11 -classpath android.jar -d build/classes @sources
  d8 --lib android.jar --min-api 26 --output build/dex <classes>
  zip classes.dex into the linked apk, zipalign -f -p 4, apksigner sign
Output: build/signed.apk

TESTS
-----
  tests/run-tests.sh        (JDK only, no Android SDK, no device)
Runs TreeScanner and TreeDeleter against a fake document tree over a temp directory:
duplicate group found through document URIs, the size -> partial hash -> full hash
ladder, a drive that stops resolving mid-scan, per-file delete failures, cancel, and
unreadable files. Android glue (picker, DocumentsContract, services, screens) is not
covered by it.

NOTES
-----
- The tree is a decompile-rebuild of the v1.3/v1.4 APK; structure and decompiled style
  are kept on purpose. The UI is built entirely in code (no layout XML), palette and
  cards live in Ui.java.
- The app is androidx-free and built without Gradle, so the new screen uses the same
  hand-rolled Material-style components and the same dark palette as the rest of the app.
- Delete from a picked location is permanent: a removable volume has no .mukarrar_bin,
  so the confirm dialog says so before anything is deleted. The internal flow still moves
  to the bin.
- If the volume is unplugged mid-scan the scan stops with a plain Arabic line; if the
  remembered location is missing at launch the app says so and offers to pick again
  instead of falling back to internal storage.
