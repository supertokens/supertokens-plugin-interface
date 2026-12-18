/*
 *    Copyright (c) 2025, VRAI Labs and/or its affiliates. All rights reserved.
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

package io.supertokens.pluginInterface.opentelemetry;

/**
 * A per-connection-pool handle, handed out by
 * {@link OtelProvider#registerConnectionPoolMetrics(String, ConnectionPoolMetricsSupplier)}.
 * Plugins call the {@code record*} methods from their pool's own event hooks
 * (connection created / acquired / returned / acquisition timed out) and call {@link #close()}
 * when the pool (e.g. a tenant storage) shuts down, so the pool's gauge registrations are
 * unregistered.
 *
 * <p>This interface is deliberately pure Java (no OpenTelemetry types) because plugins are
 * loaded through a {@link java.net.URLClassLoader} that cannot see the core's OTel classes.
 * The no-op singleton {@link #NOOP} is used whenever telemetry is disabled (or an external
 * agent already instruments the pool), so plugin code can call through it unconditionally.
 */
public interface ConnectionPoolMetricsRecorder extends AutoCloseable {

    /**
     * A do-nothing recorder. All methods are no-ops, so this is safe to hand out (and use)
     * when telemetry is disabled.
     */
    ConnectionPoolMetricsRecorder NOOP = new ConnectionPoolMetricsRecorder() {
    };

    /**
     * Records how long (in milliseconds) it took to create (connect to) a new database
     * connection.
     */
    default void recordConnectionCreatedMillis(long millis) {
    }

    /**
     * Records how long (in nanoseconds) a caller waited to acquire a connection from the
     * pool.
     */
    default void recordConnectionAcquiredNanos(long nanos) {
    }

    /**
     * Records how long (in milliseconds) a connection was used before being returned to the
     * pool.
     */
    default void recordConnectionUsageMillis(long millis) {
    }

    /**
     * Records that a caller failed to acquire a connection because the pool's acquisition
     * timeout expired.
     */
    default void recordConnectionTimeout() {
    }

    /**
     * Unregisters this pool's gauge/metric registrations. Safe to call multiple times; only
     * the first call has any effect.
     */
    @Override
    default void close() {
    }
}
