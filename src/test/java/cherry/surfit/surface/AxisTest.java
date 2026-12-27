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

import cherry.surfit.Fixtures;
import cherry.surfit.geometry.Point3;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class AxisTest {

    private static final List<Axis> AXES = List.of(
            Axis.open(1, 1),
            Axis.open(3, 1),
            Axis.open(2, 3),
            Axis.open(3, 4),
            Axis.closed(3, 2),
            Axis.closed(2, 3),
            Axis.closed(4, 1),
            Axis.openWithWidths(3, 1.0, 0.5, 2.0),
            Axis.closedWithWidths(3, 1.0, 0.5, 2.0));

    @Test
    void 独立な制御点を数える() {
        assertThat(Axis.open(3, 1).controlPoints()).isEqualTo(4);
        assertThat(Axis.open(3, 2).controlPoints()).isEqualTo(6);
        assertThat(Axis.open(3, 4).controlPoints()).isEqualTo(10);
        assertThat(Axis.closed(3, 4).controlPoints()).isEqualTo(8);
    }

    @Test
    void 重みの総和は1になる() {
        for (Axis axis : AXES) {
            for (int i = 0; i <= 20; i++) {
                double[] weights = dense(axis, axis.length() * i / 20, 0);
                assertThat(Arrays.stream(weights).sum()).as("%s", axis).isCloseTo(1.0, within(1e-14));
            }
        }
    }

    @Test
    void 継ぎ目の前後で値と1階導関数が連続になる() {
        double h = 1e-9;
        for (Axis axis : AXES) {
            for (int k = axis.isClosed() ? 0 : 1; k < axis.segments(); k++) {
                for (int order = 0; order <= 1; order++) {
                    double[] before = dense(axis, axis.start(k) - h, order);
                    double[] after = dense(axis, axis.start(k) + h, order);
                    assertThat(before).as("%s", axis).containsExactly(after, within(1e-6));
                }
            }
        }
    }

    @Test
    void 継ぎ目の制御点は両隣を幅の比で内分する() {
        Axis axis = Axis.openWithWidths(3, 1.0, 3.0);
        Point3[] independent = new Point3[axis.controlPoints()];
        for (int p = 0; p < independent.length; p++) {
            independent[p] = new Point3(p, p * p, 0.0);
        }

        Point3[][] nets = axis.expand(independent);

        // alpha : beta = w_{k+1} : w_k = 3 : 1
        Point3 joint = independent[2].times(0.75).plus(independent[3].times(0.25));
        Fixtures.assertClose(nets[0][3], joint, 1e-14);
        Fixtures.assertClose(nets[1][0], joint, 1e-14);
        assertThat(axis.contract(nets)).containsExactly(independent);
    }

    @Test
    void パラメータ値から区間と位置を求める() {
        Axis open = Axis.openWithWidths(3, 1.0, 0.5, 2.0);
        assertThat(open.segmentAt(1.25)).isEqualTo(1);
        assertThat(open.localAt(1.25)).isEqualTo(0.5);
        assertThat(open.segmentAt(1.5)).isEqualTo(2);
        assertThat(open.segmentAt(-0.5)).isZero();
        assertThat(open.localAt(-0.5)).isEqualTo(-0.5);
        assertThat(open.segmentAt(4.5)).isEqualTo(2);
        assertThat(open.localAt(4.5)).isEqualTo(1.5);
        assertThat(open.contains(4.5)).isFalse();

        Axis closed = Axis.closed(3, 4);
        assertThat(closed.segmentAt(-0.25)).isEqualTo(3);
        assertThat(closed.localAt(-0.25)).isEqualTo(0.75);
        assertThat(closed.segmentAt(4.0)).isZero();
        assertThat(closed.contains(-0.25)).isTrue();
    }

    @Test
    void 滑らかにつなげない指定を拒否する() {
        assertThatIllegalArgumentException().isThrownBy(() -> Axis.open(3, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> Axis.open(0, 1));
        assertThatIllegalArgumentException().isThrownBy(() -> Axis.open(1, 2));
        assertThatIllegalArgumentException().isThrownBy(() -> Axis.closed(3, 1));
        assertThatIllegalArgumentException().isThrownBy(() -> Axis.openWithWidths(3, 1.0, 0.0));
        assertThatIllegalArgumentException().isThrownBy(() -> Axis.openWithWidths(3, Double.NaN));
    }

    /** 同じ番号の重みを合計して、全ての独立な制御点の重みを並べる。 */
    private static double[] dense(Axis axis, double parameter, int order) {
        Basis basis = axis.basis(parameter, order);
        double[] dense = new double[axis.controlPoints()];
        for (int s = 0; s < basis.size(); s++) {
            dense[basis.index(s)] += basis.weight(order, s);
        }
        return dense;
    }
}
