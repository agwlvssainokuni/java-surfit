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

package cherry.surfit.geometry;

import org.junit.jupiter.api.Test;

import java.util.List;

import static cherry.surfit.Fixtures.assertClose;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class PointSymmetryTest {

    @Test
    void 軸のまわりに回転した点を加える() {
        List<Point3> rotated = PointSymmetry.rotate(
                List.of(new Point3(3, 1, 5)), new Point3(1, 1, 0), new Point3(0, 0, 2), 4);
        assertThat(rotated).hasSize(4);
        assertClose(rotated.get(0), new Point3(3, 1, 5), 1e-14);
        assertClose(rotated.get(1), new Point3(1, 3, 5), 1e-14);
        assertClose(rotated.get(2), new Point3(-1, 1, 5), 1e-14);
        assertClose(rotated.get(3), new Point3(1, -1, 5), 1e-14);
    }

    @Test
    void 誤った指定を拒否する() {
        assertThatIllegalArgumentException().isThrownBy(() ->
                PointSymmetry.rotate(List.of(), Point3.ORIGIN, new Point3(0, 0, 1), 0));
        assertThatIllegalArgumentException().isThrownBy(() ->
                PointSymmetry.rotate(List.of(), Point3.ORIGIN, Point3.ORIGIN, 2));
    }
}
