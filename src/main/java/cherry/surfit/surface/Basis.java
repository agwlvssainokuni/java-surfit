/*
 * Copyright 2026 agwlvssainokuni
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package cherry.surfit.surface;

/**
 * あるパラメータ値での、独立な制御点に対する重み（基底関数とその導関数の値）。重みが 0 にならない制御点だけを並べる。
 * <p>
 * 閉じた方向の区間が少ないときは、同じ制御点が重複して並ぶことがある。その制御点の重みは合計で考える。
 */
public final class Basis {

    private final int[] indices;

    private final double[][] weights;

    /**
     * @param indices 独立な制御点の番号。
     * @param weights 重み。{@code [微分の階数][indices の位置]}。
     */
    Basis(int[] indices, double[][] weights) {
        this.indices = indices;
        this.weights = weights;
    }

    /** 並んでいる制御点の数。 */
    public int size() {
        return indices.length;
    }

    /** 独立な制御点の番号。 */
    public int index(int position) {
        return indices[position];
    }

    /**
     * 重み。
     *
     * @param order    微分の階数。
     * @param position 並びの中の位置。
     */
    public double weight(int order, int position) {
        return weights[order][position];
    }
}
