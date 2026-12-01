/*
 * Copyright (C) 2026 Gson Authors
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
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Type adapter factory which serializes {@link PriorityQueue} elements in priority order.
 *
 * <p>By default Gson serializes a {@code PriorityQueue} like any other collection, by writing the
 * elements in iteration order. For a {@code PriorityQueue} this is the order of the internal heap,
 * which is not the order in which elements are removed by {@link PriorityQueue#poll()}. For example
 * a queue created by offering {@code 4, 2, 9, 1, 3, 5} is serialized as {@code [1,2,5,4,3,9]}.
 *
 * <p>This factory instead writes the elements in the order in which {@code poll()} would return
 * them, using the {@linkplain PriorityQueue#comparator() comparator} of the queue, or the natural
 * ordering of the elements if the queue has no comparator. The queue itself is not modified.
 *
 * <p>This behavior is not enabled by default because it is more expensive than the default
 * serialization: every serialization copies the elements and sorts the copy, which takes O(n log n)
 * time. Elements which compare as equal are written in an unspecified relative order.
 *
 * <p>Deserialization is delegated to the default Gson handling of the queue type. This creates the
 * queue using its no-args constructor and adds the elements one by one, so the queue is a valid
 * heap afterwards. A comparator is only used if the no-args constructor of the concrete queue class
 * sets one, or if an {@link com.google.gson.InstanceCreator} which creates a queue with a
 * comparator is registered.
 *
 * <p>Usage example:
 *
 * <pre>{@code
 * Gson gson = new GsonBuilder()
 *     .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
 *     .create();
 *
 * PriorityQueue<Integer> queue = new PriorityQueue<>();
 * queue.addAll(Arrays.asList(4, 2, 9, 1, 3, 5));
 * String json = gson.toJson(queue); // [1,2,3,4,5,9]
 * }</pre>
 *
 * <p>This class also serves as an example of how to delegate to other adapters: serialization uses
 * the adapter for {@code List<E>} obtained from the {@code Gson} instance, deserialization uses the
 * delegate adapter for the queue type.
 *
 * @since $next-version$
 */
public final class PriorityQueueTypeAdapterFactory implements TypeAdapterFactory {
  /** Creates a new factory. */
  public PriorityQueueTypeAdapterFactory() {}

  @Override
  public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
    if (!PriorityQueue.class.isAssignableFrom(type.getRawType())) {
      return null;
    }

    Type elementType = getElementType(type.getType());
    @SuppressWarnings("unchecked")
    TypeAdapter<List<?>> listAdapter =
        (TypeAdapter<List<?>>) gson.getAdapter(TypeToken.getParameterized(List.class, elementType));
    TypeAdapter<T> delegate = gson.getDelegateAdapter(this, type);

    return new TypeAdapter<T>() {
      @Override
      public void write(JsonWriter out, T value) throws IOException {
        if (value == null) {
          out.nullValue();
          return;
        }

        PriorityQueue<?> queue = (PriorityQueue<?>) value;
        Object[] elements = queue.toArray();
        @SuppressWarnings("unchecked")
        Comparator<Object> comparator = (Comparator<Object>) queue.comparator();
        // With a null comparator this uses natural ordering, like PriorityQueue itself
        Arrays.sort(elements, comparator);
        listAdapter.write(out, Arrays.asList(elements));
      }

      @Override
      public T read(JsonReader in) throws IOException {
        return delegate.read(in);
      }
    };
  }

  /** Returns the type of the queue elements, or {@code Object} if it cannot be determined. */
  private static Type getElementType(Type queueType) {
    if (!(queueType instanceof ParameterizedType)) {
      return Object.class;
    }
    Type elementType = ((ParameterizedType) queueType).getActualTypeArguments()[0];
    if (elementType instanceof WildcardType) {
      elementType = ((WildcardType) elementType).getUpperBounds()[0];
    } else if (elementType instanceof TypeVariable) {
      elementType = ((TypeVariable<?>) elementType).getBounds()[0];
    }
    return elementType;
  }
}
