/*
 *    Copyright (c) 2026, VRAI Labs and/or its affiliates. All rights reserved.
 *
 *    This software is licensed under the Apache License, Version 2.0 (the
 *    "License") as published by the Apache Software Foundation.
 *
 *    You may not use this file except in compliance with the License.
 *    You may obtain a copy of the License at http://www.apache.org/licenses/LICENSE-2.0
 *
 *    Unless required by applicable law or agreed to in writing, software
 *    distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 *    WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 *    License for the specific language governing permissions and limitations
 *    under the License.
 *
 */

package io.supertokens.pluginInterface;

/**
 * How the core process that owns a storage uses it. See
 * {@link Storage#initStorage(boolean, java.util.List, StorageInitMode)}.
 */
public enum StorageInitMode {
    /**
     * The core reads and writes. The storage creates or migrates its schema while initialising, as it always has.
     */
    READ_WRITE,
    /**
     * The core only reads. The storage creates nothing and writes nothing while initialising: no schema creation or
     * migration and no tenant registration. The schema and the tenants must already exist, and the connections the
     * storage opens should refuse writes.
     */
    READ_ONLY
}
