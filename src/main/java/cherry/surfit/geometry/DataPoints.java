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

package cherry.surfit.geometry;

import java.util.List;

/**
 * データ点の検査。
 */
public final class DataPoints {

    private DataPoints() {
    }

    /**
     * データ点が1つ以上あり、全ての座標が有限であることを確かめて、変更できない複製を作る。
     *
     * @param points データ点。
     */
    public static List<Point3> copyOf(List<Point3> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("データ点がありません");
        }
        for (Point3 point : points) {
            if (!point.isFinite()) {
                throw new IllegalArgumentException("データ点の座標が有限の値ではありません: " + point);
            }
        }
        return List.copyOf(points);
    }
}
