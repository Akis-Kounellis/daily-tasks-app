# Release checklist

Both apps are built, signed and uploaded by GitHub Actions, so you don't need Xcode or Android Studio. These steps are the one-time setup that Apple and Google only allow from your own account in a browser.

Secrets go in **GitHub > daily-tasks-app > Settings > Secrets and variables > Actions > New repository secret**. They are encrypted, and nobody (including Claude) can read them back.

## 0. Before either store

- [ ] Publish `store/privacy-policy.md` at a public URL (for example akiskounellis.com/daily-tasks/privacy) and fill in your contact email.
- [ ] Publish a support page with a contact method (it can be the same page).

## 1. Apple: one-time setup

1. [ ] **Register the bundle ID.** developer.apple.com/account > Certificates, IDs & Profiles > Identifiers > **+** > App IDs > App. Description `Daily Tasks`, Bundle ID **Explicit** `com.akiskounellis.dailytasks`. No capabilities needed. Continue > Register.
2. [ ] **Create the app.** appstoreconnect.apple.com > Apps > **+** > New App. Platform iOS, Name `Daily Tasks` (fallback `Daily Tasks: Tally To-Do`), Primary language English (U.S.), Bundle ID `com.akiskounellis.dailytasks`, SKU `dailytasks-ios-001`, User access Full.
3. [ ] **Create an API key.** App Store Connect > Users and Access > Integrations > App Store Connect API > Team Keys > **+**. Name `GitHub release`, Access **Admin** (needed so GitHub can create the signing certificate). Download the `.p8` file (you can only download it once) and note the **Key ID** and the **Issuer ID** shown above the list.
4. [ ] **Find your Team ID.** developer.apple.com/account > Membership details > Team ID (10 characters).
5. [ ] **Add 4 GitHub secrets:**

   | Secret name | Value |
   | --- | --- |
   | `APPLE_TEAM_ID` | Your Team ID |
   | `ASC_KEY_ID` | The API key's Key ID |
   | `ASC_ISSUER_ID` | The Issuer ID |
   | `ASC_KEY_P8` | Open the `.p8` file in a text editor and paste everything, including the BEGIN and END lines |

6. [ ] **Upload a build.** GitHub > Actions > "iOS release (TestFlight / App Store)" > Run workflow (version `1.0.0`). About 10 minutes, then Apple processes it for 5 to 30 minutes.
7. [ ] **Fill in the listing** in App Store Connect from `store/app-store-listing.md`. App Privacy: "Data Not Collected". Screenshots: the 6.9" set from the `screenshots-ios` branch.
8. [ ] Optional: install from TestFlight on your iPhone and try it (including VoiceOver).
9. [ ] On the version page, select the build, then **Submit for Review**.

## 2. Google: one-time setup

1. [ ] **Add the 4 signing secrets** from `android-signing-secrets.txt` (in the zip Claude sent): `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`. Keep the zip in a safe place (a password manager is ideal), because it's your upload key.
2. [ ] **Create the app.** play.google.com/console > Create app. Name `Daily Tasks`, default language English (United States), App, Free, accept the declarations.
3. [ ] **Build the first bundle.** GitHub > Actions > "Android release (Google Play)" > Run workflow (version `1.0.0`). When it finishes, open the run and download the `.aab` from **Artifacts** (unzip it).
4. [ ] **First upload by hand** (Google requires this once). Play Console > Daily Tasks > Test and release > Testing > Internal testing > Create new release. Keep Play App Signing on (the default), upload the `.aab`, then Save. Add yourself as a tester to try it on your phone.
5. [ ] **Let GitHub upload future versions.**
   - console.cloud.google.com > create a project (for example "Daily Tasks release") > APIs & Services > Enable **Google Play Android Developer API**.
   - IAM & Admin > Service accounts > Create service account (name `github-release`, no roles needed) > open it > Keys > Add key > JSON. A `.json` file downloads.
   - Play Console > Users and permissions > Invite new users > paste the service account's email > App permissions: Daily Tasks > grant "Release apps to testing tracks", "Release to production, exclude devices, and use Play App Signing" and "Manage testing tracks". Invite.
   - Add GitHub secret `PLAY_SERVICE_ACCOUNT_JSON` with the whole contents of the `.json` file.
6. [ ] **Fill in the store listing and App content** from `store/google-play-listing.md` (data safety: no data collected or shared). Graphics are in `store/graphics/`; screenshots are on the `screenshots-android` branch.
7. [ ] **New personal developer accounts:** run a closed test with at least 12 testers for 14 days in a row, then apply for production access in the Dashboard. (Organisation accounts skip this.)
8. [ ] **Release to production:** run "Android release" with track `production`. Use status `draft` and send it for review in Play Console, or `completed` once the app is already live.

## Releasing updates later

- Run the release workflow again with the new version number (for example `1.0.1`). Build numbers count up automatically.
- iOS: create the new version in App Store Connect, pick the uploaded build and submit.
- Android: choose the track and status in the workflow form.

## After launch

- [ ] Reply to reviews, and watch crash reports in App Store Connect and Play Console (Android vitals).
- [ ] Each year: keep the Android target API level at Google's current requirement, and let the iOS workflow use the latest Xcode (it picks the newest automatically).
