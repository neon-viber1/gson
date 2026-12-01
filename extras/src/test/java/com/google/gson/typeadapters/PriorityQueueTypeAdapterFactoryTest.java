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

import static com.google.common.truth.Truth.assertThat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.lang.reflect.Type;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;
import org.junit.Test;

public class PriorityQueueTypeAdapterFactoryTest {
  private final Gson gson =
      new GsonBuilder().registerTypeAdapterFactory(new PriorityQueueTypeAdapterFactory()).create();

  private static PriorityQueue<Integer> fill(PriorityQueue<Integer> queue) {
    for (int i : new int[] {4, 2, 9, 1, 3, 5}) {
      queue.offer(i);
    }
    return queue;
  }

  @Test
  public void testSerializeRawClass() {
    PriorityQueue<Integer> queue = fill(new PriorityQueue<>());
    Object[] before = queue.toArray();

    assertThat(gson.toJson(queue)).isEqualTo("[1,2,3,4,5,9]");

    // Queue must not have been modified
    assertThat(queue.size()).isEqualTo(6);
    assertThat(queue.peek()).isEqualTo(1);
    assertThat(queue.toArray()).isEqualTo(before);
  }

  @Test
  public void testSerializeWithType() {
    Type type = new TypeToken<PriorityQueue<Integer>>() {}.getType();
    assertThat(gson.toJson(fill(new PriorityQueue<>()), type)).isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testSerializeWithComparator() {
    PriorityQueue<Integer> queue = fill(new PriorityQueue<>(Collections.reverseOrder()));
    assertThat(gson.toJson(queue)).isEqualTo("[9,5,4,3,2,1]");
  }

  private static class Holder {
    PriorityQueue<String> queue = new PriorityQueue<>(Arrays.asList("c", "a", "b"));
  }

  @Test
  public void testSerializeField() {
    assertThat(gson.toJson(new Holder())).isEqualTo("{\"queue\":[\"a\",\"b\",\"c\"]}");
  }

  @Test
  public void testSerializeEmpty() {
    assertThat(gson.toJson(new PriorityQueue<Integer>())).isEqualTo("[]");
  }

  @Test
  public void testSerializeNull() {
    Type type = new TypeToken<PriorityQueue<Integer>>() {}.getType();
    assertThat(gson.toJson(null, type)).isEqualTo("null");
  }

  @Test
  public void testDeserialize() {
    Type type = new TypeToken<PriorityQueue<Integer>>() {}.getType();
    PriorityQueue<Integer> queue = gson.fromJson("[22, 10, 20]", type);
    assertThat(queue).hasSize(3);
    assertThat(gson.toJson(queue, type)).isEqualTo("[10,20,22]");
    assertThat(queue.poll()).isEqualTo(10);
    assertThat(queue.poll()).isEqualTo(20);
    assertThat(queue.poll()).isEqualTo(22);
  }

  @Test
  public void testSerializeWildcard() {
    Type type = new TypeToken<PriorityQueue<? extends Number>>() {}.getType();
    assertThat(gson.toJson(fill(new PriorityQueue<>()), type)).isEqualTo("[1,2,3,4,5,9]");
  }

  @Test
  public void testOtherTypesUnaffected() {
    Type type = new TypeToken<List<Integer>>() {}.getType();
    assertThat(gson.toJson(Arrays.asList(3, 1, 2), type)).isEqualTo("[3,1,2]");
  }
}
