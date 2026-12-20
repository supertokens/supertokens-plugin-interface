# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).


## [Unreleased]

## [11.5.0]

- Adds `Storage.initStorage(shouldWait, tenantIdentifiers, StorageInitMode)` with the `StorageInitMode` enum
  (`READ_WRITE`, `READ_ONLY`), for a core that runs in read-only mode. A storage that supports `READ_ONLY` creates
  only its connection pools and neither creates nor migrates schema nor registers tenants, and should open the
  connections so that they refuse writes. The default implementation calls the two-argument `initStorage` for
  `READ_WRITE`, so existing storages do not need to change, and throws a `DbInitException` for `READ_ONLY`, so that
  the core refuses to start in read-only mode with a storage that does not support it.
- Adds `SessionSQLStorage.getSessionInfo`: what `getSessionInfo_Transaction` returns, read in a transaction that
  neither locks the session row nor can write anything, for a core in read-only mode. It has a default
  implementation that throws, so existing storages do not need to change; a storage that supports `READ_ONLY`
  implements it.

## [11.4.0]

- Adds `SQLStorage.publishCacheInvalidation_Transaction` and `SQLStorage.subscribeToCacheInvalidations` (with
  `CacheInvalidationListener` and `CacheInvalidationSubscription`), so a core instance can tell the others that
  share a database to reload what they cache. Both abstract.
- Adds `_Transaction` twins of `createTenant`, `deleteTenantInfoInBaseStorage`, `deleteAppInfoInBaseStorage` and
  `deleteConnectionUriDomainInfoInBaseStorage` to `MultitenancySQLStorage`. All abstract.

## [11.3.1]

- Adds a bounded `ActiveUsersSQLStorage.rollupLastActiveFromActivityLog_Transaction(con, windowStart, windowEnd)`
  overload so the last-active rollup can fold a backlog in slices. It is abstract, so every storage implementing
  `ActiveUsersSQLStorage` must implement it.
- Adds `OAuthSQLStorage.createOrUpdateOAuthSession_Transaction` and `OAuthSQLStorage.addOAuthM2MTokenForStats_Transaction`,
  twins of `createOrUpdateOAuthSession` and `addOAuthM2MTokenForStats` that run on the caller's open
  `TransactionConnection`. Both are abstract, so every storage implementing `OAuthSQLStorage` must implement them.
- Adds `SessionSQLStorage.deleteSession_Transaction` and `SessionSQLStorage.getAllNonExpiredSessionHandlesForUser_Transaction`,
  twins of `deleteSession` and `getAllNonExpiredSessionHandlesForUser` that run on the caller's open
  `TransactionConnection`. Both are abstract, so every storage implementing `SessionSQLStorage` must implement them.

## [11.3.0]

- Adds a nullable `attributeMapping` to `SAMLClient`, with a constructor that takes it as the last parameter (the
  existing constructor delegates with `null`). `toJson()` includes it only when set. The constructor now reads an
  empty `acsURLs` array or an empty `attributeMapping` object back as `null`, so `toJson()` leaves out an empty
  `acsURLs` instead of returning `[]`.
- Adds `UserIdMappingStorage.setAppsWithUserIdMappingDisabled(Set<AppIdentifier>, Set<AppIdentifier>)`. The storage
  skips its own user id mapping reads for the first set's apps. The second set has those with
  `disable_user_id_mapping_force` on, for which refreshing a session created under an external id before force
  still resolves it through the mapping. It is abstract, so every storage implementing `UserIdMappingStorage` must
  implement it.
- Adds to `UserIdMappingSQLStorage`: `lockAppForUserIdMappingCreation_Transaction` (shared) and
  `lockAppForDisablingUserIdMapping_Transaction` (exclusive), transaction-scoped locks that serialise creating user
  id mappings against turning `disable_user_id_mapping` on; `hasUserIdMappings_Transaction`; and
  `createUserIdMapping_Transaction` / `createBulkUserIdMapping_Transaction`. All abstract.
- Adds to `MultitenancySQLStorage`: `getTenantCoreConfigs_Transaction` (the stored core configs of the given
  tenants, no inheritance, optionally first taking the locks their config writes take) and
  `overwriteTenantConfig_Transaction`. Both abstract.

## [11.2.0]

- Adds `TOTPSQLStorage.getAllUsedCodesDescOrder_Transaction`, an app-wide used-code read that locks the user; the tenant-scoped overload is deprecated.
- Adds `WebAuthNSQLStorage.loadCredentialByIdInApp_Transaction`, an app-wide credential lookup by id.
- `TenantConfig.toJson_v2_5_1` no longer lists a disabled login method's factor ids in `firstFactors`.

## [11.1.0]

