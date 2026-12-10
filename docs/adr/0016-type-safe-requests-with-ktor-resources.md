# 0016. Type-safe requests with Ktor Resources

- Status: Accepted (by the owner, 2026-12-09)
- Date: 2026-12-09 (amended 2026-12-10: file name per resource, `href` without the leading slash)

## Context and problem statement

Requests are built from string paths and query-name constants (`ArticlesEndpoints.ARTICLES = "v4/articles/"`, `parameter(Query.LIMIT, limit)`), so the compiler checks nothing about a URL (review N-1). Ktor's own Resources plugin (`io.ktor:ktor-client-resources`, part of Ktor, KMP) builds URLs from `@Serializable` classes.

## Decision

1. **Library:** `ktor-client-resources` in the `ktor-common` bundle, on the same `ktor` version. `install(Resources)` goes in `createHttpClient`. The `defaultRequest` base URL and the environment config don't change.
2. **Where resources live:** `internal` in the feature's `data` module, package `remote.resource`, one file per top-level resource named after it (`remote/resource/Articles.kt`; ktlint's `filename` rule requires that name). Never in core, never public.
3. **Shape:**
   - one class per API resource, named after it (`Articles`), with nested classes for sub-paths;
   - path parameters as properties in `{}`;
   - query parameters as constructor properties. Optional ones default to `null`, so they are left out of the URL.

   ```kotlin
   @Serializable @Resource("v4/articles/")
   internal class Articles(val limit: Int? = null, val offset: Int? = null) {
       @Serializable @Resource("{id}/")
       class ById(val parent: Articles = Articles(), val id: Long)
   }
   ```
4. **Relative paths:**
   - Resource paths have **no leading slash**, so they resolve under the `defaultRequest` base URL, base path included (`https://host/api/` + `v4/articles/`).
   - Trailing slashes are written exactly as the API expects. A URL test pins every resource.
5. **Calls:** `client.get(Articles(limit = 20, offset = 0))`, `client.post(Resource()) { setBody(dto) }`. Headers and bodies stay on the request builder: Resources only builds the URL.
6. **Several backends:** one `HttpClient` per host, as kmp-network already says. Each feature's resources are used with its host's client.
7. **Tests:** an `href(resource)` helper in `core:testing` asserts a URL without a client. It returns the path as written in `@Resource` (`v4/articles/?limit=20`): Ktor's `href` adds a leading `/`, but the client still resolves the path under the base URL's own path, which a `core:network` test pins. `TestServer` keeps matching the produced path.
8. **Enforced (Phase 26):** Konsist forbids a `String` URL in an `HttpClient` call in a data source, a resource class outside a data module, and a public resource class.

## Consequences

- Good: the compiler checks path and query parameters, and a URL change is a reviewable class change.
- Good: no new third party: the plugin is part of Ktor.
- Bad: one more plugin in the client, and `@Serializable` classes for URLs. That is small next to the checking it buys.
