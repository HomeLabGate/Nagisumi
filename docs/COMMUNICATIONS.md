# Nagisumi Messages and Phone

Build two optional standalone Android apps in the Nagisumi design language. Keep them separate
from Home and from each other. The shell should open quickly and make the next action obvious;
don't add cloud accounts, trackers, or access to contacts to make the first preview work.

## Initial previews

- **[Phone](https://github.com/HomeLabGate/Nagisumi-Phone)**: a keypad for ordinary phone numbers. An explicit action opens the current
  system dialer with that number. The preview never places a call itself, reads call logs or
  contacts, or asks to replace the default dialer.
- **[Messages](https://github.com/HomeLabGate/Nagisumi-Messages)**: a local SMS composer. An explicit action opens the user's chosen SMS app with
  the draft for review. The preview never sends directly, reads the inbox or contacts, requests
  the SMS role, or stores drafts in a server or backup.

Use synthetic numbers and text in development. “Handoff” is not the same as being a default
phone or SMS app. Neither prototype is included in Nagisumi v0.1.0.

## Becoming a default app later

- **[Phone](https://github.com/HomeLabGate/Nagisumi-Phone)**: follow Android's [default phone app contract](https://developer.android.com/develop/connectivity/telecom/dialer-app).
  Design the incoming and ongoing-call controls around Telecom and test role acquisition and
  revocation, lock-screen behavior, hardware controls, dual SIM, and fallback to the system
  dialer. Keep emergency calling on Android's supported path. Do not simulate a real emergency
  call on a personal or live network to test the app.
- **[Messages](https://github.com/HomeLabGate/Nagisumi-Messages)**: follow the [default SMS requirements](https://developer.android.com/guide/topics/permissions/default-handlers)
  and the [Telephony provider contract](https://developer.android.com/reference/android/provider/Telephony).
  Implement and test receive/send, notifications, MMS and carrier edge cases with synthetic
  messages before claiming a complete default SMS app. Treat RCS as separate work, not a
  feature of the SMS composer. Read or write the device's message store only as needed after
  the user explicitly selects the app and grants the appropriate access.

Do not switch a user's daily phone defaults or inspect existing messages during QA. Each app's
own code uses GPL-3.0-or-later and carries the project's original notices.