- Adds `UsersCountCacheStorage`: a user count stored in the database and shared by all cores.

## [11.0.0]

- Breaking: removes `SQLStorage.startTransaction(TransactionLogic, TransactionIsolationLevel)` and the
  `TransactionIsolationLevel` enum. Every transaction now runs at the storage's default isolation level.
- Breaking: `WebAuthNSQLStorage.loadCredentialById_Transaction` and `updateCounter_Transaction` now take the relying
  party id, so a storage can find the credential by its full key instead of reading every credential of the app.
- Adds `UserIdMappingStorage.hasUserIdMappings(AppIdentifier)`, an exists check for whether an app has any user
  id mappings. It is abstract, so every storage implementing `UserIdMappingStorage` must implement it.
- Add transaction-aware listPrimaryUsersByEmail/ByPhoneNumber reads for single-connection recipe lookups.
- Adds `OAuthSQLStorage.getOAuthClientById_Transaction`, the connection-taking twin of `getOAuthClientById`. It is
  abstract, so every storage implementing `OAuthSQLStorage` must implement it.
- Adds `isOAuthTokenRevokedByGID_Transaction` to `OAuthSQLStorage`, the connection-taking twin of
  `OAuthStorage#isOAuthTokenRevokedByGID`, so the non-rotating refresh exchange can run the revocation
  read on the connection it already holds instead of a nested pool borrow. Additive to the interface.

## [10.1.0]

- Adds the activity-log ledger / last-active rollup storage contract on top of the base audit-log
  interface shipped in 10.0.0: `ActivityLogSQLStorage` (the audited-transaction combinator via
  `AuditableTransactionLogic` / `AuditedResult`, the connection-taking activity-log insert, the last-active
  fold/reconcile, the windowed event read) plus the shared event-type vocabulary (`LifecycleEventType`,
  `ActivityEventType`, `RollupEventTypes`). Additive to the interface, so it is a minor bump; storage
  implementations gain the new methods.

## [10.0.0]

- Adds `BulkImportProxyStoragePool` / `openBulkImportProxyStoragePool(int)` and savepoint-capable `BulkImportProxySQLStorage`; deprecates `createBulkImportProxyStorageInstance()`
- Adds `Storage.verifySchema(boolean strictMode)` and `SchemaMismatchException` for the core's startup schema check

## [9.0.0]

- Adds nullable `prevRefreshTokenHash2` and `refreshTokenRotatedAt` fields to `SessionInfo` to record refresh-token rotation state (`null` on both means no rotation recorded)
- Adds `countTenantUsersJoinedSince` and `computeTenantUserCountAnchor` to `AuthRecipeSQLStorage` to support
  the opt-in approximate tenant user-count fast path
- **Breaking change:** `SessionSQLStorage.updateSessionInfo_Transaction` now takes `prevRefreshTokenHash2` (String) and `refreshTokenRotatedAt` (Long) parameters

## [8.7.1]

- Adds `updateTimeJoinedForPrimaryUsers_Transaction` to `AuthRecipeSQLStorage` to batch-normalize
  `primary_or_recipe_user_time_joined` to the linked-group minimum for a set of primary users within a
  transaction, so callers that insert linked members without normalizing (notably bulk import) can restore
  the invariant that user-list pagination relies on.

## [8.7.0]

- Adds `countUsersActiveSinceGroupedByDay` function to `ActiveUsersStorage` to count active users bucketed by
  whole days since last activity in a single query
- Adds support for webauthn sign-in options to be single-use, consumed atomically on successful sign in.

## [8.6.1]

- Adds `ActivityLogStorage` interface and `AuditLogEvent` class to support activity logging in the plugin interface.

## [8.6.0]

- Adds `MigrationMode` enum for staged schema migration
- Adds `AccountInfoStorage` interface for reservation-table conflict detection
- Adds `MigrationBackfillStorage` interface for online backfill
- Adds `UserLockingStorage` interface and `LockedUser` / `LockedUserPair` token types
- Adds `ACCOUNT_INFO_TYPE`, `CanBecomePrimaryResult`, `CanLinkAccountsResult` and related exceptions
- Adds `StorageUtils.getAuthRecipeReadOnlyStorage` read-only narrowing helper

## [8.5.0]

- Adds `OAuthSQLStorage` for transactional access

## [8.4.1]

- Overrides toString on BulkImportUser

## [8.4.0]

- Adds support for bulk query APIs for usermetadata and TOTP

## [8.3.0]

- Adds SAML support

## [8.2.0]

- Adds OpenTelemetry javaagent support

## [8.1.0]

- Adds OpenTelemetry support for the plugin interface
- Adds `updateConfigJsonFromEnv` for the plugin interface

## [8.0.2]

