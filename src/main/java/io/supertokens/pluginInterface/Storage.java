/*
 *    Copyright (c) 2020, VRAI Labs and/or its affiliates. All rights reserved.
 *
 *    This software is licensed under the Apache License, Version 2.0 (the
 *    "License") as published by the Apache Software Foundation.
 *
 *    You may not use this file except in compliance with the License. You may
 *    obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 *    WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 *    License for the specific language governing permissions and limitations
 *    under the License.
 *
 */

package io.supertokens.pluginInterface;

import com.google.gson.JsonObject;
import io.supertokens.pluginInterface.exceptions.DbInitException;
import io.supertokens.pluginInterface.exceptions.InvalidConfigException;
import io.supertokens.pluginInterface.exceptions.SchemaMismatchException;
import io.supertokens.pluginInterface.exceptions.StorageQueryException;
import io.supertokens.pluginInterface.multitenancy.AppIdentifier;
import io.supertokens.pluginInterface.multitenancy.TenantIdentifier;
import io.supertokens.pluginInterface.multitenancy.exceptions.TenantOrAppNotFoundException;
import io.supertokens.pluginInterface.opentelemetry.OtelProvider;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface Storage {

    // if silent is true, do not log anything out on the console
    void constructor(String processId, boolean silent, boolean isTesting);

    /**
     * @deprecated proxy storages are now created from a dedicated pool, see
     * {@code BulkImportSQLStorage#openBulkImportProxyStoragePool(int)}. Implementations may throw
     * {@link UnsupportedOperationException}.
     */
    @Deprecated
    Storage createBulkImportProxyStorageInstance();

    void loadConfig(JsonObject jsonConfig, Set<LOG_LEVEL> logLevels, TenantIdentifier tenantIdentifier)
            throws InvalidConfigException;

    // this returns a unique ID based on the db's connection URI and table prefix such that
    // two different user pool IDs imply that the data for those two user pools are completely isolated.
    String getUserPoolId();

    // this returns a unique ID based on the db's connection pool config. This can be different
    // even if the getUserPoolId returns the same ID - based on the config provided by the user.
    // So two different db connection pools may point to the same end user pool.
    String getConnectionPoolId();

    // if the input otherConfig has different values set for the same properties as this user pool's config,
    // then this function should throw an error since this is a misconfig from ther user's side.
    void assertThatConfigFromSameUserPoolIsNotConflicting(JsonObject otherConfig) throws InvalidConfigException;

    void initFileLogging(String infoLogPath, String errorLogPath, OtelProvider otelProvider);

    void stopLogging();

    // load tables and create connection pools
    void initStorage(boolean shouldWait, List<TenantIdentifier> tenantIdentifiers) throws DbInitException;

    /**
     * Same as {@link #initStorage(boolean, List)}, and tells the storage how the core process that owns it uses it.
     *
     * <p>{@link StorageInitMode#READ_WRITE} is the normal case and must behave exactly like the two-argument method.
     * In {@link StorageInitMode#READ_ONLY} the core never writes to this storage, so initialising must only create
     * the connection pools: the storage must not create or migrate schema, must not register the tenants in the
     * database and must not write anything else. The schema and the tenants are expected to exist already (for
     * example because this core reads from a replica of a database that read-write cores maintain). The core still
     * calls {@link #verifySchema(boolean)} afterwards, so a missing schema is reported the same way as in read-write
     * mode. The mode applies for the lifetime of the storage, including when a pool is re-created after it was closed.
     * A storage that can should also open the connections of {@link StorageInitMode#READ_ONLY} so that they refuse
     * writes: the core does not write in this mode, and that makes sure of it also when such a core is pointed at a
     * database that accepts writes.
     *
     * <p>The default implementation calls the two-argument method for {@link StorageInitMode#READ_WRITE}, so a storage
     * that does not override it keeps its current behaviour. For {@link StorageInitMode#READ_ONLY} it throws a
     * {@link DbInitException}: initialising as usual writes, so the core in read-only mode has to fail to start with
     * such a storage rather than write.
     *
     * @param initMode how the core process uses this storage
     * @throws DbInitException if the storage cannot be initialised in the requested mode, or does not support it
     */
    default void initStorage(boolean shouldWait, List<TenantIdentifier> tenantIdentifiers, StorageInitMode initMode)
            throws DbInitException {
        if (initMode == StorageInitMode.READ_ONLY) {
            throw new DbInitException(getClass().getName() + " does not support read-only mode: it does not " +
                    "implement initStorage with a StorageInitMode.");
        }
        initStorage(shouldWait, tenantIdentifiers);
    }

    /**
     * Verifies that the database behind this storage has every table and column this version of the storage reads
     * or writes. The core calls this once per storage after its first successful {@link #initStorage} - at process
     * startup for the base storage and when a tenant storage is first loaded. It is deliberately NOT part of
     * {@link #initStorage}, which is re-entered on every tenant refresh and on lazy pool re-creation.
     *
     * <p>{@code strictMode} mirrors the core's {@code schema_check_strict_mode} config. When {@code true}, a
     * mismatched storage must refuse ALL queries (surfacing the mismatch message) until a later verification
     * succeeds - the core re-invokes this method every minute (its config-sync cron) and on tenant refresh,
     * so the storage resumes within a minute of the migration being applied; implementations must therefore
     * allow re-verification of a refusing storage. The core additionally refuses to start when the base
     * storage is affected in strict mode. When {@code false},
     * a mismatch is only logged by the core: the storage stays fully in use, and implementations should make
     * just the queries that DO hit the missing schema fail with a message pointing the operator at the core
     * logs.
     *
     * <p>Implementations may cache a successful verification for the lifetime of the instance.
     *
     * @param strictMode whether a mismatch should make this storage refuse all queries
     * @throws SchemaMismatchException if tables or columns are missing; its message is operator-facing
     * @throws StorageQueryException   if the schema could not be inspected
     */
    void verifySchema(boolean strictMode) throws SchemaMismatchException, StorageQueryException;

    // used by the core to do transactions the right way.
    STORAGE_TYPE getType();

    // to be used for testing purposes only.
    void deleteAllInformation() throws StorageQueryException;

    void close();

    KeyValueInfo getKeyValue(TenantIdentifier tenantIdentifier, String key) throws StorageQueryException;

    void setKeyValue(TenantIdentifier tenantIdentifier, String key, KeyValueInfo info) throws StorageQueryException,
            TenantOrAppNotFoundException;

    void setStorageLayerEnabled(boolean enabled);

    void updateConfigJsonFromEnv(JsonObject configJson);

    boolean canBeUsed(JsonObject configJson) throws InvalidConfigException;

    // this function will be used in the createUserIdMapping and deleteUserIdMapping functions to check if the userId is
    // being used in NonAuth recipes.
    boolean isUserIdBeingUsedInNonAuthRecipe(AppIdentifier appIdentifier, String className, String userId)
            throws StorageQueryException;

    Map<String, List<String>> findNonAuthRecipesWhereForUserIdsUsed(AppIdentifier appIdentifier, List<String> userIds)
        throws StorageQueryException;

    // to be used for testing purposes only. This function will add dummy data to non-auth tables.
    void addInfoToNonAuthRecipesBasedOnUserId(TenantIdentifier tenantIdentifier, String className, String userId)
            throws StorageQueryException;

    // this function is used during testing in the core so that the core can
    // create multiple user pools across any plugin being used.
    void modifyConfigToAddANewUserPoolForTesting(JsonObject config, int poolNumber);

    // this function returns a list of protected configs which users of supertokens saas can't read or modify
    // when they are operating on tenantsm unless the supertokens_saas_secret key is used in the API request.
    String[] getProtectedConfigsFromSuperTokensSaaSUsers();

    Set<String> getValidFieldsInConfig();

    void setLogLevels(Set<LOG_LEVEL> logLevels);

    String[] getAllTablesInTheDatabase() throws StorageQueryException;

    String[] getAllTablesInTheDatabaseThatHasDataForAppId(String appId) throws StorageQueryException;
}
