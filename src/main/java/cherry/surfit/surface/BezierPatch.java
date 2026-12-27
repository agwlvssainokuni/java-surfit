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
 * 1枚のテンソル積 Bézier 曲面。
 */
public final class BezierPatch {

    private final Point3[][] net;

    /**
     * 制御点から曲面を作る。
     *
     * @param net 制御点。{@code net[i][j]} が、u方向に i 番目、v方向に j 番目の制御点。
     */
    public BezierPatch(Point3[][] net) {
        this.net = ControlNets.copy(net);
    }

    /** u方向の次数。 */
    public int degreeU() {
        return net.length - 1;
    }

    /** v方向の次数。 */
    public int degreeV() {
        return net[0].length - 1;
    }

    /** 制御点。 */
    public Point3 controlPoint(int i, int j) {
        return net[i][j];
    }

    /**
     * 曲面上の点を de Casteljau のアルゴリズムで求める。
     *
     * @param u u方向のパラメータ値。
     * @param v v方向のパラメータ値。
     */
    public Point3 evaluate(double u, double v) {
        Point3[] curve = new Point3[net.length];
        for (int i = 0; i < net.length; i++) {
            curve[i] = DeCasteljau.evaluate(net[i], v);
        }
        return DeCasteljau.evaluate(curve, u);
    }
}
