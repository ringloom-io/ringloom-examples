// SPDX-License-Identifier: Apache-2.0
package io.ringloom.examples.topics;

import io.ringloom.framework.serialization.SerializerRegistry;
import io.ringloom.framework.serializer.fory.ForySerializerConfig;
import io.ringloom.framework.serializer.fory.ForySerializerModule;
import java.util.List;

// tag::serializers[]
/**
 * Framework 0.1.0 generates Fory registration for clients, handlers and KV stores, but not for
 * topic publishers or topic handlers. Services that use Fory only on topics register it here.
 */
public final class TradeSerializers {
    public static SerializerRegistry registry() {
        SerializerRegistry.Builder builder = SerializerRegistry.builder();
        new ForySerializerModule().register(builder, ForySerializerConfig.defaults(), List.of(Trade.class));
        return builder.build();
    }

    private TradeSerializers() {}
}
// end::serializers[]
