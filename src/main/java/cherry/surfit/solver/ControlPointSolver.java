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

package cherry.surfit.solver;

import cherry.surfit.geometry.DataPoints;
import cherry.surfit.geometry.Point3;
import cherry.surfit.surface.Basis;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;
import cherry.surfit.surface.SurfaceParameter;

import java.util.ArrayList;
import java.util.List;

/**
 * パラメータ値の付いたデータ点に対して、二乗距離の和が最小になる制御点を線形最小二乗法で求める。
 * <p>
 * 重み関数の値を並べたデザイン行列を特異値分解して解く。連続条件は重み関数に織り込んであるので、何枚のパッチでも全ての制御点を同時に求める。
 * <p>
 * 未知数は、制御点そのものではなく、与えられた曲面の制御点からの変位とする。最小値を与える制御点が1通りに決まるときは、制御点を直接求めるのと同じ結果になる。
 * データ点が不足して1通りに決まらないときは、与えられた曲面に最も近いものを選ぶ。
 */
public final class ControlPointSolver {

    /** 特異値を 0 とみなす閾値の既定値。 */
    public static final double DEFAULT_SINGULAR_VALUE_THRESHOLD = 1e-10;

    private final FixedControlPoints fixed;

    private final double singularValueThreshold;

    /** 制御点を固定せず、既定の閾値で計算する。 */
    public ControlPointSolver() {
        this(FixedControlPoints.none(), DEFAULT_SINGULAR_VALUE_THRESHOLD);
    }

    /**
     * 計算の条件を指定する。
     *
     * @param fixed                  固定する制御点。
     * @param singularValueThreshold 最大の特異値に対する比がこの値以下の特異値を 0 とみなす。
     */
    public ControlPointSolver(FixedControlPoints fixed, double singularValueThreshold) {
        if (!(0.0 <= singularValueThreshold && singularValueThreshold < 1.0)) {
            throw new IllegalArgumentException("特異値の閾値は0以上1未満でなければなりません: " + singularValueThreshold);
        }
        this.fixed = fixed;
        this.singularValueThreshold = singularValueThreshold;
    }

    /**
     * 制御点を計算する。
     *
     * @param surface    もとになる曲面。パッチの並びと、固定する制御点の位置を与える。
     * @param points     データ点。
     * @param parameters 各データ点に対応するパラメータ値。
     * @return 制御点を求め直した曲面。
     */
    public BezierSurface solve(BezierSurface surface, List<Point3> points, List<SurfaceParameter> parameters) {
        List<Point3> data = DataPoints.copyOf(points);
        if (data.size() != parameters.size()) {
            throw new IllegalArgumentException("データ点とパラメータ値の数が合いません: "
                    + data.size() + ", " + parameters.size());
        }
        SurfaceLayout layout = surface.layout();
        fixed.validate(layout);

        int sizeU = layout.u().controlPoints();
        int sizeV = layout.v().controlPoints();
        int[][] columns = new int[sizeU][sizeV];
        int unknowns = 0;
        for (int p = 0; p < sizeU; p++) {
            for (int q = 0; q < sizeV; q++) {
                columns[p][q] = fixed.isFixed(layout, p, q) ? -1 : unknowns++;
            }
        }
        if (unknowns == 0) {
            throw new IllegalArgumentException("全ての制御点が固定されています");
        }

        double[][] design = new double[data.size()][unknowns];
        List<Point3> residuals = new ArrayList<>(data.size());
        for (int r = 0; r < data.size(); r++) {
            SurfaceParameter parameter = parameters.get(r);
            Basis basisU = layout.u().basis(parameter.u(), 0);
            Basis basisV = layout.v().basis(parameter.v(), 0);
            fillRow(design[r], basisU, basisV, columns);
            residuals.add(data.get(r).minus(surface.derivative(basisU, 0, basisV, 0)));
        }

        SingularValueDecomposition svd = new SingularValueDecomposition(design);
        double[] dx = svd.solve(residuals.stream().mapToDouble(Point3::x).toArray(), singularValueThreshold);
        double[] dy = svd.solve(residuals.stream().mapToDouble(Point3::y).toArray(), singularValueThreshold);
        double[] dz = svd.solve(residuals.stream().mapToDouble(Point3::z).toArray(), singularValueThreshold);

        Point3[][] controlPoints = new Point3[sizeU][sizeV];
        for (int p = 0; p < sizeU; p++) {
            for (int q = 0; q < sizeV; q++) {
                Point3 current = surface.controlPoint(p, q);
                int c = columns[p][q];
                controlPoints[p][q] = c < 0 ? current : current.plus(new Point3(dx[c], dy[c], dz[c]));
            }
        }
        return new BezierSurface(layout, controlPoints);
    }

    private static void fillRow(double[] row, Basis basisU, Basis basisV, int[][] columns) {
        for (int s = 0; s < basisU.size(); s++) {
            for (int t = 0; t < basisV.size(); t++) {
                int column = columns[basisU.index(s)][basisV.index(t)];
                if (column >= 0) {
                    row[column] += basisU.weight(0, s) * basisV.weight(0, t);
                }
            }
        }
    }
}
