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
import cherry.surfit.surface.Axis;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;
import cherry.surfit.surface.SurfaceParameter;

import org.junit.jupiter.api.Test;

import static cherry.surfit.Fixtures.assertClose;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class InitialSurfacesTest {

    @Test
    void 平面を作る() {
        SurfaceLayout layout = new SurfaceLayout(Axis.openWithWidths(3, 1.0, 0.5), Axis.open(3, 3));
        BezierSurface plane = InitialSurfaces.plane(layout,
                new Point3(1, 2, 3), new Point3(3, 0, 1), new Point3(0, 6, 0));
        assertClose(plane.evaluate(new SurfaceParameter(0.0, 0.0)), new Point3(1, 2, 3), 1e-12);
        assertClose(plane.evaluate(new SurfaceParameter(0.5, 2.0)), new Point3(2, 6, 3 + 1.0 / 3), 1e-12);
        assertClose(plane.evaluate(new SurfaceParameter(1.5, 3.0)), new Point3(4, 8, 4), 1e-12);
    }

    @Test
    void 傾いた円筒を作る() {
        Point3 bottom = new Point3(1, 1, 1);
        Point3 top = new Point3(3, 2, 3);
        BezierSurface cylinder = InitialSurfaces.cylinder(SurfaceLayout.bicubicCylinder(4, 2), bottom, top, 2.0);
        Point3 direction = top.minus(bottom).times(1.0 / 3.0);
        for (double u = 0.0; u < 4.0; u += 0.1) {
            Point3 offset = cylinder.evaluate(new SurfaceParameter(u, 0.5)).minus(bottom);
            double along = offset.dot(direction);
            assertThat(along).isCloseTo(0.75, within(1e-12));
            assertThat(offset.minus(direction.times(along)).norm()).isCloseTo(2.0, within(0.02));
        }
    }

    @Test
    void 両端を極に閉じた円筒を作る() {
        Point3 bottom = new Point3(0, 0, -1);
        Point3 top = new Point3(0, 0, 1);
        BezierSurface capsule = InitialSurfaces.capsule(SurfaceLayout.bicubicCylinder(4, 2), bottom, top, 1.0);
        for (double u = 0.0; u < 4.0; u += 0.3) {
            assertClose(capsule.evaluate(new SurfaceParameter(u, 0.0)), bottom, 1e-14);
            assertClose(capsule.evaluate(new SurfaceParameter(u, 2.0)), top, 1e-14);
        }
    }

    @Test
    void 位相の合わない並びを拒否する() {
        assertThatIllegalArgumentException().isThrownBy(() -> InitialSurfaces.plane(
                SurfaceLayout.bicubicCylinder(4, 1), Point3.ORIGIN, new Point3(1, 0, 0), new Point3(0, 1, 0)));
        assertThatIllegalArgumentException().isThrownBy(() -> InitialSurfaces.cylinder(
                SurfaceLayout.bicubic(4, 1), Point3.ORIGIN, new Point3(0, 0, 1), 1.0));
        assertThatIllegalArgumentException().isThrownBy(() -> InitialSurfaces.cylinder(
                SurfaceLayout.bicubicCylinder(4, 1), Point3.ORIGIN, Point3.ORIGIN, 1.0));
    }
}
