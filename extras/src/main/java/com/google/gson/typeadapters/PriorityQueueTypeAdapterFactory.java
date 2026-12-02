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
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Type adapter factory which serializes the elements of a {@link PriorityQueue} in priority order,
 * that is, in the order in which {@link PriorityQueue#poll()} would return them.
 *
 * <p>By default Gson serializes a {@code PriorityQueue} like any other {@code Collection}, using
 * the order of its {@linkplain PriorityQueue#iterator() iterator}. That order reflects the internal
 * heap layout of the queue and is not guaranteed to be in any particular order. For example a queue
 * to which the values 4, 2, 9, 1, 3, 5 were added in that order is serialized by default as {@code
 * [1,2,5,4,3,9]}. With this factory registered it is serialized as {@code [1,2,3,4,5,9]}:
 *
 * <pre>{@code
 * Gson gson = new GsonBuilder()
 *     .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
 *     .create();
 * }</pre>
 *
 * <p>This factory is also an example of how a {@link TypeAdapterFactory} can delegate to the
 * adapter Gson uses for another type: elements are serialized and deserialized by the adapter Gson
 * uses for {@code List<E>}, where {@code E} is the element type of the queue.
 *
 * <p>Limitations:
 *
 * <ul>
 *   <li>For serialization the elements of the queue are copied to a list which is then sorted, so
 *       each serialization of a queue with n elements takes O(n log n) time and O(n) additional
 *       memory. The queue itself is not modified.
 *   <li>The {@linkplain PriorityQueue#comparator() comparator} of a queue is used to determine the
 *       order of the serialized elements, but it is not stored in the JSON data. Deserialized
 *       queues always use the natural ordering of their elements, so the elements must implement
 *       {@link Comparable}; otherwise a {@link ClassCastException} is thrown, as for any {@code
 *       PriorityQueue} without comparator.
 *   <li>Only values whose type is exactly {@code PriorityQueue} (for example a field declared as
 *       {@code PriorityQueue<Integer>}) are handled. Subclasses of {@code PriorityQueue} and fields
 *       declared with other types such as {@code Queue<Integer>} or {@code Collection<Integer>} are
 *       not affected by this factory.
 * </ul>
 *
 * <p>The artifacts of the Gson extras module are not deployed to Maven Central; to use this factory
 * copy its source code into your project.
 */
public final class PriorityQueueTypeAdapterFactory implements TypeAdapterFactory {
  /** Creates a new factory. */
  public PriorityQueueTypeAdapterFactory() {}

  @Override
  public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> type) {
    // Only handle exactly PriorityQueue; deserializing a subclass as a plain PriorityQueue would
    // produce a value of the wrong type
    if (type.getRawType() != PriorityQueue.class) {
      return null;
    }

    Type elementType = getElementType(type.getType());
    @SuppressWarnings("unchecked")
    TypeAdapter<T> adapter =
        (TypeAdapter<T>)
            createAdapter(gson.getAdapter(TypeToken.getParameterized(List.class, elementType)));
    return adapter;
  }

  private static Type getElementType(Type priorityQueueType) {
    if (priorityQueueType instanceof ParameterizedType) {
      Type elementType = ((ParameterizedType) priorityQueueType).getActualTypeArguments()[0];
      if (elementType instanceof WildcardType) {
        elementType = ((WildcardType) elementType).getUpperBounds()[0];
      }
      return elementType;
    }
    // Raw PriorityQueue
    return Object.class;
  }

  @SuppressWarnings("unchecked")
  private static <E> TypeAdapter<PriorityQueue<E>> createAdapter(TypeAdapter<?> listAdapter) {
    return new PriorityQueueAdapter<>((TypeAdapter<List<E>>) listAdapter).nullSafe();
  }

  private static final class PriorityQueueAdapter<E> extends TypeAdapter<PriorityQueue<E>> {
    private final TypeAdapter<List<E>> listAdapter;

    PriorityQueueAdapter(TypeAdapter<List<E>> listAdapter) {
      this.listAdapter = listAdapter;
    }

    @Override
    public void write(JsonWriter out, PriorityQueue<E> queue) throws IOException {
      // Sort a copy instead of polling the elements to not modify the queue
      List<E> sorted = new ArrayList<>(queue);
      // A null comparator means natural ordering, which is also what the queue uses in that case
      sorted.sort(queue.comparator());
      listAdapter.write(out, sorted);
    }

    @Override
    public PriorityQueue<E> read(JsonReader in) throws IOException {
      List<E> elements = listAdapter.read(in);
      // Initial capacity must be >= 1
      PriorityQueue<E> queue = new PriorityQueue<>(Math.max(1, elements.size()));
      queue.addAll(elements);
      return queue;
    }
  }
}
