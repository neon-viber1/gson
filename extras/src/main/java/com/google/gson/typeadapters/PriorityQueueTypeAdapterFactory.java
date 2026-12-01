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
import com.google.gson.stream.JsonWriter;
import java.io.IOException;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.WildcardType;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Type adapter factory which serializes a {@link PriorityQueue} with its elements in priority
 * order.
 *
 * <p>By default Gson treats a {@code PriorityQueue} like any other {@code Collection} and writes
 * its elements in iteration order. For a {@code PriorityQueue} this is the order of the internal
 * binary heap, which only guarantees that the first element has the highest priority; the remaining
 * elements are not necessarily sorted. For example a queue to which 4, 2, 9, 1, 3 and 5 were added
 * is written as {@code [1,2,5,4,3,9]}.
 *
 * <p>This factory instead writes the elements sorted according to the comparator of the queue (or
 * their natural ordering if the queue has no comparator), so the example above is written as {@code
 * [1,2,3,4,5,9]}. The queue itself is not modified. Elements which compare as equal may be written
 * in any order.
 *
 * <p>Writing requires copying and sorting the elements of the queue, which has a time complexity of
 * O(n log n) and requires O(n) additional memory for every serialization. This is the reason why
 * this behavior is not the default and has to be enabled explicitly:
 *
 * <pre>{@code
 * Gson gson = new GsonBuilder()
 *     .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
 *     .create();
 * }</pre>
 *
 * <p>Deserialization is not changed and uses the adapter Gson would normally use for the queue
 * type. The elements are added to the queue one by one, so the resulting queue uses natural
 * ordering of its elements unless an {@link com.google.gson.InstanceCreator} for the queue type
 * creates a queue with a comparator.
 *
 * <p>This class also serves as an example of a factory which delegates to the adapters of other
 * types: it obtains the adapter for {@code List<E>} and uses it to write the sorted elements.
 *
 * @since $next-version$
 */
public final class PriorityQueueTypeAdapterFactory implements TypeAdapterFactory {
  /** Creates a new factory. */
  public PriorityQueueTypeAdapterFactory() {}

  @Override
  public <T> TypeAdapter<T> create(Gson gson, TypeToken<T> typeToken) {
    if (!PriorityQueue.class.isAssignableFrom(typeToken.getRawType())) {
      return null;
    }

    Type elementType = getElementType(typeToken.getType());
    @SuppressWarnings("unchecked")
    TypeAdapter<List<Object>> listAdapter =
        (TypeAdapter<List<Object>>)
            gson.getAdapter(TypeToken.getParameterized(List.class, elementType));
    TypeAdapter<T> delegate = gson.getDelegateAdapter(this, typeToken);

    return new PriorityQueueAdapter<T>(listAdapter, delegate).nullSafe();
  }

  private static Type getElementType(Type queueType) {
    if (queueType instanceof ParameterizedType) {
      ParameterizedType parameterizedType = (ParameterizedType) queueType;
      if (parameterizedType.getRawType() == PriorityQueue.class) {
        Type argument = parameterizedType.getActualTypeArguments()[0];
        if (argument instanceof WildcardType) {
          argument = ((WildcardType) argument).getUpperBounds()[0];
        }
        // Type variables cannot be resolved here, use the runtime type of the elements instead
        if (argument instanceof Class || argument instanceof ParameterizedType) {
          return argument;
        }
      }
    }
    // Raw type or subclass of PriorityQueue
    return Object.class;
  }

  private static final class PriorityQueueAdapter<T> extends TypeAdapter<T> {
    private final TypeAdapter<List<Object>> listAdapter;
    private final TypeAdapter<T> delegate;

    PriorityQueueAdapter(TypeAdapter<List<Object>> listAdapter, TypeAdapter<T> delegate) {
      this.listAdapter = listAdapter;
      this.delegate = delegate;
    }

    @Override
    public void write(JsonWriter out, T value) throws IOException {
      PriorityQueue<?> queue = (PriorityQueue<?>) value;
      Object[] elements = queue.toArray();
      // Null comparator results in natural ordering
      @SuppressWarnings("unchecked")
      Comparator<Object> comparator = (Comparator<Object>) queue.comparator();
      Arrays.sort(elements, comparator);
      listAdapter.write(out, Arrays.asList(elements));
    }

    @Override
    public T read(JsonReader in) throws IOException {
      return delegate.read(in);
    }
  }
}
