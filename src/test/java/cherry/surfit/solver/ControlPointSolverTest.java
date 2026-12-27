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

import cherry.surfit.FittingError;
import cherry.surfit.geometry.Point3;
import cherry.surfit.surface.Axis;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;
import cherry.surfit.surface.SurfaceParameter;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static cherry.surfit.Fixtures.assertClose;
import static cherry.surfit.Fixtures.randomSurface;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class ControlPointSolverTest {

    private static final double THRESHOLD = ControlPointSolver.DEFAULT_SINGULAR_VALUE_THRESHOLD;

    @Test
    void 曲面の上の点から元の制御点を復元する() {
        for (SurfaceLayout layout : List.of(
                SurfaceLayout.bicubic(1, 1),
                SurfaceLayout.bicubic(2, 2),
                SurfaceLayout.bicubic(3, 2),
                SurfaceLayout.bicubicCylinder(4, 3),
                new SurfaceLayout(Axis.openWithWidths(3, 1.0, 0.4), Axis.open(2, 2)))) {
            BezierSurface expected = randomSurface(layout, 1);
            List<SurfaceParameter> parameters = randomParameters(layout, 5 * layout.controlPoints());
            List<Point3> points = parameters.stream().map(expected::evaluate).toList();

            BezierSurface actual = new ControlPointSolver().solve(randomSurface(layout, 2), points, parameters);

            for (int p = 0; p < layout.u().controlPoints(); p++) {
                for (int q = 0; q < layout.v().controlPoints(); q++) {
                    assertClose(actual.controlPoint(p, q), expected.controlPoint(p, q), 1e-9);
                }
            }
        }
    }

    @Test
    void 二乗距離の和が最小になる() {
        SurfaceLayout layout = SurfaceLayout.bicubic(2, 1);
        List<SurfaceParameter> parameters = randomParameters(layout, 100);
        SplittableRandom random = new SplittableRandom(4);
        List<Point3> points = parameters.stream()
                .map(p -> new Point3(p.u(), p.v(), random.nextDouble())).toList();

        BezierSurface best = new ControlPointSolver().solve(randomSurface(layout, 3), points, parameters);

        double minimum = FittingError.of(best, points, parameters).meanSquared();
        for (int p = 0; p < layout.u().controlPoints(); p++) {
            for (int q = 0; q < layout.v().controlPoints(); q++) {
                for (double delta : new double[] {-1e-3, 1e-3}) {
                    BezierSurface moved = move(best, p, q, new Point3(0.0, 0.0, delta));
                    assertThat(FittingError.of(moved, points, parameters).meanSquared()).isGreaterThan(minimum);
                }
            }
        }
    }

    @Test
    void 固定した制御点を動かさずに残りを求める() {
        SurfaceLayout layout = SurfaceLayout.bicubic(2, 2);
        BezierSurface expected = randomSurface(layout, 1);
        List<SurfaceParameter> parameters = randomParameters(layout, 200);
        List<Point3> points = parameters.stream().map(expected::evaluate).toList();
        // 固定する位置だけ正しい値を持つ曲面から始めると、残りも正しい値になる
        BezierSurface start = randomSurface(layout, 2);
        for (int i = 0; i < 6; i++) {
            start = replace(start, expected, i, 0);
            start = replace(start, expected, 5, i);
        }
        start = replace(start, expected, 2, 3);
        FixedControlPoints fixed = FixedControlPoints.sides(Side.V_START, Side.U_END).with(2, 3);

        BezierSurface actual = new ControlPointSolver(fixed, THRESHOLD).solve(start, points, parameters);

        for (int p = 0; p < 6; p++) {
            for (int q = 0; q < 6; q++) {
                if (q == 0 || p == 5 || p == 2 && q == 3) {
                    assertThat(actual.controlPoint(p, q)).isEqualTo(start.controlPoint(p, q));
                }
                assertClose(actual.controlPoint(p, q), expected.controlPoint(p, q), 1e-9);
            }
        }
    }

    @Test
    void データ点が不足した部分は元の曲面のまま残る() {
        SurfaceLayout layout = SurfaceLayout.bicubic(4, 1);
        BezierSurface start = randomSurface(layout, 6);
        List<SurfaceParameter> parameters = List.of(new SurfaceParameter(0.5, 0.5));
        Point3 point = new Point3(5.0, 5.0, 5.0);

        BezierSurface actual = new ControlPointSolver().solve(start, List.of(point), parameters);

        assertClose(actual.evaluate(parameters.getFirst()), point, 1e-12);
        // データ点のあるパッチの重みが及ばない制御点
        for (int p = 4; p < layout.u().controlPoints(); p++) {
            for (int q = 0; q < layout.v().controlPoints(); q++) {
                assertClose(actual.controlPoint(p, q), start.controlPoint(p, q), 1e-12);
            }
        }
    }

    @Test
    void 平行移動した点には平行移動した曲面が当てはまる() {
        SurfaceLayout layout = SurfaceLayout.bicubic(2, 2);
        Point3 shift = new Point3(100.0, -50.0, 30.0);
        List<SurfaceParameter> parameters = randomParameters(layout, 20);
        SplittableRandom random = new SplittableRandom(8);
        List<Point3> points = parameters.stream()
                .map(p -> new Point3(p.u(), p.v(), random.nextDouble())).toList();
        BezierSurface start = randomSurface(layout, 9);
        BezierSurface shiftedStart = start;
        for (int p = 0; p < 6; p++) {
            for (int q = 0; q < 6; q++) {
                shiftedStart = move(shiftedStart, p, q, shift);
            }
        }

        BezierSurface actual = new ControlPointSolver().solve(start, points, parameters);
        BezierSurface shifted = new ControlPointSolver().solve(
                shiftedStart, points.stream().map(shift::plus).toList(), parameters);

        for (int p = 0; p < 6; p++) {
            for (int q = 0; q < 6; q++) {
                assertClose(shifted.controlPoint(p, q), actual.controlPoint(p, q).plus(shift), 1e-7);
            }
        }
    }

    @Test
    void 誤った指定を拒否する() {
        BezierSurface open = randomSurface(SurfaceLayout.bicubic(1, 1), 1);
        BezierSurface closed = randomSurface(SurfaceLayout.bicubicCylinder(3, 1), 1);
        List<Point3> points = List.of(Point3.ORIGIN);
        List<SurfaceParameter> parameters = List.of(new SurfaceParameter(0.5, 0.5));

        assertThatIllegalArgumentException().as("数の不一致")
                .isThrownBy(() -> new ControlPointSolver().solve(open, points, List.of()));
        assertThatIllegalArgumentException().as("有限でない座標").isThrownBy(() -> new ControlPointSolver()
                .solve(open, List.of(new Point3(Double.NaN, 0, 0)), parameters));
        assertThatIllegalArgumentException().as("閉じた方向の辺")
                .isThrownBy(() -> new ControlPointSolver(FixedControlPoints.allSides(), THRESHOLD)
                        .solve(closed, points, parameters));
        assertThatIllegalArgumentException().as("範囲外の番号")
                .isThrownBy(() -> new ControlPointSolver(FixedControlPoints.none().with(4, 0), THRESHOLD)
                        .solve(open, points, parameters));
        FixedControlPoints all = FixedControlPoints.allSides().with(1, 1).with(1, 2).with(2, 1).with(2, 2);
        assertThatIllegalArgumentException().as("全て固定")
                .isThrownBy(() -> new ControlPointSolver(all, THRESHOLD).solve(open, points, parameters));
    }

    private static List<SurfaceParameter> randomParameters(SurfaceLayout layout, int count) {
        SplittableRandom random = new SplittableRandom(100);
        List<SurfaceParameter> parameters = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            parameters.add(new SurfaceParameter(
                    random.nextDouble(layout.u().length()), random.nextDouble(layout.v().length())));
        }
        return parameters;
    }

    private static BezierSurface replace(BezierSurface surface, BezierSurface source, int p, int q) {
        return move(surface, p, q, source.controlPoint(p, q).minus(surface.controlPoint(p, q)));
    }

    private static BezierSurface move(BezierSurface surface, int p, int q, Point3 displacement) {
        SurfaceLayout layout = surface.layout();
        Point3[][] controlPoints = new Point3[layout.u().controlPoints()][layout.v().controlPoints()];
        for (int i = 0; i < controlPoints.length; i++) {
            for (int j = 0; j < controlPoints[i].length; j++) {
                controlPoints[i][j] = surface.controlPoint(i, j);
            }
        }
        controlPoints[p][q] = controlPoints[p][q].plus(displacement);
        return new BezierSurface(layout, controlPoints);
    }
}
