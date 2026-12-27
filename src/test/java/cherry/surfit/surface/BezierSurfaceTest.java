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

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static cherry.surfit.Fixtures.assertClose;
import static cherry.surfit.Fixtures.randomSurface;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class BezierSurfaceTest {

    private static final List<SurfaceLayout> LAYOUTS = List.of(
            SurfaceLayout.bicubic(1, 1),
            SurfaceLayout.bicubic(3, 2),
            SurfaceLayout.bicubicCylinder(4, 2),
            new SurfaceLayout(Axis.closed(3, 3), Axis.closed(3, 2)),
            new SurfaceLayout(Axis.open(2, 2), Axis.openWithWidths(4, 1.0, 0.3, 2.0)));

    @Test
    void 一枚の曲面の重みはBernstein多項式の積になる() {
        double u = 0.3;
        double v = 0.6;
        double[] bu = Bernstein.values(3, u);
        double[] bv = Bernstein.values(3, v);
        for (int i = 0; i <= 3; i++) {
            for (int j = 0; j <= 3; j++) {
                assertThat(weight(SurfaceLayout.bicubic(1, 1), i, j, u, v)).isCloseTo(bu[i] * bv[j], within(1e-15));
            }
        }
    }

    @Test
    void 二枚の曲面の重みは連続条件を代入した式と一致する() {
        // v方向に A, B と並ぶ。alpha : beta = w_B : w_A
        double alpha = 0.4;
        double beta = 0.6;
        SurfaceLayout layout = new SurfaceLayout(Axis.open(3, 1), Axis.openWithWidths(3, beta, alpha));
        double u = 0.35;
        double v = 0.8;
        double[] bu = Bernstein.values(3, u);
        double[] bv = Bernstein.values(3, v);
        double inA = v * beta;
        for (int i = 0; i <= 3; i++) {
            assertThat(weight(layout, i, 0, u, inA)).isCloseTo(bu[i] * bv[0], within(1e-15));
            assertThat(weight(layout, i, 1, u, inA)).isCloseTo(bu[i] * bv[1], within(1e-15));
            assertThat(weight(layout, i, 2, u, inA)).isCloseTo(bu[i] * (bv[2] + alpha * bv[3]), within(1e-15));
            assertThat(weight(layout, i, 3, u, inA)).isCloseTo(bu[i] * beta * bv[3], within(1e-15));
            assertThat(weight(layout, i, 4, u, inA)).isZero();
            assertThat(weight(layout, i, 5, u, inA)).isZero();
        }
    }

    @Test
    void 四枚の曲面の重みは連続条件を代入した式と一致する() {
        // u方向の番号 0〜2 が A, B、3〜5 が C, D。v方向の番号 0〜2 が A, C、3〜5 が B, D
        SurfaceLayout layout = SurfaceLayout.bicubic(2, 2);
        double u = 0.7;
        double v = 0.45;
        double[] bu = Bernstein.values(3, u);
        double[] bv = Bernstein.values(3, v);
        double[][] expected = new double[6][6];
        for (int i = 0; i <= 1; i++) {
            for (int j = 0; j <= 1; j++) {
                expected[i][j] = bu[i] * bv[j];
            }
            expected[i][2] = bu[i] * bv[2] + bu[i] * bv[3] / 2;
            expected[i][3] = bu[i] * bv[3] / 2;
            expected[2][i] = bu[2] * bv[i] + bu[3] * bv[i] / 2;
            expected[3][i] = bu[3] * bv[i] / 2;
        }
        expected[2][2] = bu[2] * bv[2] + bu[2] * bv[3] / 2 + bu[3] * bv[2] / 2 + bu[3] * bv[3] / 4;
        expected[2][3] = bu[2] * bv[3] / 2 + bu[3] * bv[3] / 4;
        expected[3][2] = bu[3] * bv[2] / 2 + bu[3] * bv[3] / 4;
        expected[3][3] = bu[3] * bv[3] / 4;
        for (int p = 0; p < 6; p++) {
            for (int q = 0; q < 6; q++) {
                assertThat(weight(layout, p, q, u, v)).as("%d, %d", p, q)
                        .isCloseTo(expected[p][q], within(1e-15));
            }
        }
    }

    @Test
    void 四枚の合流点の制御点は周りの4点の平均になる() {
        BezierSurface surface = randomSurface(SurfaceLayout.bicubic(2, 2), 5);
        Point3 average = surface.controlPoint(2, 2).plus(surface.controlPoint(2, 3))
                .plus(surface.controlPoint(3, 2)).plus(surface.controlPoint(3, 3)).times(0.25);
        assertClose(surface.patch(0, 0).controlPoint(3, 3), average, 1e-15);
        assertClose(surface.patch(0, 1).controlPoint(3, 0), average, 1e-15);
        assertClose(surface.patch(1, 0).controlPoint(0, 3), average, 1e-15);
        assertClose(surface.patch(1, 1).controlPoint(0, 0), average, 1e-15);
    }

    @Test
    void 取り出したパッチは元の曲面と一致する() {
        for (SurfaceLayout layout : LAYOUTS) {
            BezierSurface surface = randomSurface(layout, 7);
            for (int k = 0; k < layout.u().segments(); k++) {
                for (int l = 0; l < layout.v().segments(); l++) {
                    BezierPatch patch = surface.patch(k, l);
                    assertThat(patch.degreeU()).isEqualTo(layout.u().degree());
                    assertThat(patch.degreeV()).isEqualTo(layout.v().degree());
                    SurfaceParameter parameter = new SurfaceParameter(
                            layout.u().start(k) + 0.3 * layout.u().width(k),
                            layout.v().start(l) + 0.8 * layout.v().width(l));
                    assertClose(patch.evaluate(0.3, 0.8), surface.evaluate(parameter), 1e-13);
                }
            }
        }
    }

    @Test
    void 閉じた方向では始めと終わりが滑らかにつながる() {
        BezierSurface surface = randomSurface(SurfaceLayout.bicubicCylinder(3, 2), 11);
        double end = surface.layout().u().length();
        for (int order = 0; order <= 1; order++) {
            assertClose(
                    surface.derivative(new SurfaceParameter(end - 1e-10, 0.7), order, 0),
                    surface.derivative(new SurfaceParameter(1e-10, 0.7), order, 0), 1e-7);
        }
    }

    @Test
    void 分割しても形が変わらない() {
        for (SurfaceLayout layout : LAYOUTS) {
            BezierSurface surface = randomSurface(layout, 13);
            for (BezierSurface split : List.of(
                    surface.splitU(layout.u().segments() - 1, 0.3),
                    surface.splitV(0, 0.6),
                    surface.refine(2, 3))) {
                assertSameShape(split, surface);
            }
            BezierSurface refined = surface.refine(2, 3);
            assertThat(refined.layout().patches()).isEqualTo(6 * layout.patches());
        }
    }

    @Test
    void 等分すると区間の幅がそろう() {
        Axis axis = randomSurface(SurfaceLayout.bicubic(2, 1), 17).refine(3, 1).layout().u();
        assertThat(axis.segments()).isEqualTo(6);
        for (int k = 0; k < 6; k++) {
            assertThat(axis.width(k)).isCloseTo(1.0 / 3.0, within(1e-15));
        }
    }

    @Test
    void 制御点の数が合わなければ拒否する() {
        Point3[][] grid = new Point3[4][5];
        for (Point3[] row : grid) {
            Arrays.fill(row, Point3.ORIGIN);
        }
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new BezierSurface(SurfaceLayout.bicubic(1, 1), grid));
    }

    private static void assertSameShape(BezierSurface actual, BezierSurface expected) {
        for (int i = 0; i <= 10; i++) {
            for (int j = 0; j <= 10; j++) {
                SurfaceParameter parameter = new SurfaceParameter(
                        expected.layout().u().length() * i / 10, expected.layout().v().length() * j / 10);
                assertClose(actual.evaluate(parameter), expected.evaluate(parameter), 1e-12);
            }
        }
    }

    /** 独立な制御点 (p, q) に対する重みを、その点だけを 1 にした曲面から取り出す。 */
    private static double weight(SurfaceLayout layout, int p, int q, double u, double v) {
        Point3[][] unit = new Point3[layout.u().controlPoints()][layout.v().controlPoints()];
        for (Point3[] row : unit) {
            Arrays.fill(row, Point3.ORIGIN);
        }
        unit[p][q] = new Point3(1.0, 0.0, 0.0);
        return new BezierSurface(layout, unit).evaluate(new SurfaceParameter(u, v)).x();
    }
}
