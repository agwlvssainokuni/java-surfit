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

package cherry.surfit;

import cherry.surfit.geometry.Point3;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceParameter;

import java.util.List;

/**
 * データ点と曲面の隔たり。
 *
 * @param meanSquared 平均二乗誤差。二乗距離の平均。
 * @param maxSquared  最大二乗誤差。二乗距離の最大値。
 */
public record FittingError(double meanSquared, double maxSquared) {

    /**
     * 誤差を計算する。
     *
     * @param surface    曲面。
     * @param points     データ点。
     * @param parameters 各データ点に対応するパラメータ値。
     */
    public static FittingError of(BezierSurface surface, List<Point3> points, List<SurfaceParameter> parameters) {
        double sum = 0.0;
        double max = 0.0;
        for (int r = 0; r < points.size(); r++) {
            double distance = surface.evaluate(parameters.get(r)).distanceSquared(points.get(r));
            sum += distance;
            max = Math.max(max, distance);
        }
        return new FittingError(sum / points.size(), max);
    }
}
