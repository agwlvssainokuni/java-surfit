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

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.SplittableRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

class SingularValueDecompositionTest {

    private static final double THRESHOLD = 1e-10;

    @Test
    void 特異値が既知の行列を分解する() {
        // 特異値は 3√5 と √5
        double[][] a = {{3, 0}, {4, 5}};
        double[] w = new SingularValueDecomposition(a).singularValues();
        Arrays.sort(w);
        assertThat(w).containsExactly(new double[] {Math.sqrt(5), 3 * Math.sqrt(5)}, within(1e-14));
    }

    @Test
    void 残差が列空間に直交する() {
        SplittableRandom random = new SplittableRandom(3);
        double[][] a = randomMatrix(40, 12, random);
        double[] b = random.doubles(40).toArray();

        double[] x = new SingularValueDecomposition(a).solve(b, THRESHOLD);

        double[] residual = minus(multiply(a, x), b);
        for (int j = 0; j < 12; j++) {
            double dot = 0.0;
            for (int i = 0; i < 40; i++) {
                dot += a[i][j] * residual[i];
            }
            assertThat(dot).isCloseTo(0.0, within(1e-13));
        }
    }

    @Test
    void 条件の悪い行列でも元の解を復元する() {
        // 正規方程式では条件数が2乗になって解けない、列がほとんど平行な行列
        double e = 1e-7;
        double[][] a = {{1, 1, 1}, {e, 0, 0}, {0, e, 0}, {0, 0, e}};
        double[] expected = {1, 2, 3};
        double[] x = new SingularValueDecomposition(a).solve(multiply(a, expected), THRESHOLD);
        assertThat(x).containsExactly(expected, within(1e-7));
    }

    @Test
    void 階数が足りなければ最小の長さの解を返す() {
        double[][] a = {{1, 1}, {2, 2}, {3, 3}};
        double[] x = new SingularValueDecomposition(a).solve(new double[] {2, 4, 6}, THRESHOLD);
        assertThat(x).containsExactly(new double[] {1, 1}, within(1e-14));
    }

    @Test
    void 行数が列数より少ない行列も扱える() {
        double[][] a = {{1, 0, 1}, {0, 2, 0}};
        double[] x = new SingularValueDecomposition(a).solve(new double[] {4, 6}, THRESHOLD);
        assertThat(x).containsExactly(new double[] {2, 3, 2}, within(1e-14));
    }

    @Test
    void 零行列の解は零になる() {
        double[] x = new SingularValueDecomposition(new double[3][2]).solve(new double[] {1, 2, 3}, THRESHOLD);
        assertThat(x).containsExactly(0.0, 0.0);
    }

    private static double[][] randomMatrix(int rows, int columns, SplittableRandom random) {
        double[][] a = new double[rows][];
        for (int i = 0; i < rows; i++) {
            a[i] = random.doubles(columns, -1.0, 1.0).toArray();
        }
        return a;
    }

    private static double[] multiply(double[][] a, double[] x) {
        double[] y = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            for (int j = 0; j < x.length; j++) {
                y[i] += a[i][j] * x[j];
            }
        }
        return y;
    }

    private static double[] minus(double[] a, double[] b) {
        double[] c = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            c[i] = a[i] - b[i];
        }
        return c;
    }
}
