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
 * de Casteljau のアルゴリズム。Bézier 曲線を線形補間の繰り返しで計算する。
 */
final class DeCasteljau {

    private DeCasteljau() {
    }

    /** 曲線上の点を求める。 */
    static Point3 evaluate(Point3[] polygon, double t) {
        Point3[] b = polygon.clone();
        for (int r = 1; r < b.length; r++) {
            for (int i = 0; i < b.length - r; i++) {
                b[i] = b[i].lerp(b[i + 1], t);
            }
        }
        return b[0];
    }

    /**
     * 曲線を2つに細分割する。
     *
     * @param polygon 制御多角形。
     * @param t       分割位置。
     * @return 前半の制御多角形と、後半の制御多角形。
     */
    static Point3[][] subdivide(Point3[] polygon, double t) {
        int degree = polygon.length - 1;
        Point3[] b = polygon.clone();
        Point3[] former = new Point3[degree + 1];
        Point3[] latter = new Point3[degree + 1];
        former[0] = b[0];
        latter[degree] = b[degree];
        for (int r = 1; r <= degree; r++) {
            for (int i = 0; i <= degree - r; i++) {
                b[i] = b[i].lerp(b[i + 1], t);
            }
            former[r] = b[0];
            latter[degree - r] = b[degree - r];
        }
        return new Point3[][] {former, latter};
    }
}
