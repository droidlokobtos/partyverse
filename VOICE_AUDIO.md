# PartyVerse room voice audio

PartyVerse room voice uses a small-room WebRTC peer-to-peer mesh for up to eight room members.

## Runtime flow

- The room microphone control requests Android `RECORD_AUDIO` permission only when the user opts in.
- The app creates one peer connection per other room member (up to seven peers).
- Firestore stores only SDP offer/answer and ICE candidate signaling under `rooms/{roomId}/voiceCalls/{pairId}`.
- Audio media travels peer-to-peer; audio payloads are not written to Firestore.
- Leaving the room closes peer connections and releases the audio device.

## Network requirements

The current engine uses public STUN servers for development. STUN-only connectivity is not reliable on every carrier, corporate, or symmetric-NAT network. A production release should provision TURN credentials from a trusted backend and supply short-lived credentials to the client. Do not embed long-lived TURN secrets in the APK.

## Validation still required

Firestore Emulator tests cover signaling authorization and candidate ownership. Android CI verifies compilation. Before public release, test real devices on different networks, permission denial/retry, Bluetooth/headset routing, speaker/earpiece switching, app background/foreground, and room exit/re-entry. The mesh is intended for rooms of at most eight participants; larger rooms should use an SFU.
