# NVIDIA model-attempt history

Open Settings, select the configured NVIDIA provider, then Configuration → NVIDIA model
history. The card lists the most recently selected model and opens the last 150 attempts
across NVIDIA providers (filtered to this provider in the settings dialog). Each row records
a requested concrete NVIDIA model ID, whether its response was selected, time, final
outcome, sanitized error category, and the input/output/total counts actually present
in the provider payload. A direct request or manual provider test is identified separately
from an Automatic routing attempt. Missing counters are marked Unknown, not estimated
or replaced with zero. Automatic routes do not double-record delegated calls.

A recovered model failure stays in the history. The successful reply remains the only
reply surfaced in the chat. A final network, authorization, quota or all-model failure
continues to reach the chat/test diagnostic. No fallback replays a partially committed
stream. A losing parallel request is cancelled, not declared unavailable. A probe intentionally stopped after a valid first reply is also cancelled rather than declared failed. Global NVIDIA
key-specific duplicate alerts are suppressed; the key pool's health state itself remains
active.

History is app-private, bounded and excluded from Android cloud backup and device transfer.
It stores no chat text, images, headers, credential, raw exception body or URL. Clearing the
entry list affects this provider only; in-flight requests can subsequently add a new result.
Deleting a provider removes its entries and ignores late completions. Manual tests remain
identified as direct/provider test requests rather than claiming they were automatic
chat selections.
