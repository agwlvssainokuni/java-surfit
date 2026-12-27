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

package cherry.surfit.parameterization;

import cherry.surfit.geometry.DataPoints;
import cherry.surfit.geometry.Point3;
import cherry.surfit.surface.Axis;
import cherry.surfit.surface.Basis;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceParameter;

import java.util.ArrayList;
import java.util.List;

/**
 * データ点に、曲面上で最も近い点のパラメータ値を割り当てる。
 * <p>
 * 曲面上の点とデータ点を結ぶベクトルが曲面の接平面に直交するという、u と v についての非線形連立方程式を Newton-Raphson 法で解く。
 *
 * <pre>
 * [b(u, v) - x] . db/du = 0
 * [b(u, v) - x] . db/dv = 0
 * </pre>
 *
 * 反復の途中でパラメータ値がパッチの外に出たときは、隣のパッチの上で計算を続ける。隣にパッチがなければ、端のパッチの多項式をそのまま延長して計算を続ける。
 * そのため、結果が定義域の外の値になることがある。
 * <p>
 * Newton-Raphson 法の1歩で距離が縮まらないとき（極小点以外に向かうときや、極のように接ベクトルが退化したとき）は、距離が縮まるまで歩幅を抑える。
 * したがって、結果の距離が初期値での距離より大きくなることはない。
 */
public final class Parameterizer {

    private static final int MAX_ITERATIONS = 50;

    private static final int MAX_DAMPING_TRIALS = 30;

    /** 区間の幅に対する1歩の大きさがこの値以下になれば、方程式が解けたとみなす。 */
    private static final double STEP_TOLERANCE = 1e-10;

    /** 初期パラメータ化で、1つの区間を調べる点の数。 */
    private static final int SAMPLES_PER_SEGMENT = 8;

    /**
     * 初期パラメータ化を行う。曲面上に格子状に並べた点から最も近いものを選び、それを初期値として再パラメータ化と同じ計算を行う。
     *
     * @param surface 初期曲面。
     * @param points  データ点。
     * @return 各データ点に対応するパラメータ値。
     */
    public List<SurfaceParameter> initialize(BezierSurface surface, List<Point3> points) {
        double[] gridU = grid(surface.layout().u());
        double[] gridV = grid(surface.layout().v());
        Point3[][] samples = new Point3[gridU.length][gridV.length];
        for (int i = 0; i < gridU.length; i++) {
            for (int j = 0; j < gridV.length; j++) {
                samples[i][j] = surface.evaluate(new SurfaceParameter(gridU[i], gridV[j]));
            }
        }
        List<SurfaceParameter> parameters = new ArrayList<>(points.size());
        for (Point3 point : DataPoints.copyOf(points)) {
            double nearest = Double.POSITIVE_INFINITY;
            SurfaceParameter start = new SurfaceParameter(gridU[0], gridV[0]);
            for (int i = 0; i < gridU.length; i++) {
                for (int j = 0; j < gridV.length; j++) {
                    double distance = samples[i][j].distanceSquared(point);
                    if (distance < nearest) {
                        nearest = distance;
                        start = new SurfaceParameter(gridU[i], gridV[j]);
                    }
                }
            }
            parameters.add(project(surface, point, start));
        }
        return List.copyOf(parameters);
    }

    /**
     * 再パラメータ化を行う。今のパラメータ値を初期値として、最も近い点のパラメータ値を求め直す。
     *
     * @param surface    曲面。
     * @param points     データ点。
     * @param parameters 各データ点に対応する今のパラメータ値。
     * @return 各データ点に対応する新しいパラメータ値。
     */
    public List<SurfaceParameter> reparameterize(
            BezierSurface surface, List<Point3> points, List<SurfaceParameter> parameters) {
        if (points.size() != parameters.size()) {
            throw new IllegalArgumentException("データ点とパラメータ値の数が合いません: "
                    + points.size() + ", " + parameters.size());
        }
        List<SurfaceParameter> updated = new ArrayList<>(points.size());
        for (int r = 0; r < points.size(); r++) {
            updated.add(project(surface, points.get(r), parameters.get(r)));
        }
        return List.copyOf(updated);
    }

    /** 各区間の中に等間隔に並べた点のパラメータ値を求める。 */
    private static double[] grid(Axis axis) {
        double[] grid = new double[axis.segments() * SAMPLES_PER_SEGMENT];
        for (int k = 0; k < axis.segments(); k++) {
            for (int i = 0; i < SAMPLES_PER_SEGMENT; i++) {
                grid[k * SAMPLES_PER_SEGMENT + i] =
                        axis.start(k) + axis.width(k) * (i + 0.5) / SAMPLES_PER_SEGMENT;
            }
        }
        return grid;
    }

    private static SurfaceParameter project(BezierSurface surface, Point3 point, SurfaceParameter start) {
        Axis axisU = surface.layout().u();
        Axis axisV = surface.layout().v();
        double u = axisU.normalize(start.u());
        double v = axisV.normalize(start.v());

        for (int iteration = 0; iteration < MAX_ITERATIONS; iteration++) {
            Basis basisU = axisU.basis(u, 2);
            Basis basisV = axisV.basis(v, 2);
            Point3 difference = surface.derivative(basisU, 0, basisV, 0).minus(point);
            Point3 bu = surface.derivative(basisU, 1, basisV, 0);
            Point3 bv = surface.derivative(basisU, 0, basisV, 1);
            double distance = difference.dot(difference);

            double gu = difference.dot(bu);
            double gv = difference.dot(bv);
            double huu = bu.dot(bu) + difference.dot(surface.derivative(basisU, 2, basisV, 0));
            double huv = bu.dot(bv) + difference.dot(surface.derivative(basisU, 1, basisV, 1));
            double hvv = bv.dot(bv) + difference.dot(surface.derivative(basisU, 0, basisV, 2));
            double scale = Math.max(bu.dot(bu), bv.dot(bv));
            if (scale == 0.0) {
                break;
            }
            double widthU = axisU.width(axisU.segmentAt(u));
            double widthV = axisV.width(axisV.segmentAt(v));

            boolean moved = false;
            double damping = 0.0;
            for (int trial = 0; trial < MAX_DAMPING_TRIALS; trial++) {
                double a = huu + damping;
                double d = hvv + damping;
                double determinant = a * d - huv * huv;
                if (a > 0.0 && d > 0.0 && determinant > 1e-14 * a * d) {
                    double du = -(d * gu - huv * gv) / determinant;
                    double dv = -(a * gv - huv * gu) / determinant;
                    double size = Math.max(Math.abs(du) / widthU, Math.abs(dv) / widthV);
                    if (size <= STEP_TOLERANCE) {
                        break;
                    }
                    // 1歩で進むのは区間1つ分までとする
                    double factor = Math.min(1.0, 1.0 / size);
                    double nextU = axisU.normalize(u + factor * du);
                    double nextV = axisV.normalize(v + factor * dv);
                    double nextDistance = surface.evaluate(new SurfaceParameter(nextU, nextV)).distanceSquared(point);
                    if (nextDistance < distance) {
                        u = nextU;
                        v = nextV;
                        moved = true;
                        break;
                    }
                }
                damping = damping == 0.0 ? 1e-3 * scale : 10.0 * damping;
            }
            if (!moved) {
                break;
            }
        }
        return new SurfaceParameter(u, v);
    }
}
