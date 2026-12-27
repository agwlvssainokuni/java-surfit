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
import cherry.surfit.geometry.PointSymmetry;
import cherry.surfit.parameterization.Parameterizer;
import cherry.surfit.samples.Experiments;
import cherry.surfit.samples.SampleShapes;
import cherry.surfit.solver.FixedControlPoints;
import cherry.surfit.solver.Side;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceParameter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class SurfaceFitterTest {

    private static final FixedControlPoints POLES = FixedControlPoints.sides(Side.V_START, Side.V_END);

    @ParameterizedTest
    @CsvSource({"1, 2e-4", "2, 5e-5", "3, 2e-5", "4, 1e-5"})
    void 三角関数曲面は枚数を増やすほど小さい誤差で収束する(int segments, double bound) {
        FittingResult result = SurfaceFitter.withDefaults().fit(wavePoints(), Experiments.waveInitial(segments));
        assertThat(result.converged()).isTrue();
        assertThat(result.iterations()).isLessThanOrEqualTo(25);
        assertThat(result.error().meanSquared()).isLessThan(bound);
        assertErrorNeverIncreases(result);
    }

    @Test
    void 当てはめた曲面はデータ点の間でも元の形状に近い() {
        BezierSurface surface = SurfaceFitter.withDefaults()
                .fit(wavePoints(), Experiments.waveInitial(3)).surface();
        for (double u = 0.2; u < 2.9; u += 0.1) {
            for (double v = 0.2; v < 2.9; v += 0.1) {
                Point3 point = surface.evaluate(new SurfaceParameter(u, v));
                assertThat(point.z()).isCloseTo(2 * Math.sin(point.x()) * Math.sin(point.y()), within(0.03));
            }
        }
    }

    @Test
    void 境界を固定すると境界曲線が動かない() {
        BezierSurface initial = Experiments.waveInitial(2);
        FittingResult result = SurfaceFitter.builder().fixed(FixedControlPoints.allSides()).build()
                .fit(wavePoints(), initial);
        assertThat(result.converged()).isTrue();
        assertThat(result.error().meanSquared()).isLessThan(2e-4);
        for (double t = 0.0; t <= 2.0; t += 0.1) {
            for (SurfaceParameter parameter : List.of(
                    new SurfaceParameter(t, 0.0), new SurfaceParameter(t, 2.0),
                    new SurfaceParameter(0.0, t), new SurfaceParameter(2.0, t))) {
                Fixtures.assertClose(result.surface().evaluate(parameter), initial.evaluate(parameter), 1e-12);
            }
        }
    }

    @Test
    void 球面に両端を極に閉じた曲面を当てはめる() {
        List<Point3> points = SampleShapes.sphere(24, 24, new SplittableRandom(1));
        FittingResult result = SurfaceFitter.builder().fixed(POLES).build()
                .fit(points, Experiments.sphereInitial(4));
        assertThat(result.converged()).isTrue();
        assertThat(result.error().meanSquared()).isLessThan(2e-3);
        assertErrorNeverIncreases(result);
        for (double u = 0.0; u < 4.0; u += 0.1) {
            for (double v = 0.0; v <= 2.0; v += 0.1) {
                assertThat(result.surface().evaluate(new SurfaceParameter(u, v)).norm())
                        .isCloseTo(SampleShapes.SPHERE_RADIUS, within(0.15));
            }
        }
    }

    @Test
    void 円筒からグラスの形を作る() {
        List<Point3> points = SampleShapes.glass(24, 6, 0.0, new SplittableRandom(1));
        FittingResult result = SurfaceFitter.withDefaults().fit(points, Experiments.glassInitial());
        assertThat(result.converged()).isTrue();
        assertThat(result.error().meanSquared()).isLessThan(3e-3);
        assertErrorNeverIncreases(result);
    }

    @Test
    void 対称性を利用すると誤差を含むデータでも元の形状に近づく() {
        List<Point3> noisy = SampleShapes.glass(12, 3, 0.1, new SplittableRandom(1));
        List<Point3> symmetric = PointSymmetry.rotate(noisy, Point3.ORIGIN, new Point3(0, 0, 1), 4);
        List<Point3> truth = SampleShapes.glass(24, 6, 0.0, new SplittableRandom(2));

        double error = distanceTo(truth, SurfaceFitter.withDefaults().fit(noisy, Experiments.glassInitial()));
        double symmetricError =
                distanceTo(truth, SurfaceFitter.withDefaults().fit(symmetric, Experiments.glassInitial()));

        assertThat(symmetricError).isLessThan(error);
    }

    @Test
    void 結果の曲面を分割して続けると誤差が小さくなる() {
        FittingResult coarse = SurfaceFitter.withDefaults().fit(wavePoints(), Experiments.waveInitial(1));
        FittingResult fine = SurfaceFitter.withDefaults().fit(wavePoints(), coarse.surface().refine(2, 2));
        assertThat(fine.surface().layout().patches()).isEqualTo(4);
        // 分割は形を変えずに自由度だけを増やすので、最初の反復から元の誤差を下回る
        assertThat(fine.history().getFirst().meanSquared()).isLessThan(coarse.error().meanSquared());
        assertErrorNeverIncreases(fine);
    }

    @Test
    void データ点の並び順によらない() {
        List<Point3> points = wavePoints();
        List<Point3> shuffled = new ArrayList<>(points);
        Collections.shuffle(shuffled, new Random(1));
        SurfaceFitter fitter = SurfaceFitter.withDefaults();
        BezierSurface a = fitter.fit(points, Experiments.waveInitial(2)).surface();
        BezierSurface b = fitter.fit(shuffled, Experiments.waveInitial(2)).surface();
        for (int p = 0; p < 6; p++) {
            for (int q = 0; q < 6; q++) {
                Fixtures.assertClose(a.controlPoint(p, q), b.controlPoint(p, q), 1e-7);
            }
        }
    }

    @Test
    void 初期パラメータ化と反復のたびに途中経過を通知する() {
        List<FittingStep> steps = new ArrayList<>();
        BezierSurface initial = Experiments.waveInitial(2);
        FittingResult result = SurfaceFitter.withDefaults().fit(wavePoints(), initial, steps::add);
        assertThat(steps).extracting(FittingStep::iteration)
                .containsExactlyElementsOf(IntStream.rangeClosed(0, result.iterations()).boxed().toList());
        assertThat(steps.getFirst().surface()).isSameAs(initial);
        assertThat(steps.getLast().surface()).isSameAs(result.surface());
        assertThat(steps.stream().skip(1).map(FittingStep::error).toList()).isEqualTo(result.history());
    }

    @Test
    void 反復回数の上限で打ち切る() {
        FittingResult result = SurfaceFitter.builder().maxIterations(1).build()
                .fit(wavePoints(), Experiments.waveInitial(2));
        assertThat(result.iterations()).isEqualTo(1);
        assertThat(result.converged()).isFalse();
        assertThat(result.parameters()).hasSize(wavePoints().size());
    }

    @Test
    void 誤った指定を拒否する() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> SurfaceFitter.withDefaults().fit(List.of(), Experiments.waveInitial(1)));
        assertThatIllegalArgumentException().isThrownBy(() -> SurfaceFitter.builder().tolerance(0.0));
        assertThatIllegalArgumentException().isThrownBy(() -> SurfaceFitter.builder().maxIterations(0));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> SurfaceFitter.builder().singularValueThreshold(1.0).build());
    }

    private static List<Point3> wavePoints() {
        return SampleShapes.wave(24, new SplittableRandom(1));
    }

    private static void assertErrorNeverIncreases(FittingResult result) {
        List<Double> errors = result.history().stream().map(FittingError::meanSquared).toList();
        for (int i = 1; i < errors.size(); i++) {
            assertThat(errors.get(i)).isLessThanOrEqualTo(errors.get(i - 1) * (1.0 + 1e-9));
        }
    }

    /** 元の形状の上の点から、当てはめた曲面までの平均二乗距離。 */
    private static double distanceTo(List<Point3> truth, FittingResult result) {
        List<SurfaceParameter> parameters = new Parameterizer().initialize(result.surface(), truth);
        return FittingError.of(result.surface(), truth, parameters).meanSquared();
    }
}
