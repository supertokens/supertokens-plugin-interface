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
 */

package io.supertokens.pluginInterface.session.sqlStorage;

import com.google.gson.JsonObject;
import io.supertokens.pluginInterface.KeyValueInfo;
import io.supertokens.pluginInterface.exceptions.StorageQueryException;
import io.supertokens.pluginInterface.multitenancy.AppIdentifier;
import io.supertokens.pluginInterface.multitenancy.TenantIdentifier;
import io.supertokens.pluginInterface.multitenancy.exceptions.TenantOrAppNotFoundException;
import io.supertokens.pluginInterface.session.SessionInfo;
import io.supertokens.pluginInterface.session.SessionStorage;
import io.supertokens.pluginInterface.sqlStorage.SQLStorage;
import io.supertokens.pluginInterface.sqlStorage.TransactionConnection;

public interface SessionSQLStorage extends SessionStorage, SQLStorage {

    void removeLegacyAccessTokenSigningKey_Transaction(AppIdentifier appIdentifier, TransactionConnection con)
            throws StorageQueryException;

    KeyValueInfo getLegacyAccessTokenSigningKey_Transaction(AppIdentifier appIdentifier,
                                                            TransactionConnection con) throws StorageQueryException;

    KeyValueInfo[] getAccessTokenSigningKeys_Transaction(AppIdentifier appIdentifier, TransactionConnection con)
            throws StorageQueryException;

    void addAccessTokenSigningKey_Transaction(AppIdentifier appIdentifier, TransactionConnection con,
                                              KeyValueInfo info)
            throws StorageQueryException, TenantOrAppNotFoundException;

    KeyValueInfo getRefreshTokenSigningKey_Transaction(AppIdentifier appIdentifier, TransactionConnection con)
            throws StorageQueryException;

    void setRefreshTokenSigningKey_Transaction(AppIdentifier appIdentifier, TransactionConnection con,
                                               KeyValueInfo info)
            throws StorageQueryException, TenantOrAppNotFoundException;

    SessionInfo getSessionInfo_Transaction(TenantIdentifier tenantIdentifier, TransactionConnection con,
                                           String sessionHandle)
            throws StorageQueryException;

    /**
     * What {@link #getSessionInfo_Transaction} returns, read in a transaction that neither locks the session row
     * nor can write anything: for a core in read-only mode (see {@code Storage.initStorage} with
     * {@code StorageInitMode.READ_ONLY}), whose database refuses both. All of it is read in one snapshot, and the
     * session's user id is resolved the same way, so it is the one the refresh API reports: for a linked login
     * method the primary user's id.
     *
     * <p>The default throws an {@link UnsupportedOperationException}, because a storage that does not know this
     * method cannot be asked for it: a core in read-only mode then answers a refresh with 503.
     *
     * @return the session, or null when there is none with this handle
     * @throws StorageQueryException if it cannot be read
     */
    default SessionInfo getSessionInfo(TenantIdentifier tenantIdentifier, String sessionHandle)
            throws StorageQueryException {
        throw new UnsupportedOperationException(getClass().getName() + " does not implement getSessionInfo");
    }

    // prevRefreshTokenHash2 and refreshTokenRotatedAt record refresh-token rotation state. Like
    // refreshTokenHash2 and expiry, these are WRITE-VERBATIM params: the implementation sets each column to
    // the exact value passed and does NOT treat null as "leave the column unchanged". A caller performing a
    // rotation passes the pre-rotation hash and the rotation time (both non-null); passing both null writes
    // null, i.e. "no rotation recorded" (there is no backfill/merge semantics).
    // Therefore non-rotation callers (e.g. child->parent promotion, or the static-key-only update that
    // re-passes the session's existing refreshTokenHash2/expiry) MUST likewise re-pass the session's EXISTING
    // prevRefreshTokenHash2/refreshTokenRotatedAt to preserve them. Passing null on such an update would erase
    // previously-recorded rotation state and silently disarm rotation-event theft detection.
    void updateSessionInfo_Transaction(TenantIdentifier tenantIdentifier, TransactionConnection con,
                                       String sessionHandle, String refreshTokenHash2,
                                       String prevRefreshTokenHash2, Long refreshTokenRotatedAt,
                                       long expiry, boolean useStaticKey) throws StorageQueryException;

    void deleteSessionsOfUser_Transaction(TransactionConnection con, AppIdentifier appIdentifier, String userId)
            throws StorageQueryException;

    // Twins of deleteSession / getAllNonExpiredSessionHandlesForUser that run on the caller's open transaction
    // instead of an autocommit connection, so revoking sessions (by handle or for a user) can delete them in the
    // same transaction as their sign-out events and the request commits once. Abstract: every storage
    // implementing SessionSQLStorage must implement them.
    int deleteSession_Transaction(TransactionConnection con, TenantIdentifier tenantIdentifier,
                                  String[] sessionHandles)
            throws StorageQueryException;

    String[] getAllNonExpiredSessionHandlesForUser_Transaction(TransactionConnection con,
                                                               TenantIdentifier tenantIdentifier, String userId)
            throws StorageQueryException;

    // Inserts a session inside the caller's transaction so the insert can be serialized with account
    // link/unlink under the same user lock. Used by session creation to close the race where a session
    // created concurrently with unlinkAccounts survived the unlink's revocation (GHSA-2pc4-vw9j-454c).
    // Default implementation falls back to the non-transactional insert (no participation in the caller's
    // lock, so no extra serialization); storages that implement account linking override this to insert
    // within the transaction. The default keeps other storages compiling and working unchanged.
    default void createNewSession_Transaction(TransactionConnection con, TenantIdentifier tenantIdentifier,
                                              String sessionHandle, String userId, String refreshTokenHash2,
                                              JsonObject userDataInDatabase, long expiry, JsonObject userDataInJWT,
                                              long createdAtTime, boolean useStaticKey)
            throws StorageQueryException, TenantOrAppNotFoundException {
        createNewSession(tenantIdentifier, sessionHandle, userId, refreshTokenHash2, userDataInDatabase, expiry,
                userDataInJWT, createdAtTime, useStaticKey);
    }
}
