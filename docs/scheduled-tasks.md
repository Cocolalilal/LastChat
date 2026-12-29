# Scheduled tasks (Android)

Open a **saved conversation with at least one message → toolbar ⋮ → Scheduled tasks**. Select **Chat reply** or **Phone or screen**, enter the task and choose a local date and time. Results, failures, cancellations and pending approvals stay in that same sheet. The optional alert opens the conversation. English and Hindi strings are included; other locales fall back to English.

Alternatively, enable the character’s **Notifications** local tools and ask it: “हर रोज़ शाम 6 बजे मेरे लिए तीन वीडियो आइडिया लिखना।” A model with tool calling can propose `schedule_task`; approving its arguments schedules the same task. An explicit-offset date/time is required, and recurring chat requests require a matching named time zone (`Asia/Kolkata`, for example). If the model has no tools, the manual picker still works.

| Type | At the chosen time |
| --- | --- |
| Chat | Only the explicitly scheduled text is sent to the configured model. The private result can be read and selected under Details. No tools, previous messages, or file attachments are sent. Local models do not require a network constraint; hosted models need a connection and still have provider quotas. |
| Phone / screen | A reminder waits for you. **Open draft** fills an empty composer but does not send. You inspect/send it, start an attended phone session and grant existing Android permissions in the foreground. A scheduled request by itself cannot tap, capture, upload or publish. |

**Timing and retention.** The native picker supports one-time, daily and weekly schedules. It uses one WorkManager request per generation, not an exact alarm or minute-by-minute poll. Android power modes, device shutdown, force-stop and network availability affect delivery. Repeating schedules pin the creation time zone and wall-clock time; missed dates are skipped instead of replayed in a burst. Subsequent spring-forward gaps are skipped, and autumn overlaps run only once. Phone/screen reminders wait for foreground handoff before their next occurrence. A failed model run does not automatically retry; resume or edit it. Pause invalidates the current generation, while **Edit schedule → Save and schedule** explicitly replaces it. The latest completed answer remains available. Clearing app data or uninstalling removes schedules.

Prompts/results live in a private, non-backup DataStore, not WorkManager data or notification text. Deleting the conversation removes its tasks. Queued/running tasks can be cancelled; an interrupted remote request is not automatically billed twice. Each result keeps up to 16,384 characters; each prompt accepts up to 4,096. At most 64 outstanding tasks and 40 entries per chat; only 64 completed results are retained globally at the next enqueue. Existing assistant reminders remain available.

Android background timing: https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
