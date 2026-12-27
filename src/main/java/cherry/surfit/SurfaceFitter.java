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

import cherry.surfit.geometry.DataPoints;
import cherry.surfit.geometry.Point3;
import cherry.surfit.parameterization.Parameterizer;
import cherry.surfit.solver.ControlPointSolver;
import cherry.surfit.solver.FixedControlPoints;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceParameter;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * 不規則に並んだ3次元のデータ点に、滑らかにつながった Bézier 曲面を当てはめる。
 * <ol>
 * <li>初期曲面を使って、各データ点にパラメータ値を割り当てる（初期パラメータ化）。</li>
 * <li>二乗距離の和が最小になる制御点を計算する。</li>
 * <li>得られた曲面を使って、各データ点のパラメータ値を求め直す（再パラメータ化）。</li>
 * <li>平均二乗誤差の変化が許容値より小さくなるまで、2と3を繰り返す。</li>
 * </ol>
 * 初期曲面は、パッチの並び（枚数・次数・位相）と、データ点どうしの大まかな位置関係を与える。データ点の性質を見て利用者が選ぶ。
 * 結果が十分でなければ、初期曲面を分割する（{@link BezierSurface#refine(int, int)}）か与え直して、もう一度当てはめる。
 */
public final class SurfaceFitter {

    private final double tolerance;

    private final int maxIterations;

    private final Parameterizer parameterizer = new Parameterizer();

    private final ControlPointSolver solver;

    private SurfaceFitter(Builder builder) {
        this.tolerance = builder.tolerance;
        this.maxIterations = builder.maxIterations;
        this.solver = new ControlPointSolver(builder.fixed, builder.singularValueThreshold);
    }

    /** 既定の条件で当てはめる。 */
    public static SurfaceFitter withDefaults() {
        return builder().build();
    }

    /** 条件を指定する。 */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * 曲面を当てはめる。
     *
     * @param points         データ点。並び順は問わない。
     * @param initialSurface 初期曲面。
     * @return 当てはめの結果。
     */
    public FittingResult fit(List<Point3> points, BezierSurface initialSurface) {
        return fit(points, initialSurface, step -> {
        });
    }

    /**
     * 曲面を当てはめる。途中経過を、初期パラメータ化を終えた時点と、反復のたびに通知する。
     *
     * @param points         データ点。並び順は問わない。
     * @param initialSurface 初期曲面。
     * @param listener       途中経過の通知先。
     * @return 当てはめの結果。
     */
    public FittingResult fit(List<Point3> points, BezierSurface initialSurface, Consumer<FittingStep> listener) {
        List<Point3> data = DataPoints.copyOf(points);
        BezierSurface surface = initialSurface;
        List<SurfaceParameter> parameters = parameterizer.initialize(surface, data);
        listener.accept(new FittingStep(0, surface, parameters, FittingError.of(surface, data, parameters)));
        List<FittingError> history = new ArrayList<>();
        boolean converged = false;
        while (!converged && history.size() < maxIterations) {
            surface = solver.solve(surface, data, parameters);
            parameters = parameterizer.reparameterize(surface, data, parameters);
            FittingError error = FittingError.of(surface, data, parameters);
            converged = !history.isEmpty()
                    && Math.abs(history.getLast().meanSquared() - error.meanSquared()) < tolerance;
            history.add(error);
            listener.accept(new FittingStep(history.size(), surface, parameters, error));
        }
        return new FittingResult(surface, parameters, history, converged);
    }

    /**
     * 当てはめの条件。
     */
    public static final class Builder {

        private double tolerance = 1e-5;

        private int maxIterations = 100;

        private FixedControlPoints fixed = FixedControlPoints.none();

        private double singularValueThreshold = ControlPointSolver.DEFAULT_SINGULAR_VALUE_THRESHOLD;

        private Builder() {
        }

        /**
         * 収束とみなす、平均二乗誤差の変化の許容値。既定値は {@code 1e-5}。
         * 二乗距離の絶対値なので、データ点の大きさに合わせて指定する。
         */
        public Builder tolerance(double tolerance) {
            if (!(tolerance > 0.0)) {
                throw new IllegalArgumentException("許容値は正でなければなりません: " + tolerance);
            }
            this.tolerance = tolerance;
            return this;
        }

        /** 反復回数の上限。既定値は 100。 */
        public Builder maxIterations(int maxIterations) {
            if (maxIterations < 1) {
                throw new IllegalArgumentException("反復回数の上限は1以上でなければなりません: " + maxIterations);
            }
            this.maxIterations = maxIterations;
            return this;
        }

        /** 初期曲面の位置から動かさない制御点。既定では固定しない。 */
        public Builder fixed(FixedControlPoints fixed) {
            this.fixed = fixed;
            return this;
        }

        /** 最大の特異値に対する比がこの値以下の特異値を 0 とみなす。 */
        public Builder singularValueThreshold(double singularValueThreshold) {
            this.singularValueThreshold = singularValueThreshold;
            return this;
        }

        /** 当てはめの処理を作る。 */
        public SurfaceFitter build() {
            return new SurfaceFitter(this);
        }
    }
}
