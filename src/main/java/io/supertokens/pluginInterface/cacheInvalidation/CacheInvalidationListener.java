/*
 *    Copyright (c) 2026, VRAI Labs and/or its affiliates. All rights reserved.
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

package io.supertokens.pluginInterface.cacheInvalidation;

/**
 * Receives the cache invalidation messages other core instances publish on a storage
 * ({@link io.supertokens.pluginInterface.sqlStorage.SQLStorage#publishCacheInvalidation_Transaction}).
 *
 * <p>Both methods are called on the storage's listener thread, one call at a time. They should return quickly;
 * an exception they throw is logged and the subscription carries on.
 */
public interface CacheInvalidationListener {

    /**
     * A message published by a committed transaction. Messages can be lost while the listener is disconnected;
     * {@link #onConnected()} is called after every reconnect so the receiver can reload what it caches.
     */
    void onMessage(String payload);

    /**
     * The subscription is listening: called after the first connect and after every reconnect. Anything committed
     * after this call arrives through {@link #onMessage}; anything committed before it does not, so the receiver
     * should reload what it caches from this storage.
     */
    void onConnected();
}
