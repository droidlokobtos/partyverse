# PartyVerse room voice — WebRTC MVP

## What is implemented
- Native WebRTC audio tracks for the room microphone.
- Peer-to-peer mesh connections for up to eight room members (up to seven remote peers per device).
- Firestore offer/answer and ICE-candidate signaling under `rooms/{roomId}/voiceCalls/{pairId}`.
- The microphone button in the live room now requests Android microphone permission, joins the voice mesh, and toggles the actual local WebRTC audio track.
- Firestore rules restrict call documents and ICE candidates to the two authenticated members in the room.
- Audio media is transported by WebRTC; Firestore stores signaling metadata only, not microphone audio.

## Connectivity requirement before production
The client currently uses public STUN servers for development connectivity. STUN alone cannot establish media paths on every carrier, corporate Wi-Fi, symmetric NAT, or restrictive firewall.

Before a public release, configure a TURN service and issue short-lived TURN credentials from a trusted backend. Do not put TURN passwords or provider API secrets in the Android app, Remote Config, or this repository. Verify calls across mobile data and separate Wi-Fi networks.

## Scaling note
This implementation is a mesh MVP. With eight participants, each phone may send audio to as many as seven peers. For a larger public service, or for predictable performance on lower-end devices, migrate the room media plane to an SFU (for example, a managed WebRTC SFU) while retaining authenticated room membership and moderation rules.

## Validation status
The Android source, Gradle dependency, UI wiring, and Firestore rules/tests are committed on the feature branch. A successful Android build, Firestore Emulator test run, and two-device network test are still required before treating the feature as production-ready.
