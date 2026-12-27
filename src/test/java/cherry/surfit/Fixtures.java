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
import cherry.surfit.initial.InitialSurfaces;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;

import org.assertj.core.data.Offset;

import java.util.SplittableRandom;

import static org.assertj.core.api.Assertions.assertThat;

/** 試験で共通に使う部品。 */
public final class Fixtures {

    private Fixtures() {
    }

    /** 制御点を無作為に選んだ曲面を作る。 */
    public static BezierSurface randomSurface(SurfaceLayout layout, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        Point3[][] controlPoints = new Point3[layout.u().controlPoints()][layout.v().controlPoints()];
        for (Point3[] row : controlPoints) {
            for (int q = 0; q < row.length; q++) {
                row[q] = new Point3(random.nextDouble(), random.nextDouble(), random.nextDouble());
            }
        }
        return new BezierSurface(layout, controlPoints);
    }

    /** なだらかに起伏する曲面を作る。 */
    public static BezierSurface hill(SurfaceLayout layout) {
        return InitialSurfaces.approximate(layout, (u, v) ->
                new Point3(4 * u, 4 * v, Math.sin(3 * u) * Math.cos(2 * v)));
    }

    public static void assertClose(Point3 actual, Point3 expected, double tolerance) {
        Offset<Double> offset = Offset.offset(tolerance);
        assertThat(actual.x()).as("x").isCloseTo(expected.x(), offset);
        assertThat(actual.y()).as("y").isCloseTo(expected.y(), offset);
        assertThat(actual.z()).as("z").isCloseTo(expected.z(), offset);
    }
}