- Adds back `implementationDependencies.json` file, but now it is generated by the build process

## [8.0.1]

- Removes unnecessary `implementationDependencies.json` file

## [8.0.0]

- Updates JRE to 21.

## [7.1.1]

- Adds support for BulkImportUser's id generation while the upload is happening

## [7.1.0]

- Adds support for Webauthn (passkeys)

## [7.0.0] 

- Adds support for Bulk Import
- Adds `BulkImportUser` class to represent a bulk import user
- Adds `BulkImportStorage` interface
- Adds `DuplicateUserIdException` class
- Adds `createBulkImportProxyStorageInstance` method in `Storage` class
- Adds `closeConnectionForBulkImportProxyStorage`, `commitTransactionForBulkImportProxyStorage`, and `rollbackTransactionForBulkImportProxyStorage` method in `SQLStorage` class
- Adds `BulkImportTransactionRolledBackException` for signaling if the transaction was rolled back by the DBMS

## [6.3.0] - 2024-10-02

- Adds `OAuthStorage` interface for OAuth Provider support

## [6.2.0] - 2024-05-24

- Adds new class `ConfigFieldInfo` that represents a core config field
- Adds new method `getPluginConfigFieldsInfo` to fetch the plugin config as json in `DashboardStorage`
- Updates `TenantConfig` to support `null` and empty array state for `firstFactors`

## [6.1.0] - 2024-04-17

- Adds `addTenantIdentifier` to the storage interface.

## [6.0.0] - 2024-03-13

- Replace `TotpNotEnabledException` with `UnknownUserTotpIdException`
- ActiveUsersSQLStorage interface changes
    - Adds `deleteUserActive_Transaction` function
- ActiveUsersStorage interface changes
    - Removes `countUsersEnabledTotp`, `countUsersEnabledTotpAndActiveSince` and `deleteUserActive_Transaction`
      functions
    - Adds `countUsersThatHaveMoreThanOneLoginMethodOrTOTPEnabledAndActiveSince` function
- AuthRecipeStorage interface changes
    - Adds `getUsersCountWithMoreThanOneLoginMethodOrTOTPEnabled` function
- TenantConfig changes
    - Adds `firstFactors` and `requiredSecondaryFactors` fields
- Adds `createdAt` field to `TOTPDevice`
- TOTPSQLStorage interface changes
    - Adds `getDeviceByName_Transaction` and `createDevice_Transaction` functions
- Adds a new `useStaticKey` param to `updateSessionInfo_Transaction`
    - This enables smooth switching between `useDynamicAccessTokenSigningKey` settings by allowing refresh calls to
      change the signing key type of a session
      Adds `appIdentifier` parameter to `getUserIdMappingForSuperTokensIds` in `UserIdMappingStorage`

## [5.0.0] - 2024-03-05

- Removes types `AppIdentifierWithStorage` and `TenantIdentifierWithStorage`
- Adds `deleteAllUserRoleAssociationsForRole` function to `UserRolesStorage`

## [4.0.5] - 2023-12-05

- Adds `InvalidConfigException` to throws list of `canBeUsed` function

## [4.0.4] - 2023-11-28

- Removes the error `Please use a CDI version that is greater than the one in which account linking feature was enabled`
  while querying users with linked accounts, but from an older version of CDI. We return details of the oldest login
  method in this case.

## [4.0.3] - 2023-11-10

- Adds function to update userId to externalUserId for email verification

## [4.0.2] - 2023-10-19

- Fixes serialization of thirdParty config

## [4.0.1] - 2023-10-19

- Fixes cloning of `TenantConfig` object to include `null` values

## [4.0.0] - 2023-09-19

- Adds support for account linking
- Adds `AuthRecipeUserInfo` class and removes `UserInfo` from emailpassword, passwordless and thirdparty.
- ActiveUsersStorage interface changes
    - Removes `deleteUserActive`
    - Adds `deleteUserActive_Transaction`
    - Adds `countUsersThatHaveMoreThanOneLoginMethodAndActiveSince`
- EmailPasswordStorage interfaces changes
    - Removes `deleteEmailPasswordUser`, `getUserInfoUsingId`, `getUserInfoUsingEmail`
    - Changes return type of `signUp` from `UserInfo` to `AuthRecipeUserInfo`
    - Changes `PasswordResetTokenInfo` to accept additional param `email`
- EmailPasswordSQLStorage interface changes
    - Removes `getUserInfoUsingId_Transaction`
    - Adds `deleteEmailPasswordUser_Transaction`
- EmailVerificationStorage interface changes
    - Removes `deleteEmailVerificationUserInfo`
- EmailVerificationSQLStorage interface changes
    - Adds `deleteEmailVerificationUserInfo_Transaction`
