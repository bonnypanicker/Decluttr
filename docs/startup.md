# Startup budget

Cold launch work is split into two phases, and each has a rule:

| Phase | Budget | Rule |
| --- | --- | --- |
| `Application.onCreate` | 120 ms | No disk, network or Play services work. Singletons may be constructed, but their constructors must stay cheap. |
| `MainActivity.onCreate` → nav graph | 160 ms | Nothing inflates a destination before the signed-in state is known. |
| Launch to first frame | 900 ms | No `WebView`, no Chromium, no Play Billing connection before the first frame. |
| Skipped frames | 10 | A launch that drops more than this has main-thread work that belongs elsewhere. |

## Measuring

```
powershell -ExecutionPolicy Bypass -File tools/startup-check.ps1
```

The script cold-starts the installed debug build three times, reads the
`DecluttrStartup` markers and the launch time Android reports, and exits non-zero
when a budget is missed. `-Runs 5` for a tighter median, `-MaxAppOnCreateMs` and
friends to adjust a budget for a slow device.

`adb logcat -s DecluttrStartup:D Choreographer:I` shows the same markers live.

## Why these two rules exist

**Nothing heavy in `Application.onCreate`.** Hilt injects the singletons there, so
a singleton constructor that touches FirebaseAuth (loads the persisted user from
disk), builds a `BillingClient` or opens a socket puts that cost on the launch
path. Move the body of such an `init` block into the repository's IO scope, and
build expensive clients lazily. `BillingRepositoryImpl` and `AppRepositoryImpl`
are the worked examples.

**No destination before the signed-in state.** `app:navGraph` in
`activity_main.xml` makes `NavHostFragment` inflate the graph's own start
destination while the layout is inflated - the onboarding screen and its WebView -
before `MainActivity` has decided who is signed in. `MainActivity` owns the start
destination, so `activity_main.xml` declares no graph and the test in
`MainActivityNavHostTest` keeps it that way. `DecluttrApp` must not create a
throwaway WebView on idle either; the first WebView is created by `AuthFragment`
only when `authFragment` is actually the chosen destination.
