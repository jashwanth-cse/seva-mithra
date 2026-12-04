# Release signing and update continuity

The v0.1.0 APK is signed with a locally generated release key. The key and `offline-demo/android-user/release-signing.properties` are deliberately ignored by Git. Keep both in a secure, backed-up location accessible to the project owner. Future Android updates for the same application ID must be signed with this same key.

The Gradle release build reads those local properties and produces `offline-demo/build/outputs/apk/release/sevamithra-offline-demo-release.apk`. No password or private key is in the repository. A signed build can be verified with Android SDK `apksigner verify --verbose` and `zipalign -c -v 4`.

The public MVP permits screenshots for demo recording. This is a deliberate build setting, not a security guarantee for personal documents. Disable capture and complete the wider security controls before a sensitive-document release.
