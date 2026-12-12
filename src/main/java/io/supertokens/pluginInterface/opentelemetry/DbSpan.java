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
 * A single database operation or transaction span, as handed out by
 * {@link OtelProvider#startDbSpan(String, String, String, String, String, String, String, boolean)}.
 *
 * <p>This interface is deliberately pure Java (no OpenTelemetry types) because plugins are
 * loaded through a {@link java.net.URLClassLoader} that cannot see the core's OTel classes.
 * The core's {@code TelemetryProvider} implements it on top of the OpenTelemetry SDK; the
 * no-op singleton {@link #NOOP} is used whenever no provider (or no SDK) is available, so
 * plugin code can call through it unconditionally.
 *
 * <p>Always call {@link #close()} (typically in a try-with-resources block) to end the span;
 * close is idempotent.
 */
public interface DbSpan extends AutoCloseable {

    /**
     * A do-nothing span. All methods are no-ops, so this is safe to hand out (and use)
     * when telemetry is disabled.
     */
    DbSpan NOOP = new DbSpan() {
    };

    /**
     * Sets a string attribute on this span (e.g. a bound statement name). Null values are
     * ignored.
     */
    default void setAttribute(String key, String value) {
    }

    /**
     * Sets a long attribute on this span (e.g. the number of rows affected). Null keys are
     * ignored.
     */
    default void setAttribute(String key, long value) {
    }

    /**
     * Records an error against this span, marking it as failed. {@code sqlState} is the SQL
     * state from the driver when available (e.g. {@code 40001} for a serialization failure),
     * and {@code error} is the thrown exception.
     */
    default void recordError(String sqlState, Throwable error) {
    }

    /**
     * Ends the span. Safe to call multiple times; only the first call has any effect.
     */
    @Override
    default void close() {
    }
}
