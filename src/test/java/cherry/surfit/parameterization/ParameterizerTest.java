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

import cherry.surfit.geometry.Point3;
import cherry.surfit.initial.InitialSurfaces;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;
import cherry.surfit.surface.SurfaceParameter;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static cherry.surfit.Fixtures.assertClose;
import static cherry.surfit.Fixtures.hill;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class ParameterizerTest {

    private final Parameterizer parameterizer = new Parameterizer();

    @Test
    void 曲面から離れた点を垂線の足に対応させる() {
        BezierSurface surface = hill(SurfaceLayout.bicubic(2, 2));
        SplittableRandom random = new SplittableRandom(1);
        for (int i = 0; i < 100; i++) {
            SurfaceParameter foot = new SurfaceParameter(random.nextDouble(0.1, 1.9), random.nextDouble(0.1, 1.9));
            Point3 normal = surface.derivative(foot, 1, 0).cross(surface.derivative(foot, 0, 1));
            Point3 point = surface.evaluate(foot).plus(normal.times(random.nextDouble(-0.2, 0.2) / normal.norm()));

            SurfaceParameter actual = parameterizer.initialize(surface, List.of(point)).getFirst();

            assertThat(actual.u()).isCloseTo(foot.u(), within(1e-8));
            assertThat(actual.v()).isCloseTo(foot.v(), within(1e-8));
        }
    }

    @Test
    void 初期値と別のパッチにある最も近い点を見つける() {
        BezierSurface surface = hill(SurfaceLayout.bicubic(4, 4));
        SurfaceParameter target = new SurfaceParameter(2.2, 1.7);
        List<SurfaceParameter> actual = parameterizer.reparameterize(surface,
                List.of(surface.evaluate(target)), List.of(new SurfaceParameter(0.6, 3.4)));
        assertThat(actual.getFirst().u()).isCloseTo(target.u(), within(1e-8));
        assertThat(actual.getFirst().v()).isCloseTo(target.v(), within(1e-8));
    }

    @Test
    void 閉じた方向の継ぎ目をまたいで計算を続ける() {
        BezierSurface surface = InitialSurfaces.cylinder(
                SurfaceLayout.bicubicCylinder(4, 1), Point3.ORIGIN, new Point3(0, 0, 1), 1.0);
        SurfaceParameter target = new SurfaceParameter(3.9, 0.5);
        List<SurfaceParameter> actual = parameterizer.reparameterize(surface,
                List.of(surface.evaluate(target)), List.of(new SurfaceParameter(0.2, 0.5)));
        assertThat(actual.getFirst().u()).isCloseTo(3.9, within(1e-8));
    }

    @Test
    void 端の外では多項式を延長して計算する() {
        BezierSurface plane = InitialSurfaces.plane(SurfaceLayout.bicubic(2, 2), Point3.ORIGIN,
                new Point3(2, 0, 0), new Point3(0, 2, 0));
        SurfaceParameter actual = parameterizer.initialize(plane, List.of(new Point3(-0.3, 2.4, 1.0))).getFirst();
        assertThat(actual.u()).isCloseTo(-0.3, within(1e-9));
        assertThat(actual.v()).isCloseTo(2.4, within(1e-9));
        assertThat(plane.layout().contains(actual)).isFalse();
    }

    @Test
    void 極小点でない停留点から始めても距離は増えない() {
        // 円筒の反対側の点は、距離が極大になる停留点の近く
        BezierSurface surface = InitialSurfaces.cylinder(
                SurfaceLayout.bicubicCylinder(4, 1), Point3.ORIGIN, new Point3(0, 0, 1), 1.0);
        Point3 point = new Point3(0.5, 0.0, 0.5);
        SurfaceParameter start = new SurfaceParameter(2.01, 0.5);
        SurfaceParameter actual = parameterizer.reparameterize(surface, List.of(point), List.of(start)).getFirst();
        assertClose(surface.evaluate(actual), new Point3(1.0, 0.0, 0.5), 0.02);
    }

    @Test
    void 極でも計算できる() {
        BezierSurface surface = InitialSurfaces.capsule(
                SurfaceLayout.bicubicCylinder(4, 2), new Point3(0, 0, -1), new Point3(0, 0, 1), 1.0);
        SurfaceParameter actual = parameterizer.reparameterize(surface,
                List.of(new Point3(0.0, 0.0, 1.5)), List.of(new SurfaceParameter(0.5, 2.0))).getFirst();
        assertThat(surface.evaluate(actual).distanceSquared(new Point3(0.0, 0.0, 1.5)))
                .isLessThanOrEqualTo(0.25);
    }

    @Test
    void 点とパラメータ値の数が違えば拒否する() {
        BezierSurface surface = hill(SurfaceLayout.bicubic(1, 1));
        assertThatIllegalArgumentException().isThrownBy(() ->
                parameterizer.reparameterize(surface, List.of(Point3.ORIGIN), List.of()));
        assertThatIllegalArgumentException().isThrownBy(() -> parameterizer.initialize(surface, List.of()));
    }
}
