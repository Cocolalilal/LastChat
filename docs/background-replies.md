# Keep active chat replies running when minimized

This update retains the existing LastChat design and follows Android foreground-service rules.
It protects **already-started, user-initiated** chat requests for up to 10 minutes per service
session, using one low-importance notification. It performs no microphone capture, holds no
extra wake lock, downloads no models, and never starts a new inference.

- Display settings → Keep replies running when minimized (default enabled). Android notification
  permission and the Active chat replies channel must both be enabled. If the system refuses
  the foreground service, the normal app-scoped request still runs while the process is alive.
- The status notification shows only the number of active chat replies. Open returns to the
  relevant chat. Changing the display setting off stops this protection. Stop cancels only the jobs represented by that notification, not a later
  replacement or a scheduler/remote API job. Foreground protection ends when these jobs finish,
  or after the ten-minute local bound, or on an OS timeout. No automatic foreground restart.
- Regular and live-voice typed/transcribed messages share the same chat generation pipeline.
  Voice input still halts when the app/dialog loses focus. No background microphone,
  automatic wake-word monitoring or new voice inference is added. This is background **text**
  generation; existing, opt-in, already-queued local speech playback is unchanged.
- Chats that are stored normally already save the user message and periodic streamed progress.
  Tiny local markers record possible unfinished UI-started replies with only conversation IDs.
  When process interruption is detected on reopening a chat, show a warning, retaining the
  latest saved history. The warning does not rerun a prompt, re-charge a provider, execute
  a tool, or repeat an upload. Check any external action before manually retrying. The marker
  is intentionally conservative (even a response that finished just before a process exit
  might still carry it). Temporary chats store no recovery marker. Last tokens since the
  previous database checkpoint may be lost. Marker data is excluded from backups.
- If a stored user-started reply fails while minimized, the warning is retained and a generic notification is sent when completion notifications are enabled. Each completed-chat notification now uses its own conversation identity instead of one
  global ID, so finishing one chat does not overwrite another.
- If Android force-stops/kills the process, network access is lost, notifications are disabled,
  or provider/device limits intervene, continuous generation is not guaranteed. The new
  foreground service uses dataSync only while a visible, user-started request exists, with a
  short local timeout far below Android's shared quota. See [Android foreground start
  restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start)
  and [dataSync timeout rules](https://developer.android.com/develop/background-work/services/fgs/timeout).

## Device acceptance test

1. Enable notifications and background reply setting. Start a streaming text or live-voice
   chat while LastChat is visible; minimize it. Check that the notification persists and the
   response continues. Reopen and verify saved text. Microphone indicator must disappear.
2. Start two different chats. Stop the replies using the active notification and verify no later
   replacement is canceled. Repeat with permission denied: no foreground service should start.
3. Kill/force-stop the process during a deliberately harmless mock response. Reopen after launch:
   verify a possible interruption warning without any new provider request. Dismiss; it should
   not reappear unless there is another real interrupted turn.
4. Repeat with a temporary chat, Android 15/16 dataSync timeout and battery saver. There must be
   no surviving recording, no automatic replay and no service after completion/timeout.
