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

import cherry.surfit.geometry.Point3;

import java.util.Arrays;
import java.util.stream.IntStream;

/**
 * 曲面のパラメータの1方向（u または v）について、パッチの並びとパッチ間の連続条件を定める。
 * <p>
 * この方向に並ぶパッチを「区間」と呼ぶ。区間 k は幅 {@code w_k} を持ち、全区間をつないだ {@code [0, length()]} をパラメータの定義域とする。
 * 区間の継ぎ目の制御点は、連続条件により両隣の制御点から決まる。
 *
 * <pre>
 * c[k][m] = c[k+1][0] = alpha * c[k][m-1] + beta * c[k+1][1]
 * alpha = w_{k+1} / (w_k + w_{k+1}),  beta = w_k / (w_k + w_{k+1})
 * </pre>
 *
 * 隣り合う区間の幅が等しければ {@code alpha = beta = 1/2} となり、各パッチの {@code [0, 1]} のパラメータについて C1 連続になる。幅が異なれば、
 * {@code alpha : beta = w_{k+1} : w_k} の G1 連続になる。
 * <p>
 * 継ぎ目を除いた残りの制御点を「独立な制御点」と呼ぶ。これが当てはめの未知数になる。
 */
public final class Axis {

    private final int degree;

    private final boolean closed;

    private final double[] breakpoints;

    /** 区間ごとの、値に影響する独立な制御点の番号。 */
    private final int[][] support;

    /** 区間ごとの、パッチの制御点を独立な制御点の線形結合で表す係数。{@code [区間][パッチの制御点][support の位置]}。 */
    private final double[][][] extraction;

    private Axis(int degree, boolean closed, double[] widths) {
        int segments = widths.length;
        if (segments < 1) {
            throw new IllegalArgumentException("区間が1つ以上必要です");
        }
        if (degree < 1) {
            throw new IllegalArgumentException("次数は1以上でなければなりません: " + degree);
        }
        if (degree < 2 && (segments > 1 || closed)) {
            throw new IllegalArgumentException("区間を滑らかにつなぐには2次以上でなければなりません: " + degree);
        }
        if (closed && segments * (degree - 1) < 3) {
            throw new IllegalArgumentException("閉じた方向には独立な制御点が3個以上必要です: 次数 "
                    + degree + ", 区間数 " + segments);
        }
        this.degree = degree;
        this.closed = closed;
        this.breakpoints = new double[segments + 1];
        for (int k = 0; k < segments; k++) {
            if (!(widths[k] > 0.0) || Double.isInfinite(widths[k])) {
                throw new IllegalArgumentException("区間の幅は正の有限の値でなければなりません: " + widths[k]);
            }
            breakpoints[k + 1] = breakpoints[k] + widths[k];
        }
        this.support = new int[segments][];
        this.extraction = new double[segments][][];
        for (int k = 0; k < segments; k++) {
            buildExtraction(k);
        }
    }

    /**
     * 開いた方向を作る。区間の幅は全て 1 とする。
     *
     * @param degree   次数。
     * @param segments 区間の数。
     */
    public static Axis open(int degree, int segments) {
        return new Axis(degree, false, unitWidths(segments));
    }

    /**
     * 始めと終わりがつながった（円筒位相の周方向のような）方向を作る。区間の幅は全て 1 とする。
     *
     * @param degree   次数。
     * @param segments 区間の数。
     */
    public static Axis closed(int degree, int segments) {
        return new Axis(degree, true, unitWidths(segments));
    }

    /**
     * 区間の幅を指定して、開いた方向を作る。
     *
     * @param degree 次数。
     * @param widths 各区間の幅。
     */
    public static Axis openWithWidths(int degree, double... widths) {
        return new Axis(degree, false, widths);
    }

    /**
     * 区間の幅を指定して、始めと終わりがつながった方向を作る。
     *
     * @param degree 次数。
     * @param widths 各区間の幅。
     */
    public static Axis closedWithWidths(int degree, double... widths) {
        return new Axis(degree, true, widths);
    }

    private static double[] unitWidths(int segments) {
        double[] widths = new double[Math.max(segments, 0)];
        Arrays.fill(widths, 1.0);
        return widths;
    }

    /** 次数。 */
    public int degree() {
        return degree;
    }

    /** 始めと終わりがつながっているか。 */
    public boolean isClosed() {
        return closed;
    }

    /** 区間の数。 */
    public int segments() {
        return breakpoints.length - 1;
    }

    /** 独立な制御点の数。 */
    public int controlPoints() {
        return segments() * (degree - 1) + (closed ? 0 : 2);
    }

    /** 定義域の長さ。定義域は {@code [0, length()]}。 */
    public double length() {
        return breakpoints[segments()];
    }

    /** 区間の始点のパラメータ値。 */
    public double start(int segment) {
        return breakpoints[segment];
    }

    /** 区間の幅。 */
    public double width(int segment) {
        return breakpoints[segment + 1] - breakpoints[segment];
    }

    /**
     * パラメータ値が属する区間を求める。区間の境界は、後ろの区間に属するものとする。
     * 開いた方向の定義域の外の値は、最も近い端の区間に属するものとして扱う。
     */
    public int segmentAt(double parameter) {
        double p = normalize(parameter);
        int low = 0;
        int high = segments() - 1;
        while (low < high) {
            int middle = (low + high + 1) >>> 1;
            if (breakpoints[middle] <= p) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }
        return low;
    }

    /** パラメータ値を、それが属する区間の中での位置（通常は {@code [0, 1]}）に変換する。 */
    public double localAt(double parameter) {
        int segment = segmentAt(parameter);
        return (normalize(parameter) - breakpoints[segment]) / width(segment);
    }

