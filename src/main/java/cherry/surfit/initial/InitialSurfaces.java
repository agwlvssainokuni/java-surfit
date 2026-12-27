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

package cherry.surfit.initial;

import cherry.surfit.geometry.Point3;
import cherry.surfit.solver.ControlPointSolver;
import cherry.surfit.solver.Side;
import cherry.surfit.surface.Axis;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;
import cherry.surfit.surface.SurfaceParameter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 初期曲面を作る。
 * <p>
 * どの曲面でも、u と v はそれぞれの方向の定義域を {@code [0, 1]} に直した値に対応させる。
 */
public final class InitialSurfaces {

    /** 近似に使う点の、1つの区間あたりの数を、次数に対してどれだけ多くするか。 */
    private static final int EXTRA_SAMPLES = 5;

    private InitialSurfaces() {
    }

    /**
     * 関数で与えた曲面。
     */
    @FunctionalInterface
    public interface ParametricFunction {

        /**
         * 曲面上の点を求める。
         *
         * @param u u方向の値。{@code [0, 1]}。
         * @param v v方向の値。{@code [0, 1]}。
         */
        Point3 apply(double u, double v);
    }

    /**
     * 平行四辺形の平面を作る。
     *
     * @param layout パッチの並び。両方向とも開いていること。
     * @param origin 頂点の1つ。
     * @param edgeU  頂点から u方向に延びる辺。
     * @param edgeV  頂点から v方向に延びる辺。
     */
    public static BezierSurface plane(SurfaceLayout layout, Point3 origin, Point3 edgeU, Point3 edgeV) {
        if (layout.u().isClosed() || layout.v().isClosed()) {
            throw new IllegalArgumentException("平面を作るには、両方向とも開いている必要があります");
        }
        return approximate(layout, (u, v) -> origin.plus(edgeU.times(u)).plus(edgeV.times(v)));
    }

    /**
     * 円筒を作る。u が周方向、v が軸方向になる。
     *
     * @param layout パッチの並び。u方向が閉じ、v方向が開いていること。
     * @param bottom 始端の円の中心。
     * @param top    終端の円の中心。
     * @param radius 半径。
     */
    public static BezierSurface cylinder(SurfaceLayout layout, Point3 bottom, Point3 top, double radius) {
        requireCylindrical(layout);
        if (!(radius > 0.0)) {
            throw new IllegalArgumentException("半径は正でなければなりません: " + radius);
        }
        Point3 axis = top.minus(bottom);
        double height = axis.norm();
        if (!(height > 0.0)) {
            throw new IllegalArgumentException("始端と終端の円の中心が同じ位置にあります: " + bottom);
        }
        Point3 direction = axis.times(1.0 / height);
        Point3 e1 = perpendicular(direction);
        Point3 e2 = direction.cross(e1);
        return approximate(layout, (u, v) -> {
            double angle = 2.0 * Math.PI * u;
            return bottom.plus(axis.times(v))
                    .plus(e1.times(radius * Math.cos(angle)))
                    .plus(e2.times(radius * Math.sin(angle)));
        });
    }

    /**
     * 両端を極に閉じた円筒を作る。円筒の始端と終端の境界曲線を、それぞれの円の中心の1点に縮める。球のように閉じた形の初期曲面に使う。
     * <p>
     * 極の位置を保って当てはめるには、{@link Side#V_START} と {@link Side#V_END} を固定する。
     *
     * @param layout パッチの並び。u方向が閉じ、v方向が開いていること。
     * @param bottom 始端の極。
     * @param top    終端の極。
     * @param radius 半径。
     */
    public static BezierSurface capsule(SurfaceLayout layout, Point3 bottom, Point3 top, double radius) {
        BezierSurface cylinder = cylinder(layout, bottom, top, radius);
        int sizeU = layout.u().controlPoints();
        int sizeV = layout.v().controlPoints();
        Point3[][] controlPoints = new Point3[sizeU][sizeV];
        for (int p = 0; p < sizeU; p++) {
            for (int q = 0; q < sizeV; q++) {
                controlPoints[p][q] = cylinder.controlPoint(p, q);
            }
            controlPoints[p][0] = bottom;
            controlPoints[p][sizeV - 1] = top;
        }
        return new BezierSurface(layout, controlPoints);
    }

    /**
     * 関数で与えた曲面を、指定した並びのパッチで近似する。
     *
     * @param layout   パッチの並び。
     * @param function 曲面。閉じた方向では、0 と 1 で同じ点になること。
     */
    public static BezierSurface approximate(SurfaceLayout layout, ParametricFunction function) {
        double[] gridU = samples(layout.u());
        double[] gridV = samples(layout.v());
        List<Point3> points = new ArrayList<>(gridU.length * gridV.length);
        List<SurfaceParameter> parameters = new ArrayList<>(gridU.length * gridV.length);
        for (double u : gridU) {
            for (double v : gridV) {
                points.add(function.apply(u / layout.u().length(), v / layout.v().length()));
                parameters.add(new SurfaceParameter(u, v));
            }
        }
        Point3[][] zeros = new Point3[layout.u().controlPoints()][layout.v().controlPoints()];
        for (Point3[] row : zeros) {
            Arrays.fill(row, Point3.ORIGIN);
        }
        return new ControlPointSolver().solve(new BezierSurface(layout, zeros), points, parameters);
    }

    private static double[] samples(Axis axis) {
        int count = axis.degree() + EXTRA_SAMPLES;
        double[] samples = new double[axis.segments() * count];
        for (int k = 0; k < axis.segments(); k++) {
            for (int i = 0; i < count; i++) {
                samples[k * count + i] = axis.start(k) + axis.width(k) * i / (count - 1);
            }
        }
        return samples;
    }

    private static void requireCylindrical(SurfaceLayout layout) {
        if (!layout.u().isClosed() || layout.v().isClosed()) {
            throw new IllegalArgumentException("円筒を作るには、u方向が閉じ、v方向が開いている必要があります");
        }
    }

    /** 単位ベクトルに直交する単位ベクトルを1つ選ぶ。z軸に対しては x軸を選ぶ。 */
    private static Point3 perpendicular(Point3 direction) {
        Point3 reference = Math.abs(direction.x()) < 0.9 ? new Point3(1.0, 0.0, 0.0) : new Point3(0.0, 1.0, 0.0);
        Point3 projected = reference.minus(direction.times(reference.dot(direction)));
        return projected.times(1.0 / projected.norm());
    }
}
