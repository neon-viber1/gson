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

import static com.google.common.truth.Truth.assertThat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import org.junit.Test;

public class PriorityQueueTypeAdapterFactoryTest {
  private final Gson gson =
      new GsonBuilder().registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory()).create();

  private static Queue<Integer> createReportedQueue() {
    Queue<Integer> queue = new PriorityQueue<>();
    for (int i : new int[] {4, 2, 9, 1, 3, 5}) {
      queue.offer(i);
    }
    return queue;
  }

  private static <T> List<T> drain(Queue<T> queue) {
    List<T> result = new ArrayList<>();
    T element;
    while ((element = queue.poll()) != null) {
      result.add(element);
    }
    return result;
  }

  @Test
  public void testSerializeInPriorityOrder() {
    // Without the factory the output is the heap order [1,2,5,4,3,9]
    assertThat(gson.toJson(createReportedQueue())).isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testSerializeDoesNotModifyQueue() {
    Queue<Integer> queue = createReportedQueue();
    gson.toJson(queue);
    assertThat(queue).hasSize(6);
    assertThat(drain(queue)).containsExactly(1, 2, 3, 4, 5, 9).inOrder();
  }

  @Test
  public void testSerializeWithComparator() {
    Queue<Integer> queue = new PriorityQueue<>(Collections.reverseOrder());
    queue.addAll(Arrays.asList(4, 2, 9, 1, 3, 5));
    assertThat(gson.toJson(queue)).isEqualTo("[9,5,4,3,2,1]");
  }

  @Test
  public void testDeserialize() {
    PriorityQueue<Integer> queue =
        gson.fromJson("[22,10,20]", new TypeToken<PriorityQueue<Integer>>() {});
    assertThat(drain(queue)).containsExactly(10, 20, 22).inOrder();
  }

  @Test
  public void testRoundTrip() {
    String json = gson.toJson(createReportedQueue());
    PriorityQueue<Integer> queue = gson.fromJson(json, new TypeToken<PriorityQueue<Integer>>() {});
    assertThat(drain(queue)).containsExactly(1, 2, 3, 4, 5, 9).inOrder();
  }

  private static class Holder {
    PriorityQueue<Integer> queue;
    Queue<Integer> declaredAsQueue;
  }

  @Test
  public void testFields() {
    Holder holder = new Holder();
    holder.queue = new PriorityQueue<>(Arrays.asList(4, 2, 9));
    holder.declaredAsQueue = new PriorityQueue<>(Arrays.asList(4, 2, 9));
    assertThat(gson.toJson(holder)).isEqualTo("{\"queue\":[2,4,9],\"declaredAsQueue\":[2,4,9]}");
  }

  @Test
  public void testEmpty() {
    TypeToken<PriorityQueue<Integer>> type = new TypeToken<PriorityQueue<Integer>>() {};
    assertThat(gson.toJson(new PriorityQueue<Integer>())).isEqualTo("[]");
    assertThat(gson.fromJson("[]", type)).isEmpty();
  }

  @Test
  public void testNull() {
    TypeToken<PriorityQueue<Integer>> type = new TypeToken<PriorityQueue<Integer>>() {};
    assertThat(gson.toJson(null, type.getType())).isEqualTo("null");
    assertThat(gson.fromJson("null", type)).isNull();
  }

  @Test
  public void testStringElements() {
    PriorityQueue<String> queue = new PriorityQueue<>(Arrays.asList("b", "c", "a"));
    assertThat(gson.toJson(queue)).isEqualTo("[\"a\",\"b\",\"c\"]");
  }

  @Test
  public void testOtherCollectionsUnaffected() {
    assertThat(gson.toJson(new ArrayList<>(Arrays.asList(4, 2, 9)))).isEqualTo("[4,2,9]");
  }
}