    /** 閉じた方向なら、パラメータ値を {@code [0, length())} の範囲に直す。開いた方向ならそのまま返す。 */
    public double normalize(double parameter) {
        if (!closed) {
            return parameter;
        }
        double length = length();
        double p = parameter % length;
        if (p < 0.0) {
            p += length;
        }
        return p < length ? p : 0.0;
    }

    /** パラメータ値が定義域に含まれるか。閉じた方向では常に真。 */
    public boolean contains(double parameter) {
        return closed || (0.0 <= parameter && parameter <= length());
    }

    /**
     * 区間を2つに分けた方向を作る。
     *
     * @param segment 分ける区間。
     * @param t       分ける位置。区間の中での位置を {@code (0, 1)} で指定する。
     */
    public Axis split(int segment, double t) {
        if (!(0.0 < t && t < 1.0)) {
            throw new IllegalArgumentException("分割位置は0と1の間でなければなりません: " + t);
        }
        double[] widths = new double[segments() + 1];
        for (int k = 0; k < segments(); k++) {
            widths[k < segment ? k : k + 1] = width(k);
        }
        widths[segment] = width(segment) * t;
        widths[segment + 1] = width(segment) * (1.0 - t);
        return new Axis(degree, closed, widths);
    }

    /**
     * 独立な制御点に対する重みを求める。
     *
     * @param parameter パラメータ値。開いた方向の定義域の外では、端の区間の多項式を延長する。
     * @param maxOrder  求める導関数の最大の階数。
     */
    public Basis basis(double parameter, int maxOrder) {
        int segment = segmentAt(parameter);
        double t = localAt(parameter);
        int[] indices = support[segment];
        double[][] weights = new double[maxOrder + 1][indices.length];
        double scale = 1.0;
        for (int order = 0; order <= maxOrder; order++) {
            double[] b = Bernstein.derivatives(degree, order, t);
            for (int i = 0; i <= degree; i++) {
                for (int s = 0; s < indices.length; s++) {
                    weights[order][s] += scale * b[i] * extraction[segment][i][s];
                }
            }
            scale /= width(segment);
        }
        return new Basis(indices, weights);
    }

    /** 独立な制御点の列から、区間ごとの制御点の列を求める。 */
    Point3[][] expand(Point3[] independent) {
        Point3[][] nets = new Point3[segments()][degree + 1];
        for (int k = 0; k < segments(); k++) {
            for (int i = 0; i <= degree; i++) {
                Point3 sum = Point3.ORIGIN;
                for (int s = 0; s < support[k].length; s++) {
                    double coefficient = extraction[k][i][s];
                    if (coefficient != 0.0) {
                        sum = sum.plus(independent[support[k][s]].times(coefficient));
                    }
                }
                nets[k][i] = sum;
            }
        }
        return nets;
    }

    /** 連続条件を満たす区間ごとの制御点の列から、独立な制御点を取り出す。 */
    Point3[] contract(Point3[][] nets) {
        Point3[] independent = new Point3[controlPoints()];
        for (int k = 0; k < segments(); k++) {
            for (int i = 0; i <= degree; i++) {
                if (isIndependent(k, i)) {
                    independent[index(k, i)] = nets[k][i];
                }
            }
        }
        return independent;
    }

    private boolean isIndependent(int segment, int i) {
        return (i > 0 || hasNoPrevious(segment)) && (i < degree || hasNoNext(segment));
    }

    private boolean hasNoPrevious(int segment) {
        return !closed && segment == 0;
    }

    private boolean hasNoNext(int segment) {
        return !closed && segment == segments() - 1;
    }

    private int index(int segment, int i) {
        return segment * (degree - 1) + (closed ? i - 1 : i);
    }

    /** 連続条件を代入して、区間の各制御点を独立な制御点の線形結合で表す。 */
    private void buildExtraction(int segment) {
        int segments = segments();
        // support の並び: 前の区間の制御点、この区間の制御点（0〜degree）、次の区間の制御点
        int size = degree + 3;
        int[] indices = new int[size];
        double[][] matrix = new double[degree + 1][size];
        for (int i = 0; i <= degree; i++) {
            if (isIndependent(segment, i)) {
                indices[i + 1] = index(segment, i);
                matrix[i][i + 1] = 1.0;
            }
        }
        if (!hasNoPrevious(segment)) {
            int previous = Math.floorMod(segment - 1, segments);
            double total = width(previous) + width(segment);
            indices[0] = index(previous, degree - 1);
            matrix[0][0] = width(segment) / total;
            matrix[0][2] = width(previous) / total;
        }
        if (!hasNoNext(segment)) {
            int next = (segment + 1) % segments;
            double total = width(segment) + width(next);
            indices[size - 1] = index(next, 1);
            matrix[degree][size - 3] = width(next) / total;
            matrix[degree][size - 1] = width(segment) / total;
        }
        // 使わない位置を詰める
        int[] used = IntStream.range(0, size)
                .filter(s -> Arrays.stream(matrix).anyMatch(row -> row[s] != 0.0))
                .toArray();
        support[segment] = Arrays.stream(used).map(s -> indices[s]).toArray();
        extraction[segment] = Arrays.stream(matrix)
                .map(row -> Arrays.stream(used).mapToDouble(s -> row[s]).toArray())
                .toArray(double[][]::new);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof Axis other
                && degree == other.degree
                && closed == other.closed
                && Arrays.equals(breakpoints, other.breakpoints);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * degree + Boolean.hashCode(closed)) + Arrays.hashCode(breakpoints);
    }

    @Override
    public String toString() {
        return "Axis[degree=" + degree + ", closed=" + closed + ", breakpoints=" + Arrays.toString(breakpoints) + "]";
    }
}
