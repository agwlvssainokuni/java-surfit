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

/**
 * 特異値分解 {@code A = U W V^T} と、それを用いた線形最小二乗問題の解法。
 * <p>
 * Householder 変換で {@code A = Q R} と分解した後、{@code R} に片側 Jacobi 法を適用する。行数が列数より少ない行列も扱える。
 */
final class SingularValueDecomposition {

    private static final int MAX_SWEEPS = 60;

    private static final double ORTHOGONALITY_TOLERANCE = 1e-15;

    private final int rows;

    private final int columns;

    /** Householder ベクトル（列ごと）。先頭から {@code k} 個の要素は使わない。 */
    private final double[][] reflectors;

    /** {@code R} の特異値分解の {@code U W}（列ごと）。 */
    private final double[][] scaledU;

    /** {@code V}（列ごと）。 */
    private final double[][] v;

    private final double[] singularValues;

    /**
     * 特異値分解を行う。
     *
     * @param a 分解する行列（行ごと）。変更しない。
     */
    SingularValueDecomposition(double[][] a) {
        rows = a.length;
        columns = a[0].length;

        double[][] work = new double[columns][rows];
        for (int j = 0; j < columns; j++) {
            for (int i = 0; i < rows; i++) {
                work[j][i] = a[i][j];
            }
        }
        reflectors = new double[Math.min(rows, columns)][];
        triangularize(work);

        scaledU = new double[columns][columns];
        for (int j = 0; j < columns; j++) {
            System.arraycopy(work[j], 0, scaledU[j], 0, Math.min(j + 1, rows));
        }
        v = new double[columns][columns];
        for (int j = 0; j < columns; j++) {
            v[j][j] = 1.0;
        }
        orthogonalize();

        singularValues = new double[columns];
        for (int j = 0; j < columns; j++) {
            singularValues[j] = Math.sqrt(dot(scaledU[j], scaledU[j], 0));
        }
    }

    /** 特異値（順不同）。 */
    double[] singularValues() {
        return singularValues.clone();
    }

    /**
     * {@code |A x - b|} を最小にする {@code x} を求める。解が一意でなければ、その中で長さが最小のものを返す。
     *
     * @param b         右辺。
     * @param threshold 最大の特異値に対する比がこの値以下の特異値を 0 とみなし、その逆数を 0 に置き換える。
     * @return 解。
     */
    double[] solve(double[] b, double threshold) {
        double[] qtb = b.clone();
        for (int k = 0; k < reflectors.length; k++) {
            reflect(reflectors[k], qtb, k);
        }

        double largest = 0.0;
        for (double w : singularValues) {
            largest = Math.max(largest, w);
        }

        double[] x = new double[columns];
        int length = Math.min(rows, columns);
        for (int j = 0; j < columns; j++) {
            double w = singularValues[j];
            if (w <= threshold * largest) {
                continue;
            }
            // u_j = scaledU[j] / w なので、(u_j . b) / w = (scaledU[j] . b) / w^2
            double sum = 0.0;
            for (int i = 0; i < length; i++) {
                sum += scaledU[j][i] / w * qtb[i];
            }
            double coefficient = sum / w;
            for (int i = 0; i < columns; i++) {
                x[i] += coefficient * v[j][i];
            }
        }
        return x;
    }

    /** Householder 変換で上三角行列にする。 */
    private void triangularize(double[][] work) {
        for (int k = 0; k < reflectors.length; k++) {
            double[] reflector = new double[rows];
            System.arraycopy(work[k], k, reflector, k, rows - k);
            double norm = Math.sqrt(dot(reflector, reflector, k));
            if (norm > 0.0) {
                reflector[k] += Math.copySign(norm, reflector[k]);
                double length = Math.sqrt(dot(reflector, reflector, k));
                for (int i = k; i < rows; i++) {
                    reflector[i] /= length;
                }
            }
            reflectors[k] = reflector;
            for (int j = k; j < columns; j++) {
                reflect(reflector, work[j], k);
            }
        }
    }

    /** 列どうしが直交するまで、列の組ごとに回転を施す。 */
    private void orthogonalize() {
        for (int sweep = 0; sweep < MAX_SWEEPS; sweep++) {
            boolean rotated = false;
            for (int p = 0; p < columns - 1; p++) {
                for (int q = p + 1; q < columns; q++) {
                    rotated |= rotate(p, q);
                }
            }
            if (!rotated) {
                return;
            }
        }
    }

    private boolean rotate(int p, int q) {
        double[] up = scaledU[p];
        double[] uq = scaledU[q];
        double alpha = dot(up, up, 0);
        double beta = dot(uq, uq, 0);
        double gamma = dot(up, uq, 0);
        if (gamma == 0.0 || Math.abs(gamma) <= ORTHOGONALITY_TOLERANCE * Math.sqrt(alpha) * Math.sqrt(beta)) {
            return false;
        }
        double zeta = (beta - alpha) / (2.0 * gamma);
        double t = Math.copySign(1.0, zeta) / (Math.abs(zeta) + Math.hypot(1.0, zeta));
        double c = 1.0 / Math.hypot(1.0, t);
        double s = c * t;
        applyRotation(up, uq, c, s);
        applyRotation(v[p], v[q], c, s);
        return true;
    }

    private static void applyRotation(double[] p, double[] q, double c, double s) {
        for (int i = 0; i < p.length; i++) {
            double pi = p[i];
            double qi = q[i];
            p[i] = c * pi - s * qi;
            q[i] = s * pi + c * qi;
        }
    }

    private static void reflect(double[] reflector, double[] target, int from) {
        double projection = 2.0 * dot(reflector, target, from);
        for (int i = from; i < target.length; i++) {
            target[i] -= projection * reflector[i];
        }
    }

    /** 内積。計算時間の大半を占めるので、4要素ずつ並行して足し込む。 */
    private static double dot(double[] a, double[] b, int from) {
        double sum0 = 0.0;
        double sum1 = 0.0;
        double sum2 = 0.0;
        double sum3 = 0.0;
        int i = from;
        for (; i < a.length - 3; i += 4) {
            sum0 += a[i] * b[i];
            sum1 += a[i + 1] * b[i + 1];
            sum2 += a[i + 2] * b[i + 2];
            sum3 += a[i + 3] * b[i + 3];
        }
        double sum = sum0 + sum1 + sum2 + sum3;
        for (; i < a.length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }
}
