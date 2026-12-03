## Data Sources

### Room (reactive local database)

DAOs expose `Flow<T>` for reactive queries. Repositories map with `.map(mapper::map)`.

Never store serialized JSON in a column. Model a parent entity plus one child entity per list, each child with a
`ForeignKey(onDelete = CASCADE)`, an `Index` on the parent key and a `position` column for ordering. Read them back
with `@Relation` POJOs from a `@Transaction` query, and replace them in a `@Transaction` DAO method that upserts the
parent and deletes and reinserts the children.

### Bundled JSON (ComposeResources)

Place files in `src/commonMain/composeResources/files/`. Read asynchronously on `Dispatchers.IO` using `async`/`awaitAll`, deserialize with `kotlinx.serialization`. See `PlanLocalDataSource` for reference.

### DataStore Preferences

Expose `Flow<T>` from `dataStore.data.map { preferences -> ... }`. See `ReadingPlanRepositoryImpl` for reference.

### Firebase Remote Config

Feature flags are read through `core/remote_config`: use cases depend on `RemoteConfigService` (Flow-based), which sits on a per-platform `RemoteConfigDataSource`. Android, iOS and the Mac app use the Firebase SDK (the Mac app shares the iOS app's Swift `IosRemoteConfigService`, and falls back to the proxy below when its build has no `GoogleService-Info.plist`). The web, the JVM (tests and tools) and a Mac build without a plist have no Firebase SDK, and Remote Config has no public client REST API, so `DesktopRemoteConfigService` (`nonMobileMain`) fetches the same template from the `get-remote-config` Supabase edge function (in the `bible-planner-api` repo), which reads it server-side with the service account. The Firebase Console stays the single source of truth for every platform.

Proxy specifics: values refresh every 15 minutes (there is no realtime push), only **default** values resolve — conditional values are not evaluated server-side — and `tester_user_ids` comes back filtered to the caller.

### Offline-first sync (Supabase)

Room is the source of truth the UI observes; `OfflineFirstSynchronizer` (`core/sync`) reconciles it with Supabase,
**Last-Write-Wins** by timestamp. Every synced row carries an `updatedAt`-style timestamp and a pending flag.

- **Push** — `runPushLoop` upserts pending rows while the OS reports connectivity. The pending flag is cleared only
  if the row was not touched again while the push was in flight (`SyncLocalStore.markSynced`).
- **Pull** — `fetchSnapshot` fetches the full remote set. `SyncCoordinator` runs it on every realtime `CONNECTED`
  transition, cold start included, which covers offline gaps and triggers `adoptProvisionalDefaults`.
- **Realtime** — `observeRealtime` applies live inserts and updates.
  Remote stores take the injected `Realtime`, never `supabaseClient.realtime`: Koin binds it to
  `SerializedRemovalRealtime`, which removes channels one at a time to work around supabase-kt#1414 (concurrent
  removals leave stray disconnects that kill live channels). Enforced by the custom ktlint rule
  `quare:injected-realtime`, which flags the `io.github.jan.supabase.realtime.realtime` import and
  `getPlugin(Realtime)` outside `SupabaseModule`, tests and the `:testing` fake modules.
- Every remote write goes through `applyRemote`, which only overwrites rows that are strictly older **and** not
  pending, so a local change made offline is never lost to an older server value.

Scalar settings share one generic table (`SyncedPreferenceDao`): a new synced setting is just a new key, reusing the
same pending flag and Last-Write-Wins mechanics, with no sync plumbing of its own.
