/*
 *    Copyright (c) 2023, VRAI Labs and/or its affiliates. All rights reserved.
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

import io.supertokens.pluginInterface.exceptions.StorageQueryException;
import io.supertokens.pluginInterface.multitenancy.AppIdentifier;
import io.supertokens.pluginInterface.sqlStorage.SQLStorage;
import io.supertokens.pluginInterface.sqlStorage.TransactionConnection;

public interface ActiveUsersSQLStorage extends ActiveUsersStorage, SQLStorage {
    /* Delete a user from active users table */
    void deleteUserActive_Transaction(TransactionConnection con, AppIdentifier appIdentifier, String userId)
            throws StorageQueryException;

    /**
     * Derives {@code user_last_active} from the activity log for the window {@code [windowStartMillis, now]},
     * on the caller's transaction connection. Folds each user's most recent activity-log entry whose {@code
     * event_type} is in {@link io.supertokens.pluginInterface.auditlog.RollupEventTypes#FOLD_SET} into the
     * projection (monotonically: an existing later timestamp is never lowered) — the synthetic {@code
     * user_last_active} event type this method once folded has been retired, so an implementation must fold
     * the concrete event types in {@code FOLD_SET}, not {@code event_type = 'user_last_active'} (which now
     * matches nothing). Then reconciles rows for users linked away within the same window: an {@code
     * account_linking} event credits the surviving primary, and the linked-away recipe user's stale row is
     * dropped. Storage-wide: no app identifier — one pass over the whole storage.
     *
     * @return {@code true} if the fold ran on this connection; {@code false} if it was skipped because a
     * concurrent pass holds the storage's rollup lock (that pass owns the fold — the work is redundant
     * here, not lost). A caller must not advance its fold watermark on a {@code false} return, since this
     * pass folded nothing: advancing past an unfolded window would strand it (a later window only reaches
     * back a bounded margin). Single-instance stores that never skip always return {@code true}.
     */
    boolean rollupLastActiveFromActivityLog_Transaction(TransactionConnection con, long windowStartMillis)
            throws StorageQueryException;

    /**
     * Same as {@link #rollupLastActiveFromActivityLog_Transaction(TransactionConnection, long)}, but bounded to
     * the window {@code [windowStartMillis, windowEndMillis)}, so a caller can fold a large backlog in slices
     * that each fit in one transaction, advancing its watermark to {@code windowEndMillis} after each slice.
     */
    boolean rollupLastActiveFromActivityLog_Transaction(TransactionConnection con, long windowStartMillis,
                                                        long windowEndMillis)
            throws StorageQueryException;

    /**
     * One batch of {@link #rollupLastActiveFromActivityLog_Transaction(TransactionConnection, long, long)}: folds at
     * most {@code maxUsers} of the window's users, the next ones after {@code after} in (app id, user id) order
     * ({@code null} for the first batch), so a caller can commit a window with many active users in several
     * short transactions. Each batch takes the storage's rollup lock like the unbatched fold. The batch that
     * finishes the window also runs the reconcile and returns {@link LastActiveRollupBatch.Outcome#DONE}; a full
     * batch returns {@link LastActiveRollupBatch.Outcome#MORE} with its last user as the next cursor.
     * <p>
     * The default folds the whole window in one go, for storages that don't batch.
     */
    default LastActiveRollupBatch rollupLastActiveFromActivityLogBatch_Transaction(TransactionConnection con,
                                                                               long windowStartMillis,
                                                                               long windowEndMillis,
                                                                               LastActiveRollupBatch after,
                                                                               int maxUsers)
            throws StorageQueryException {
        return rollupLastActiveFromActivityLog_Transaction(con, windowStartMillis, windowEndMillis)
                ? LastActiveRollupBatch.done()
                : LastActiveRollupBatch.skipped();
    }
}
