# Release checklist

Both apps are built and checked automatically on every push (GitHub Actions: "iOS build" and "Android build"). These are the steps only you can do, because they need your developer accounts and signing keys.

## Before either store

- [ ] Publish `store/privacy-policy.md` at a public URL (for example akiskounellis.com/daily-tasks/privacy) and fill in your contact email.
- [ ] Publish a support page with a contact method (it can be the same page).
- [ ] Check the app name is free in both stores. Fallback: "Daily Tasks: Tally To-Do".
- [ ] Test on real devices with VoiceOver (iPhone) and TalkBack (Android), at the largest text size, in landscape, and in light and dark.

## iOS: App Store

Needs: a Mac with Xcode 26 and the Apple Developer Program (paid yearly membership).

1. [ ] Enrol in the Apple Developer Program at developer.apple.com.
2. [ ] Open `ios/DailyTasks.xcodeproj` in Xcode.
3. [ ] Target DailyTasks > Signing & Capabilities: choose your Team. Keep "Automatically manage signing" on. Xcode registers the bundle ID `com.akiskounellis.dailytasks`.
4. [ ] Run on the Simulator and on your iPhone. Take screenshots on the iPhone 17 Pro Max Simulator (File > Save Screen).
5. [ ] In App Store Connect (appstoreconnect.apple.com): My Apps > + > New App. Platform iOS, name, bundle ID, SKU `dailytasks-ios-001`.
6. [ ] Fill in the listing from `store/app-store-listing.md`. App Privacy: "Data Not Collected".
7. [ ] In Xcode: choose "Any iOS Device (arm64)", then Product > Archive. In the Organizer: Distribute App > App Store Connect > Upload.
8. [ ] Optional but recommended: test the build in TestFlight first.
9. [ ] Attach the build to version 1.0.0, add the screenshots and review notes, then Submit for Review. Review usually takes a day or two.

For later updates, raise `MARKETING_VERSION` (for example 1.0.1) and `CURRENT_PROJECT_VERSION` (build number) in the target's build settings.

## Android: Google Play

Needs: a Google Play Console developer account (one-time fee) and Android Studio (any OS).

1. [ ] Create the developer account at play.google.com/console and complete identity verification.
2. [ ] Create your upload key once and keep it safe (back it up; losing it means asking Google for a reset):
   ```bash
   keytool -genkeypair -v -keystore daily-tasks-upload.jks -alias upload -keyalg RSA -keysize 2048 -validity 10000
   ```
   Put the `.jks` file in `android/`, which `.gitignore` already excludes.
3. [ ] Copy `android/keystore.properties.example` to `android/keystore.properties` and fill in the passwords. It is never committed.
4. [ ] Build the signed bundle: `cd android && ./gradlew bundleRelease`. Output: `android/app/build/outputs/bundle/release/app-release.aab`.
5. [ ] In Play Console: Create app, then fill in Store listing and App content from `store/google-play-listing.md`. Data safety: no data collected or shared.
6. [ ] Turn on Play App Signing (the default) and upload the `.aab`.
7. [ ] **New personal developer accounts:** run a closed test with at least 12 testers for 14 days in a row before you can apply for production access. Organisation accounts can skip this.
8. [ ] Promote the release to Production and submit for review.

For later updates, raise `versionCode` (by 1 each upload) and `versionName` in `android/app/build.gradle.kts`.

## After launch

- [ ] Reply to reviews, and watch crash reports in App Store Connect and Play Console (Android vitals).
- [ ] Each year: keep the Android target API level at Google's current requirement, and rebuild iOS with the latest Xcode.
