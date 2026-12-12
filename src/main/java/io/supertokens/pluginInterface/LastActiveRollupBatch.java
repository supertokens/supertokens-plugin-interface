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

package io.supertokens.pluginInterface;

import javax.annotation.Nullable;

/**
 * The outcome of one batch of the last-active rollup fold
 * ({@link ActiveUsersSQLStorage#rollupLastActiveFromActivityLogBatch_Transaction}).
 */
public final class LastActiveRollupBatch {
    public enum Outcome {
        /** Another pass holds the storage's rollup lock; this batch folded nothing. */
        SKIPPED,
        /** The batch was full: more users of the window may follow after {@link #lastAppId}/{@link #lastUserId}. */
        MORE,
        /** The window is done (its reconcile ran too). */
        DONE
    }

    public final Outcome outcome;
    /** The batch's last user in (app id, user id) order, the cursor of the next batch; set only for MORE. */
    @Nullable
    public final String lastAppId;
    @Nullable
    public final String lastUserId;

    private LastActiveRollupBatch(Outcome outcome, @Nullable String lastAppId, @Nullable String lastUserId) {
        this.outcome = outcome;
        this.lastAppId = lastAppId;
        this.lastUserId = lastUserId;
    }

    public static LastActiveRollupBatch skipped() {
        return new LastActiveRollupBatch(Outcome.SKIPPED, null, null);
    }

    public static LastActiveRollupBatch done() {
        return new LastActiveRollupBatch(Outcome.DONE, null, null);
    }

    public static LastActiveRollupBatch more(String lastAppId, String lastUserId) {
        return new LastActiveRollupBatch(Outcome.MORE, lastAppId, lastUserId);
    }
}
