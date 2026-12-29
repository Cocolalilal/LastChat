# Scheduled tasks (Android)

Open a **saved conversation with at least one message → toolbar ⋮ → Scheduled tasks**. Select **Chat reply** or **Phone or screen**, enter the task and choose a local date and time. Results, failures, cancellations and pending approvals stay in that same sheet. The optional alert opens the conversation. English and Hindi strings are included; other locales fall back to English.

Alternatively, enable the character’s **Notifications** local tools and ask it: “आज शाम 6 बजे मेरे लिए तीन वीडियो आइडिया लिखना।” A model with tool calling can propose `schedule_task`; approving its arguments schedules the same task. An explicit-offset date/time is required. If the model has no tools, the manual picker still works.

| Type | At the chosen time |
| --- | --- |
| Chat | Only the explicitly scheduled text is sent to the configured model. The private result can be read and selected under Details. No tools, previous messages, or file attachments are sent. Local models do not require a network constraint; hosted models need a connection and still have provider quotas. |
| Phone / screen | A reminder waits for you. **Open draft** fills an empty composer but does not send. You inspect/send it, start an attended phone session and grant existing Android permissions in the foreground. A scheduled request by itself cannot tap, capture, upload or publish. |

**Timing and retention.** This is a one-time WorkManager request, not an exact alarm or minute-by-minute poll. Android power modes, device shutdown, force-stop and network availability affect delivery. The stored instant is fixed at creation; a later device time-zone change only changes its local display. Ambiguous daylight-saving times use the first future occurrence; nonexistent times must be corrected. Clearing app data or uninstalling removes schedules.

Prompts/results live in a private, non-backup DataStore, not WorkManager data or notification text. Deleting the conversation removes its tasks. Queued/running tasks can be cancelled; an interrupted remote request is not automatically billed twice. Each result keeps up to 16,384 characters; each prompt accepts up to 4,096. At most 64 outstanding tasks and 40 entries per chat; only 64 completed results are retained globally at the next enqueue. Existing assistant reminders remain available.

Android background timing: https://developer.android.com/develop/background-work/background-tasks/persistent/getting-started/define-work
