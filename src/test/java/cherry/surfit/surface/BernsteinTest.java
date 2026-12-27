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

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class BernsteinTest {

    @ParameterizedTest
    @ValueSource(doubles = {-0.3, 0.0, 0.25, 0.7, 1.0, 1.2})
    void 定義式と一致する(double t) {
        double s = 1.0 - t;
        assertThat(Bernstein.values(3, t)).containsExactly(
                new double[] {s * s * s, 3 * t * s * s, 3 * t * t * s, t * t * t}, within(1e-14));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3, 5, 8})
    void 総和は1で導関数の総和は0になる(int degree) {
        assertThat(Arrays.stream(Bernstein.values(degree, 0.37)).sum()).isCloseTo(1.0, within(1e-14));
        assertThat(Arrays.stream(Bernstein.derivatives(degree, 1, 0.37)).sum()).isCloseTo(0.0, within(1e-12));
        assertThat(Arrays.stream(Bernstein.derivatives(degree, 2, 0.37)).sum()).isCloseTo(0.0, within(1e-11));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5})
    void 導関数は差分商と一致する(int degree) {
        double t = 0.4;
        double h = 1e-5;
        for (int order = 1; order <= 2; order++) {
            double[] before = Bernstein.derivatives(degree, order - 1, t - h);
            double[] after = Bernstein.derivatives(degree, order - 1, t + h);
            double[] actual = Bernstein.derivatives(degree, order, t);
            for (int i = 0; i <= degree; i++) {
                assertThat(actual[i]).isCloseTo((after[i] - before[i]) / (2 * h), within(1e-7));
            }
        }
    }
}
