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

import static com.google.common.truth.Truth.assertThat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import org.junit.Test;

public class PriorityQueueTypeAdapterFactoryTest {
  private static final Type INTEGER_QUEUE_TYPE =
      new TypeToken<PriorityQueue<Integer>>() {}.getType();

  private final Gson gson =
      new GsonBuilder().registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory()).create();

  private static PriorityQueue<Integer> createQueue(Comparator<Integer> comparator) {
    PriorityQueue<Integer> queue = new PriorityQueue<>(comparator);
    queue.offer(4);
    queue.offer(2);
    queue.offer(9);
    queue.offer(1);
    queue.offer(3);
    queue.offer(5);
    return queue;
  }

  private static List<Integer> pollAll(PriorityQueue<Integer> queue) {
    List<Integer> elements = new ArrayList<>();
    while (!queue.isEmpty()) {
      elements.add(queue.poll());
    }
    return elements;
  }

  @Test
  public void testSerializePriorityOrder() {
    PriorityQueue<Integer> queue = createQueue(null);

    assertThat(gson.toJson(queue)).isEqualTo("[1,2,3,4,5,9]");
    assertThat(gson.toJson(queue, INTEGER_QUEUE_TYPE)).isEqualTo("[1,2,3,4,5,9]");

    // Serialization must not modify the queue
    assertThat(queue).hasSize(6);
    assertThat(pollAll(queue)).containsExactly(1, 2, 3, 4, 5, 9).inOrder();
  }

  @Test
  public void testSerializeCustomComparator() {
    PriorityQueue<Integer> queue = createQueue(Comparator.reverseOrder());
    assertThat(gson.toJson(queue, INTEGER_QUEUE_TYPE)).isEqualTo("[9,5,4,3,2,1]");
  }

  @Test
  public void testDeserializeUnsorted() {
    PriorityQueue<Integer> queue = gson.fromJson("[22, 10, 20]", INTEGER_QUEUE_TYPE);
    assertThat(queue.remove()).isEqualTo(10);
    assertThat(queue.remove()).isEqualTo(20);
    assertThat(queue.remove()).isEqualTo(22);
    assertThat(queue).isEmpty();
  }

  @Test
  public void testRoundTrip() {
    String json = gson.toJson(createQueue(null), INTEGER_QUEUE_TYPE);
    PriorityQueue<Integer> deserialized = gson.fromJson(json, INTEGER_QUEUE_TYPE);
    assertThat(gson.toJson(deserialized, INTEGER_QUEUE_TYPE)).isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testEmpty() {
    assertThat(gson.toJson(new PriorityQueue<Integer>(), INTEGER_QUEUE_TYPE)).isEqualTo("[]");

    PriorityQueue<Integer> deserialized = gson.fromJson("[]", INTEGER_QUEUE_TYPE);
    assertThat(deserialized).isEmpty();
  }

  @Test
  public void testNull() {
    assertThat(gson.toJson(null, INTEGER_QUEUE_TYPE)).isEqualTo("null");

    PriorityQueue<Integer> deserialized = gson.fromJson("null", INTEGER_QUEUE_TYPE);
    assertThat(deserialized).isNull();
  }

  private static class WithQueueField {
    PriorityQueue<String> queue;
  }

  @Test
  public void testField() {
    WithQueueField object = new WithQueueField();
    object.queue = new PriorityQueue<>(Arrays.asList("c", "a", "b"));
    assertThat(gson.toJson(object)).isEqualTo("{\"queue\":[\"a\",\"b\",\"c\"]}");

    WithQueueField deserialized =
        gson.fromJson("{\"queue\":[\"c\",\"a\",\"b\"]}", WithQueueField.class);
    assertThat(deserialized.queue.poll()).isEqualTo("a");
    assertThat(deserialized.queue.poll()).isEqualTo("b");
    assertThat(deserialized.queue.poll()).isEqualTo("c");
  }

  @Test
  public void testRawAndWildcardTypes() {
    @SuppressWarnings("rawtypes")
    PriorityQueue rawQueue = gson.fromJson("[\"b\", \"a\"]", PriorityQueue.class);
    assertThat(rawQueue.poll()).isEqualTo("a");

    PriorityQueue<? extends Integer> wildcardQueue =
        gson.fromJson("[3, 1, 2]", new TypeToken<PriorityQueue<? extends Integer>>() {});
    assertThat(wildcardQueue.poll()).isEqualTo(1);
    assertThat(gson.toJson(wildcardQueue)).isEqualTo("[2,3]");
  }

  @Test
  public void testOtherTypesNotHandled() {
    PriorityQueueTypeAdapterFactory factory = new PriorityQueueTypeAdapterFactory();
    assertThat(factory.create(gson, new TypeToken<List<Integer>>() {})).isNull();
    assertThat(factory.create(gson, new TypeToken<ArrayList<Integer>>() {})).isNull();
  }
}
