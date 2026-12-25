# 0035. `core:webview`: web pages that stay on allowed sites

- Status: Proposed
- Date: 2026-12-25
- Decided by: KMP-5601 in `docs/ROADMAP.md`

## Context and problem statement

Apps show pages they don't build natively: help, terms, a payment step. A web view is also a way in: a URL from a push or a deep link can lead it to any site, that site can imitate the app, and scripts or readable files make it worse. Android's and iOS's web views have different defaults and different callbacks, so a feature that uses them directly repeats those decisions, and forgets some.

## Considered options

1. **Only the browser** (`ExternalActions`), or Custom Tabs and `SFSafariViewController`. Safest, and still right for any page that isn't yours. The app can't know what happened on the page.
2. **A multiplatform web view library.** Less code here, but their defaults are open (scripts on, any URL), and the checks below have to be added around them.
3. **A small module of our own** over `WebView` and `WKWebView`.

## Decision

Option 3, closed by default. Option 1 stays the way to open every other page.

1. **The environment names the sites** (`<ENV>_CORE_WEBVIEW_ALLOWED_SITES_STRING`): host names, `*.example.com`, or `none`. A site's plain address (`https://help.example.com/`) counts as its host name. Only `https`, without a port or a user name. An entry that isn't a host name stops the app at start-up.
2. **`WebPage` takes a `WebAddress`, not a string.** Only `WebSites.address(url)` makes one, so a URL that wasn't checked doesn't compile.
3. **The page can't leave the sites.** One common function (`decide`) answers for both platforms. A tapped link that leads elsewhere is given to the screen; a redirect, script or form is stopped before it is sent.
4. **Scripts are off** unless the page asks for them with `javaScript = true`. **Files on the device are never readable**: there is no parameter for it, because no page of a website needs it.
5. **Features never see the platform's web view** (Konsist, `PlacementTest`). The module depends only on `core:common`; the loading and error views are slots, so they come from the design system.

6. **A page and the app talk in typed messages** (`WebBridge<FromPage, ToPage>`, KMP-5602): `@Serializable` sealed types, sent as JSON text over the same `window.appBridge` on both platforms. Android uses `WebViewCompat.addWebMessageListener` from `androidx.webkit` (**new library**, Android only, inside this module): the platform's own `addJavascriptInterface` answers to every page and every iframe. iOS uses `WKScriptMessageHandler` and checks the frame's site itself. Only the page itself on an allowed site is heard. The page speaks first; what the app sends before that waits. A message the app can't read is dropped and reported without its text. A WebView without message listeners (older than 2021) shows the failure view instead of a page that can't talk.
7. **A page can ship with the app** (`BundledPages`, KMP-5906): it goes through the same `WebPage`, checks and bridge as a website, on an address of its own (`https://app.invalid/`) that no site can have. Android answers the request itself, iOS loads the text with that address as its base. A `file://` page would need file access, which point 4 rules out.

## Consequences

- Good: a help page is one composable and one environment value.
- Good: a message is a Kotlin type with its fields checked, and the same script works on both platforms.
- Good: a new way to leave the page has one place to be stopped.
- Bad: the environment value is one more key to set. It is `none` on CI unless the repo sets it.
- Bad: a page that opens the next one by sending a form (POST) isn't noticed by Android's bridge: a message sent before the new page has spoken is lost.
- Bad: content a page embeds from another site (an iframe) is loaded; only the page itself is held to the list. Put only sites you control in it.
- Bad: turning the device starts the page again, so a long web form can lose its text.
- Bad: Compose's test scene on iOS can't hold a native view, so the composable `WebPage` is tested on Android only. On iOS the tests run on the web view and its delegate, without Compose around them.