- MultitenancyStorage interface changes
    - Removes `addUserIdToTenant`
- MultitenancySQLStorage interface changes
    - Adds `addUserIdToTenant_Transaction`
- PasswordlessStorage interface changes
    - Changes return type of `createUser` from `UserInfo` to `AuthRecipeUserInfo`
    - Removes `deletePasswordlessUser`, `getUserById`, `getUserByEmail`, `getUserByPhoneNumber`
- PasswordlessSQLStorage interface changes
    - Adds `deletePasswordlessUser_Transaction`
- SessionInfo accepts additional parameter `recipeUserId`
- SessionSQLStorage interface changes
    - Adds `deleteSessionsOfUser_Transaction`
- ThirdPartyStorage interface changes
  -
  Removes `deleteThirdPartyUser`, `getThirdPartyUserInfoUsingId`, `getThirdPartyUserInfoUsingId`, `getThirdPartyUsersByEmail`
    - Changes return type of `signUp` from `UserInfo` to `AuthRecipeUserInfo`
- ThirdPartySQLStorage interface changes
    - Adds `deleteThirdPartyUser_Transaction`
    - Removes `getUserInfoUsingId_Transaction`
- UserIdMappingSQLStorage interface changes
    - Adds `getUserIdMapping_Transaction`, `getUserIdMapping_Transaction`
- UserMetadataSQLStorage interface changes
    - Adds `deleteUserMetadata_Transaction`
- UserRolesStorage interface changes
    - Removes `deleteAllRolesForUser`
- UserRolesSQLStorage interface changes
    - Adds `deleteAllRolesForUser_Transaction`

## [3.0.1] - 2023-07-04

- Updates `TenantConfig` toJson function to protect core config as well.

## [3.0.0] - 2023-06-02

- Adds support for multi-tenancy

## [2.23.0] - 2023-04-05

- Added `useStaticKey ` into session info classes
- Added `hashCode` override for JWTSigningKeyInfo

## [2.22.0] - 2023-03-30

- Adds Support for Dashboard Search

## [2.21.0] - 2023-03-27

- Introduce TOTP Recipe plugin interface
- Introduce Active users storage plugin interface

## [2.20.0] - 2023-02-21

- Dashboard Recipe Interface

## [2.19.0] - 2022-11-07

- Updates version so that new plugin versions can only be used by new core versions due to dependency changes.
- Updates ThirdParty recipe errors to now extend `ThirdPartyException`

## [2.18.0] - 2022-08-18

- Adds `LOG_LEVEL` enum, and changes `initFileLogging` interface function to accept a log level.

## [2.17.0] - 2022-08-10

- Adds `getUserIdMappingForSuperTokensIds` to the UserIdMapping Interface
- Adds `isUserIdBeingUsedInNonAuthRecipe` and `addInfoToNonAuthRecipesBasedOnUserId` to the Storage Interface
- Adds `NonAuthRecipeStorage` Interface
- All non-auth recipes now extend the `NonAuthRecipeStorage` Interface

## [2.16.0] - 2022-07-25

- UserId Mapping interface

## [2.15.0] - 2022-06-07

- Changes name of `getAllSessionHandlesForUser` to `getAllNonExpiredSessionHandlesForUser`.

## [2.14.0] - 2022-05-05

- User Roles interface

## [2.13.0] - 2022-03-04

### Added

- usermetadata recipe functions

## [2.12.0] - 2022-02-23

# Added

- Allow starting transactions with lower isolation level (the default is SERIALIZABLE) through an optional flag in
  startTransaction
- add workflow to verify if pr title follows conventional commits

## [2.11.0] - 2022-01-14

# Added

- Passwordless interface

## [2.10.0] - 2021-11-16

# Added

- User deletion methods

## [2.9.0] - 2021-08-08

### Added

- JWT recipe related changes
- Multiple access token signing key related changes: https://github.com/supertokens/supertokens-core/issues/305

## [2.8.0] - 2021-06-21

### Added

- Pagination and count functions for all recipes: https://github.com/supertokens/supertokens-core/issues/259
- GetUsersByEmail function for ThirdParty recipe: https://github.com/supertokens/supertokens-core/issues/277
- 2 email verification functions: `unverifyEmail` and `revokeAllTokens` for EmailVerification: https
  ://github.com/supertokens/supertokens-core/issues/270
- Add change email interface method within transaction: https://github.com/supertokens/supertokens-core/issues/275

## [2.6.0] - 2021-02-16

### Changed

- Extracted email verification into its own recipe
- ThirdParty interface

## [2.5.0] - 2021-01-14

### Added

- Added RowMapper interface for db queries
- Email verification related changes
- User pagination related queries
