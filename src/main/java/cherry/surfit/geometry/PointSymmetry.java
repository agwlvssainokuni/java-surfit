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

import java.util.ArrayList;
import java.util.List;

/**
 * 形状の対称性を利用してデータ点を増やす。
 * <p>
 * 測定誤差を含むデータ点では、曲面の縁などに歪みが出やすい。形状が対称だと分かっていれば、対称な位置に写した点を加えることで誤差の影響を抑えられる。
 */
public final class PointSymmetry {

    private PointSymmetry() {
    }

    /**
     * 軸のまわりに等間隔に回転した点を加える。
     *
     * @param points    データ点。
     * @param origin    回転軸の上の1点。
     * @param direction 回転軸の方向。
     * @param copies    回転した位置の数。もとの位置を含む。例えば 4 なら 90 度ずつ回転し、点の数は4倍になる。
     */
    public static List<Point3> rotate(List<Point3> points, Point3 origin, Point3 direction, int copies) {
        if (copies < 1) {
            throw new IllegalArgumentException("回転した位置の数は1以上でなければなりません: " + copies);
        }
        if (!(direction.norm() > 0.0)) {
            throw new IllegalArgumentException("回転軸の方向が零ベクトルです");
        }
        Point3 axis = direction.times(1.0 / direction.norm());
        List<Point3> rotated = new ArrayList<>(points.size() * copies);
        for (int copy = 0; copy < copies; copy++) {
            double angle = 2.0 * Math.PI * copy / copies;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            for (Point3 point : points) {
                Point3 p = point.minus(origin);
                rotated.add(origin
                        .plus(p.times(cos))
                        .plus(axis.cross(p).times(sin))
                        .plus(axis.times(axis.dot(p) * (1.0 - cos))));
            }
        }
        return List.copyOf(rotated);
    }
}
