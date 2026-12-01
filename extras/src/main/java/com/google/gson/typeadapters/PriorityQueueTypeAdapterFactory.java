/*
 * Copyright (C) 2025 Gson Authors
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
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Type adapter factory which serializes a {@link PriorityQueue} in priority order.
 *
 * <p>By default Gson serializes a {@code PriorityQueue} in the order of its iterator. That is the
 * order of the internal binary heap, which only guarantees that the head is the smallest element
 * but not that the remaining elements are sorted. For example, a queue created by offering {@code
 * 4, 2, 9, 1, 3, 5} is serialized as {@code [1,2,5,4,3,9]} by default. This factory instead writes
 * {@code [1,2,3,4,5,9]}.
 *
 * <p>Usage example:
 *
 * <pre>{@code
 * Gson gson = new GsonBuilder()
 *     .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
 *     .create();
 * }</pre>
 *
 * <p>The adapter delegates to the adapter Gson provides for {@code List<E>}, so elements are
 * written and read like list elements.
 *
 * <p>Limitations:
 *
 * <ul>
 *   <li>Serialization copies the queue and sorts the copy using the comparator of the queue (or the
 *       natural ordering if there is none). This takes O(n log n) time for every write. The queue
 *       itself is not modified.
 *   <li>Deserialization always creates a {@code PriorityQueue} with natural ordering; a custom
 *       comparator is not restored. The elements therefore have to be {@link Comparable}.
 *   <li>A {@code PriorityQueue} does not permit {@code null} elements, so they are not supported.
 *   <li>Only the exact class {@code PriorityQueue} is handled, subclasses are not.
 * </ul>
 *
 * @since $next-version$
 */
public final class PriorityQueueTypeAdapterFactory implements TypeAdapterFactory {
  @Override
  public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
    if (type.getRawType() != PriorityQueue.class) {
      return null;
    }

    Type elementType = Object.class;
    Type queueType = type.getType();
    if (queueType instanceof ParameterizedType) {
      elementType = ((ParameterizedType) queueType).getActualTypeArguments()[0];
      if (elementType instanceof WildcardType) {
        elementType = ((WildcardType) elementType).getUpperBounds()[0];
      }
    }

    // List<E> adapter is a TypeAdapter<List<E>>, element type is only known at runtime
    @SuppressWarnings("unchecked")
    TypeAdapter<List<Object>> listAdapter =
        (TypeAdapter<List<Object>>)
            gson.getAdapter(TypeToken.getParameterized(List.class, elementType));

    @SuppressWarnings("unchecked")
    TypeAdapter<T> adapter = (TypeAdapter<T>) new PriorityQueueAdapter(listAdapter);
    return adapter;
  }

  private static final class PriorityQueueAdapter extends TypeAdapter<PriorityQueue<Object>> {
    private final TypeAdapter<List<Object>> listAdapter;

    PriorityQueueAdapter(TypeAdapter<List<Object>> listAdapter) {
      this.listAdapter = listAdapter;
    }

    @Override
    public void write(JsonWriter out, PriorityQueue<Object> queue) throws IOException {
      if (queue == null) {
        out.nullValue();
        return;
      }
      List<Object> sorted = new ArrayList<>(queue);
      // Comparator is null for natural ordering, which List.sort accepts
      sorted.sort(queue.comparator());
      listAdapter.write(out, sorted);
    }

    @Override
    public PriorityQueue<Object> read(JsonReader in) throws IOException {
      if (in.peek() == JsonToken.NULL) {
        in.nextNull();
        return null;
      }
      List<Object> list = listAdapter.read(in);
      PriorityQueue<Object> queue = new PriorityQueue<>();
      queue.addAll(list);
      return queue;
    }
  }
}
