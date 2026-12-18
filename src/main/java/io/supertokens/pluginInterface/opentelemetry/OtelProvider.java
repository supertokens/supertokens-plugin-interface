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

import io.supertokens.pluginInterface.multitenancy.TenantIdentifier;

import java.util.Map;

public interface OtelProvider {
    static final String RESOURCE_ID = "io.supertokens.telemetry.TelemetryProvider";

    public void createLogEvent(TenantIdentifier tenantIdentifier, String logMessage, String logLevel);
    public void createLogEvent(TenantIdentifier tenantIdentifier, String logMessage, String logLevel, Map<String, String> additionalAttributes);

    /**
     * @return true when an externally-installed OpenTelemetry agent (e.g. {@code --javaagent})
     * is active, in which case the core must not double-instrument things the agent already
     * covers (e.g. JDBC CLIENT spans and HikariCP {@code db.client.connection.*} metrics).
     */
    default boolean isExternalAgentActive() {
        return false;
    }

    /**
     * Starts a database operation or transaction span and makes it the current span for the
     * calling thread. Always {@link DbSpan#close()} the returned span (ideally via
     * try-with-resources) to end it.
     */
    default DbSpan startDbSpan(String spanName, String dbSystem, String dbNamespace, String operationName,
            String collectionName, String querySummary, String poolName, boolean isTransaction) {
        return DbSpan.NOOP;
    }

    /**
     * Records the duration of a database client operation as a histogram sample.
     * {@code errorSqlState} is the SQL state (or empty/null) when the operation failed.
     */
    default void recordDbOperationDuration(String dbSystem, String dbNamespace, String operationName,
            String collectionName, String querySummary, String poolName, String errorSqlState,
            double durationSeconds) {
    }

    /**
     * Records the total duration of a database transaction (including retries) as a
     * histogram sample. {@code outcome} is e.g. "committed" / "rolled-back" and
     * {@code attempts} is 1 for a transaction that never retried.
     */
    default void recordDbTransaction(String dbSystem, String poolName, String isolationLevel, String outcome,
            int attempts, double durationSeconds) {
    }

    /**
     * Counts one transaction retry, with {@code reason} e.g. "serialization_failure",
     * "deadlock_detected" or "lock_not_available".
     */
    default void recordDbTransactionRetry(String dbSystem, String poolName, String reason) {
    }

    /**
     * Registers a connection pool so the telemetry layer can export its {@code db.client.connection.*}
     * gauges and record its timing events, tagged with {@code poolName}. The returned recorder must be
     * {@link ConnectionPoolMetricsRecorder#close() closed} when the pool shuts down.
     */
    default ConnectionPoolMetricsRecorder registerConnectionPoolMetrics(String poolName,
            ConnectionPoolMetricsSupplier supplier) {
        return ConnectionPoolMetricsRecorder.NOOP;
    }
}
