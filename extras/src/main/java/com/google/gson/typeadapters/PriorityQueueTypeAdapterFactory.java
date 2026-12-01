/*
 * Copyright (C) 2026 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.gson.typeadapters;

import com.google.gson.Gson;
import com.google.gson.TypeAdapter;
import com.google.gson.TypeAdapterFactory;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Type adapter factory which serializes a {@link PriorityQueue} with its elements in the order in
 * which {@link PriorityQueue#poll()} would return them.
 *
 * <p>By default Gson serializes a {@code PriorityQueue} like any other {@code Collection}, using
 * its iterator. The iterator of a {@code PriorityQueue} does not return the elements in priority
 * order; it returns them in the order of the internal binary heap, which only guarantees that the
 * first element is the smallest one. For example, a queue created by offering 4, 2, 9, 1, 3 and 5
 * is serialized by default as {@code [1,2,5,4,3,9]}. Gson does not do anything about this by
 * default because sorting the elements for every queue would be inefficient and would change the
 * behavior for existing code. This factory is therefore opt-in:
 *
 * <pre>{@code
 * Gson gson = new GsonBuilder()
 *     .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
 *     .create();
 * String json = gson.toJson(queue); // [1,2,3,4,5,9]
 * }</pre>
 *
 * <p>Only the exact type {@code PriorityQueue} is handled; subclasses and other queue types such as
 * {@link java.util.concurrent.PriorityBlockingQueue} are not affected. Every serialization copies
 * the elements into an array and sorts it with the comparator of the queue (or the natural ordering
 * if it has none), which takes O(n log n) time. The queue itself is not modified.
 *
 * <p>Deserialization is not changed, it is performed by the adapter Gson would otherwise use for
 * {@code PriorityQueue}. The comparator of a queue is not part of the JSON data, so a deserialized
 * queue uses the natural ordering of its elements, unless an {@link
 * com.google.gson.InstanceCreator} for the {@code PriorityQueue} type has been registered with
 * {@link com.google.gson.GsonBuilder#registerTypeAdapter(Type, Object)}.
 *
 * <p>This class also serves as an example for a factory which delegates to other adapters obtained
 * from the {@link Gson} instance: serialization is delegated to the adapter for {@code List}
 * (created with {@link Gson#getAdapter(TypeToken)}), deserialization to the adapter which would
 * have been used without this factory (obtained with {@link Gson#getDelegateAdapter(
 * TypeAdapterFactory, TypeToken)}).
 *
 * @since $next-version$
 */
public final class PriorityQueueTypeAdapterFactory implements TypeAdapterFactory {
  public PriorityQueueTypeAdapterFactory() {}

  @Override
  public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
    if (type.getRawType() != PriorityQueue.class) {
      return null;
    }

    Type elementType = Object.class;
    if (type.getType() instanceof ParameterizedType) {
      elementType = ((ParameterizedType) type.getType()).getActualTypeArguments()[0];
    }

    TypeAdapter<T> deserializationDelegate = gson.getDelegateAdapter(this, type);

    @SuppressWarnings("unchecked")
    TypeAdapter<List<Object>> listAdapter =
        (TypeAdapter<List<Object>>)
            gson.getAdapter(TypeToken.getParameterized(List.class, elementType));

    return new TypeAdapter<T>() {
      @Override
      public void write(JsonWriter out, T value) throws IOException {
        if (value == null) {
          out.nullValue();
          return;
        }

        PriorityQueue<?> queue = (PriorityQueue<?>) value;
        Object[] elements = queue.toArray();
        // A null comparator means natural ordering
        @SuppressWarnings("unchecked")
        Comparator<Object> comparator = (Comparator<Object>) queue.comparator();
        Arrays.sort(elements, comparator);
        listAdapter.write(out, Arrays.asList(elements));
      }

      @Override
      public T read(JsonReader in) throws IOException {
        return deserializationDelegate.read(in);
      }
    };
  }
}
