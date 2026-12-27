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

/**
 * Bernstein 多項式。
 */
final class Bernstein {

    private Bernstein() {
    }

    /**
     * 指定した次数の全ての Bernstein 多項式の値を求める。
     *
     * @param degree 次数。
     * @param t      パラメータ値。{@code [0, 1]} の外でも多項式として計算する。
     * @return {@code B_0(t), ..., B_degree(t)}。
     */
    static double[] values(int degree, double t) {
        double s = 1.0 - t;
        double[] b = new double[degree + 1];
        b[0] = 1.0;
        for (int d = 1; d <= degree; d++) {
            b[d] = t * b[d - 1];
            for (int i = d - 1; i > 0; i--) {
                b[i] = s * b[i] + t * b[i - 1];
            }
            b[0] = s * b[0];
        }
        return b;
    }

    /**
     * 指定した次数の全ての Bernstein 多項式の導関数の値を求める。
     *
     * @param degree 次数。
     * @param order  微分の階数。0 なら多項式の値。
     * @param t      パラメータ値。
     * @return 各多項式の {@code order} 階導関数の値。
     */
    static double[] derivatives(int degree, int order, double t) {
        if (order > degree) {
            return new double[degree + 1];
        }
        double[] b = values(degree - order, t);
        for (int d = degree - order + 1; d <= degree; d++) {
            // B'(d, i) = d * (B(d-1, i-1) - B(d-1, i))
            double[] raised = new double[d + 1];
            for (int i = 0; i <= d; i++) {
                double left = i > 0 ? b[i - 1] : 0.0;
                double right = i < d ? b[i] : 0.0;
                raised[i] = d * (left - right);
            }
            b = raised;
        }
        return b;
    }
}
