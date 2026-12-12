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
 * A read-only snapshot of a database connection pool's current state. Implemented by
 * plugins (e.g. on top of HikariCP's pool MX bean) and polled by the telemetry layer when
 * exporting {@code db.client.connection.*} gauges.
 *
 * <p>This interface is deliberately pure Java (no OpenTelemetry types) because plugins are
 * loaded through a {@link java.net.URLClassLoader} that cannot see the core's OTel classes.
 */
public interface ConnectionPoolMetricsSupplier {

    /**
     * @return the number of connections currently in use (checked out of the pool).
     */
    int getActiveConnections();

    /**
     * @return the number of idle connections sitting in the pool.
     */
    int getIdleConnections();

    /**
     * @return the total number of connections in the pool (active + idle).
     */
    int getTotalConnections();

    /**
     * @return the number of threads currently waiting to acquire a connection.
     */
    int getPendingThreads();

    /**
     * @return the configured maximum pool size.
     */
    int getMaxConnections();

    /**
     * @return the configured minimum number of idle connections the pool keeps around.
     */
    int getMinConnections();
}
