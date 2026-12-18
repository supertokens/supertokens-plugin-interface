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

package io.supertokens.pluginInterface.sqlStorage;

import io.supertokens.pluginInterface.KeyValueInfo;
import io.supertokens.pluginInterface.Storage;
import io.supertokens.pluginInterface.cacheInvalidation.CacheInvalidationListener;
import io.supertokens.pluginInterface.cacheInvalidation.CacheInvalidationSubscription;
import io.supertokens.pluginInterface.exceptions.StorageQueryException;
import io.supertokens.pluginInterface.exceptions.StorageTransactionLogicException;
import io.supertokens.pluginInterface.multitenancy.TenantIdentifier;
import io.supertokens.pluginInterface.multitenancy.exceptions.TenantOrAppNotFoundException;

import java.sql.SQLException;

public interface SQLStorage extends Storage {
    <T> T startTransaction(TransactionLogic<T> logic) throws StorageQueryException, StorageTransactionLogicException;

    void commitTransaction(TransactionConnection con) throws StorageQueryException;

    void setKeyValue_Transaction(TenantIdentifier tenantIdentifier, TransactionConnection con, String key,
                                 KeyValueInfo info) throws StorageQueryException, TenantOrAppNotFoundException;

    KeyValueInfo getKeyValue_Transaction(TenantIdentifier tenantIdentifier, TransactionConnection con, String key)
            throws StorageQueryException;

    /**
     * Publishes a cache invalidation message to the other core instances subscribed to this storage
     * ({@link #subscribeToCacheInvalidations}). It is delivered only if the caller's transaction commits, after the
     * commit. The payload is a short hint (no data, no secrets); a storage that has no notification mechanism
     * ignores it.
     */
    void publishCacheInvalidation_Transaction(TransactionConnection con, String payload)
            throws StorageQueryException;

    /**
     * Subscribes to the cache invalidation messages published on this storage, including the caller's own. The
     * storage keeps a dedicated connection for it and reconnects when it drops. Closing the storage closes its
     * subscriptions. A storage that has no notification mechanism returns a subscription that never calls the
     * listener.
     */
    CacheInvalidationSubscription subscribeToCacheInvalidations(CacheInvalidationListener listener)
            throws StorageQueryException;

    interface TransactionLogic<T> {
        T mainLogicAndCommit(TransactionConnection con)
                throws StorageQueryException, StorageTransactionLogicException, TenantOrAppNotFoundException,
                SQLException;
    }

    /*
     * BulkImportProxyStorage methods. Only meaningful on the single-connection proxy storages handed out by
     * io.supertokens.pluginInterface.bulkimport.sqlStorage.BulkImportProxyStoragePool; regular storages
     * throw UnsupportedOperationException.
     */

    /** Returns the proxy storage's connection to its pool, rolling back anything left uncommitted. */
    void closeConnectionForBulkImportProxyStorage() throws StorageQueryException;

    /** Commits the proxy storage's open transaction; a new one starts with the next statement. */
    void commitTransactionForBulkImportProxyStorage() throws StorageQueryException;

    /** Rolls back the proxy storage's open transaction (releasing every lock it holds). */
    void rollbackTransactionForBulkImportProxyStorage() throws StorageQueryException;
}
