# PartyVerse remote updates

This repository now includes the first Remote Config integration.

## What this enables

- Firebase Remote Config is initialized when the Android app starts.
- The app fetches and activates the current configuration.
- While the app is in the foreground, the Firebase real-time listener receives newly published Remote Config values.
- The first UI feature wired to Remote Config is a global announcement banner.

## Configure Firebase Remote Config

In Firebase Console, open **Run > Remote Config** for the Firebase project connected to PartyVerse and publish these parameters:

| Parameter | Type | Default | Purpose |
| --- | --- | --- | --- |
| `announcement_enabled` | Boolean | `false` | Show or hide the announcement banner |
| `announcement_title` | String | `Novidades no PartyVerse` | Banner title |
| `announcement_message` | String | empty | Banner message |

Publish the template after changing the values. Devices with PartyVerse open and connected should receive the change through the real-time listener. Devices offline or in the background will pick up the latest values on a later fetch/start.

The app sets a one-hour minimum interval for ordinary fetches. Firebase real-time updates bypass that interval when a published template changes.

## Important limitation

Remote Config changes **data and settings already supported by the installed app**. It does not replace Kotlin/Compose source code, add new native screens, or download executable code.

- Text, announcements, feature flags, game settings, and other values designed to be remote-configurable can change without reinstalling.
- Content stored in Firestore can be changed in Firestore and synchronized according to the app's existing listeners.
- A new native screen, new Kotlin behavior, dependency change, or structural UI change still requires a new Android build and distribution through the chosen update channel.

Google AI Studio exporting a source-code change to GitHub does not itself publish a new Android binary to installed devices. A later phase can add a release pipeline and an in-app update prompt for native builds.

Remote Config values are visible to app clients. Never store passwords, private API keys, signing credentials, or other secrets in Remote Config.
