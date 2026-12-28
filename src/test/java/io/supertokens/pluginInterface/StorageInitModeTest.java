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

import io.supertokens.pluginInterface.exceptions.DbInitException;
import io.supertokens.pluginInterface.multitenancy.TenantIdentifier;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class StorageInitModeTest {

    // A storage written before StorageInitMode existed: it only implements the two-argument initStorage. Every
    // other call on it fails, so the test cannot pass by accident through some other method.
    private static Storage storageThatOnlyKnowsTheTwoArgumentInit(List<String> initCalls) {
        InvocationHandler handler = new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                if (method.isDefault()) {
                    return InvocationHandler.invokeDefault(proxy, method, args);
                }
                if (method.getName().equals("initStorage")) {
                    initCalls.add("initStorage(" + args[0] + ", " + ((List<?>) args[1]).size() + " tenants)");
                    return null;
                }
                throw new UnsupportedOperationException(method.getName());
            }
        };
        return (Storage) Proxy.newProxyInstance(Storage.class.getClassLoader(), new Class<?>[]{Storage.class},
                handler);
    }

    @Test
    public void initStorageWithModeIsADefaultMethodSoThatAStorageWrittenBeforeItStillCompiles() throws Exception {
        Method method = Storage.class.getMethod("initStorage", boolean.class, List.class, StorageInitMode.class);

        assertTrue(method.isDefault());
    }

    @Test
    public void defaultInitStorageWithModeCallsTheTwoArgumentMethodWithTheSameArguments() throws Exception {
        List<String> initCalls = new ArrayList<>();
        Storage storage = storageThatOnlyKnowsTheTwoArgumentInit(initCalls);

        storage.initStorage(true, List.of(TenantIdentifier.BASE_TENANT), StorageInitMode.READ_WRITE);

        assertEquals(List.of("initStorage(true, 1 tenants)"), initCalls);
    }

    @Test
    public void defaultRefusesReadOnlyModeInsteadOfInitialisingAsUsual() {
        // Initialising as usual writes (schema, tenant registration). On a database that accepts writes that would
        // go through, so a storage that does not know the mode must refuse it: the core then does not start.
        List<String> initCalls = new ArrayList<>();
        Storage storage = storageThatOnlyKnowsTheTwoArgumentInit(initCalls);

        DbInitException e = assertThrows(DbInitException.class,
                () -> storage.initStorage(false, List.of(), StorageInitMode.READ_ONLY));

        assertTrue(e.getMessage(), e.getMessage().contains("does not support read-only mode"));
        assertEquals(List.of(), initCalls);
    }
}
