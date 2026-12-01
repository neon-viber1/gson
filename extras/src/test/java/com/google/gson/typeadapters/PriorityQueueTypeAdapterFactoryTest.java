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
import com.google.gson.InstanceCreator;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import org.junit.Test;

public class PriorityQueueTypeAdapterFactoryTest {
  private final Gson gson =
      new GsonBuilder().registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory()).create();

  private static <T> PriorityQueue<T> queueOf(PriorityQueue<T> queue, List<T> elements) {
    for (T element : elements) {
      queue.offer(element);
    }
    return queue;
  }

  private static PriorityQueue<Integer> reporterQueue() {
    return queueOf(new PriorityQueue<>(), Arrays.asList(4, 2, 9, 1, 3, 5));
  }

  @Test
  public void testSerializeNaturalOrder() {
    Queue<Integer> queue = reporterQueue();
    // Without the factory the heap order is used
    assertThat(new Gson().toJson(queue)).isEqualTo("[1,2,5,4,3,9]");
    assertThat(gson.toJson(queue)).isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testSerializeDoesNotModifyQueue() {
    PriorityQueue<Integer> queue = reporterQueue();
    String json = gson.toJson(queue);
    assertThat(json).isEqualTo("[1,2,3,4,5,9]");

    assertThat(queue).hasSize(6);
    List<Integer> polled = new ArrayList<>();
    while (!queue.isEmpty()) {
      polled.add(queue.poll());
    }
    assertThat(polled).containsExactly(1, 2, 3, 4, 5, 9).inOrder();
  }

  @Test
  public void testSerializeComparator() {
    PriorityQueue<Integer> queue =
        queueOf(new PriorityQueue<>(Comparator.reverseOrder()), Arrays.asList(4, 2, 9, 1, 3, 5));
    assertThat(gson.toJson(queue)).isEqualTo("[9,5,4,3,2,1]");
  }

  static class Holder {
    PriorityQueue<Integer> queue = reporterQueue();
  }

  @Test
  public void testSerializeField() {
    assertThat(gson.toJson(new Holder())).isEqualTo("{\"queue\":[1,2,3,4,5,9]}");
  }

  @Test
  public void testSerializeParameterizedType() {
    PriorityQueue<String> queue = queueOf(new PriorityQueue<>(), Arrays.asList("c", "a", "b"));
    assertThat(gson.toJson(queue, new TypeToken<PriorityQueue<String>>() {}.getType()))
        .isEqualTo("[\"a\",\"b\",\"c\"]");
  }

  @Test
  public void testSerializeEmpty() {
    assertThat(gson.toJson(new PriorityQueue<Integer>())).isEqualTo("[]");
  }

  @Test
  public void testSerializeNull() {
    assertThat(gson.getAdapter(new TypeToken<PriorityQueue<Integer>>() {}).toJson(null))
        .isEqualTo("null");
  }

  @Test
  public void testDeserialize() {
    PriorityQueue<Integer> queue =
        gson.fromJson("[22,10,20]", new TypeToken<PriorityQueue<Integer>>() {});
    assertThat(queue.poll()).isEqualTo(10);
    assertThat(queue.poll()).isEqualTo(20);
    assertThat(queue.poll()).isEqualTo(22);
    assertThat(queue).isEmpty();
  }

  @Test
  public void testDeserializeWithInstanceCreator() {
    Gson customGson =
        new GsonBuilder()
            .registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory())
            .registerTypeAdapter(
                new TypeToken<PriorityQueue<Integer>>() {}.getType(),
                (InstanceCreator<PriorityQueue<Integer>>)
                    t -> new PriorityQueue<>(Comparator.reverseOrder()))
            .create();

    PriorityQueue<Integer> queue =
        customGson.fromJson("[1,3,2]", new TypeToken<PriorityQueue<Integer>>() {});
    assertThat(queue.comparator()).isNotNull();
    assertThat(customGson.toJson(queue, new TypeToken<PriorityQueue<Integer>>() {}.getType()))
        .isEqualTo("[3,2,1]");
  }

  @Test
  public void testOtherTypesUnaffected() {
    assertThat(gson.toJson(new ArrayList<>(Arrays.asList(3, 1, 2)))).isEqualTo("[3,1,2]");
  }
}
