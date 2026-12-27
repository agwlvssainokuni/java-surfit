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

import cherry.surfit.geometry.Point3;

/**
 * 制御点の配列の補助。
 */
final class ControlNets {

    private ControlNets() {
    }

    /** 長方形の配列であることと、全ての座標が有限であることを確かめて、複製を作る。 */
    static Point3[][] copy(Point3[][] net) {
        if (net.length == 0 || net[0].length == 0) {
            throw new IllegalArgumentException("制御点がありません");
        }
        Point3[][] copy = new Point3[net.length][];
        for (int i = 0; i < net.length; i++) {
            if (net[i].length != net[0].length) {
                throw new IllegalArgumentException("制御点の数が行によって異なります");
            }
            copy[i] = net[i].clone();
            for (Point3 point : copy[i]) {
                if (!point.isFinite()) {
                    throw new IllegalArgumentException("制御点の座標が有限の値ではありません: " + point);
                }
            }
        }
        return copy;
    }

    /** 行と列を入れ替える。 */
    static Point3[][] transpose(Point3[][] net) {
        Point3[][] transposed = new Point3[net[0].length][net.length];
        for (int i = 0; i < net.length; i++) {
            for (int j = 0; j < net[0].length; j++) {
                transposed[j][i] = net[i][j];
            }
        }
        return transposed;
    }
}
