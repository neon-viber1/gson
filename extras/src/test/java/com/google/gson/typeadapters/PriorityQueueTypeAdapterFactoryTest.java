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
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import org.junit.Test;

public class PriorityQueueTypeAdapterFactoryTest {
  private static final Gson GSON =
      new GsonBuilder().registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory()).create();

  private static PriorityQueue<Integer> createQueue(PriorityQueue<Integer> queue) {
    for (int i : new int[] {4, 2, 9, 1, 3, 5}) {
      queue.offer(i);
    }
    return queue;
  }

  private static List<Integer> drain(PriorityQueue<Integer> queue) {
    List<Integer> result = new ArrayList<>();
    while (!queue.isEmpty()) {
      result.add(queue.poll());
    }
    return result;
  }

  @Test
  public void testWithoutFactory() {
    // Documents the default behavior, which is not changed: iteration (heap) order is used
    PriorityQueue<Integer> queue = createQueue(new PriorityQueue<>());
    assertThat(new Gson().toJson(queue)).isEqualTo("[1,2,5,4,3,9]");
  }

  @Test
  public void testSerializeInPriorityOrder() {
    PriorityQueue<Integer> queue = createQueue(new PriorityQueue<>());
    assertThat(GSON.toJson(queue)).isEqualTo("[1,2,3,4,5,9]");
    assertThat(GSON.toJson(queue, new TypeToken<PriorityQueue<Integer>>() {}.getType()))
        .isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testSerializeDoesNotModifyQueue() {
    PriorityQueue<Integer> queue = createQueue(new PriorityQueue<>());
    String unused = GSON.toJson(queue);
    assertThat(queue).hasSize(6);
    assertThat(drain(queue)).containsExactly(1, 2, 3, 4, 5, 9).inOrder();
  }

  @Test
  public void testSerializeWithComparator() {
    PriorityQueue<Integer> queue = createQueue(new PriorityQueue<>(Comparator.reverseOrder()));
    assertThat(GSON.toJson(queue)).isEqualTo("[9,5,4,3,2,1]");
    assertThat(queue.comparator()).isNotNull();
    assertThat(queue).hasSize(6);
  }

  @Test
  public void testSerializeEmpty() {
    assertThat(GSON.toJson(new PriorityQueue<Integer>())).isEqualTo("[]");
  }

  @Test
  public void testSerializeNull() {
    assertThat(GSON.toJson(null, new TypeToken<PriorityQueue<Integer>>() {}.getType()))
        .isEqualTo("null");

    Holder holder = new Holder();
    assertThat(holder.queue).isNull();
    assertThat(GSON.toJson(holder)).isEqualTo("{}");

    Gson serializeNulls =
        new GsonBuilder()
            .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
            .serializeNulls()
            .create();
    assertThat(serializeNulls.toJson(holder)).isEqualTo("{\"queue\":null}");
  }

  private static class Holder {
    PriorityQueue<Integer> queue = null;
  }

  @Test
  public void testSerializeField() {
    Holder holder = new Holder();
    holder.queue = createQueue(new PriorityQueue<>());
    assertThat(GSON.toJson(holder)).isEqualTo("{\"queue\":[1,2,3,4,5,9]}");
  }

  @Test
  public void testDeserialize() {
    PriorityQueue<Integer> queue =
        GSON.fromJson("[22,10,20]", new TypeToken<PriorityQueue<Integer>>() {});
    assertThat(drain(queue)).containsExactly(10, 20, 22).inOrder();

    assertThat(GSON.<PriorityQueue<Integer>>fromJson("null", new TypeToken<>() {})).isNull();
  }

  @Test
  public void testRoundTrip() {
    PriorityQueue<Integer> queue = createQueue(new PriorityQueue<>());
    String json = GSON.toJson(queue);
    PriorityQueue<Integer> deserialized =
        GSON.fromJson(json, new TypeToken<PriorityQueue<Integer>>() {});
    assertThat(GSON.toJson(deserialized)).isEqualTo("[1,2,3,4,5,9]");
    assertThat(drain(deserialized)).containsExactly(1, 2, 3, 4, 5, 9).inOrder();
  }

  @Test
  @SuppressWarnings({"rawtypes", "unchecked"})
  public void testRawQueue() {
    PriorityQueue queue = new PriorityQueue();
    queue.offer("b");
    queue.offer("c");
    queue.offer("a");
    assertThat(GSON.toJson(queue)).isEqualTo("[\"a\",\"b\",\"c\"]");
  }

  @Test
  public void testWildcardElementType() {
    PriorityQueue<Integer> queue = createQueue(new PriorityQueue<>());
    assertThat(GSON.toJson(queue, new TypeToken<PriorityQueue<? extends Number>>() {}.getType()))
        .isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  @SuppressWarnings("serial")
  public void testQueueSubclass() {
    class MyQueue extends PriorityQueue<Integer> {}
    MyQueue queue = new MyQueue();
    queue.addAll(Arrays.asList(4, 2, 9, 1, 3, 5));
    assertThat(GSON.toJson(queue)).isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testOtherCollectionsNotAffected() {
    assertThat(GSON.toJson(Arrays.asList(4, 2, 9))).isEqualTo("[4,2,9]");
  }
}
