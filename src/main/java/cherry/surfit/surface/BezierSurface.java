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

/**
 * 滑らかにつながった {@code K x L} 枚のテンソル積 Bézier 曲面。
 * <p>
 * 独立な制御点だけを保持し、パッチの継ぎ目の制御点は連続条件から計算する。そのため、どのような制御点を与えてもパッチは滑らかにつながる。
 * 曲面は、独立な制御点 {@code c_i} と重み関数 {@code N_i} の線形結合 {@code b(u, v) = sum_i c_i N_i(u, v)} で表せる。
 * <p>
 * 変更できないオブジェクトである。
 */
public final class BezierSurface {

    private final SurfaceLayout layout;

    private final Point3[][] controlPoints;

    /**
     * 曲面を作る。
     *
     * @param layout        パッチの並び。
     * @param controlPoints 独立な制御点。大きさは {@code layout.u().controlPoints()} x {@code layout.v().controlPoints()}。
     */
    public BezierSurface(SurfaceLayout layout, Point3[][] controlPoints) {
        this.layout = layout;
        this.controlPoints = ControlNets.copy(controlPoints);
        int sizeU = layout.u().controlPoints();
        int sizeV = layout.v().controlPoints();
        if (controlPoints.length != sizeU || controlPoints[0].length != sizeV) {
            throw new IllegalArgumentException("独立な制御点の数が合いません: 必要 " + sizeU + "x" + sizeV
                    + ", 指定 " + controlPoints.length + "x" + controlPoints[0].length);
        }
    }

    /** パッチの並び。 */
    public SurfaceLayout layout() {
        return layout;
    }

    /**
     * 独立な制御点。
     *
     * @param p u方向の番号。
     * @param q v方向の番号。
     */
    public Point3 controlPoint(int p, int q) {
        return controlPoints[p][q];
    }

    /** 曲面上の点を求める。 */
    public Point3 evaluate(SurfaceParameter parameter) {
        return derivative(parameter, 0, 0);
    }

    /**
     * 偏導関数の値を求める。
     *
     * @param parameter パラメータ値。
     * @param orderU    u についての微分の階数。
     * @param orderV    v についての微分の階数。
     */
    public Point3 derivative(SurfaceParameter parameter, int orderU, int orderV) {
        return derivative(
                layout.u().basis(parameter.u(), orderU), orderU,
                layout.v().basis(parameter.v(), orderV), orderV);
    }

    /**
     * 計算済みの重みから、偏導関数の値を求める。同じ点で何種類もの偏導関数を求めるときに、重みの計算を1度で済ませる。
     *
     * @param basisU u方向の重み。
     * @param orderU u についての微分の階数。
     * @param basisV v方向の重み。
     * @param orderV v についての微分の階数。
     */
    public Point3 derivative(Basis basisU, int orderU, Basis basisV, int orderV) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (int s = 0; s < basisU.size(); s++) {
            double weightU = basisU.weight(orderU, s);
            Point3[] row = controlPoints[basisU.index(s)];
            for (int t = 0; t < basisV.size(); t++) {
                double weight = weightU * basisV.weight(orderV, t);
                Point3 c = row[basisV.index(t)];
                x += weight * c.x();
                y += weight * c.y();
                z += weight * c.z();
            }
        }
        return new Point3(x, y, z);
    }

    /**
     * パッチを1枚取り出す。
     *
     * @param k u方向の番号。
     * @param l v方向の番号。
     */
    public BezierPatch patch(int k, int l) {
        Point3[][] netU = new Point3[controlPoints.length][];
        for (int p = 0; p < controlPoints.length; p++) {
            netU[p] = layout.v().expand(controlPoints[p])[l];
        }
        Point3[][] netV = ControlNets.transpose(netU);
        Point3[][] net = new Point3[netV.length][];
        for (int j = 0; j < netV.length; j++) {
            net[j] = layout.u().expand(netV[j])[k];
        }
        return new BezierPatch(ControlNets.transpose(net));
    }

    /**
     * u方向の1つの区間を2つに分割する。曲面の形は変わらず、独立な制御点が増える。
     *
     * @param segment 分割する区間。
     * @param t       分割位置。区間の中での位置を {@code (0, 1)} で指定する。
     */
    public BezierSurface splitU(int segment, double t) {
        SurfaceLayout split = new SurfaceLayout(layout.u().split(segment, t), layout.v());
        Point3[][] curves = ControlNets.transpose(controlPoints);
        for (int q = 0; q < curves.length; q++) {
            curves[q] = splitCurve(layout.u(), split.u(), curves[q], segment, t);
        }
        return new BezierSurface(split, ControlNets.transpose(curves));
    }

    /**
     * v方向の1つの区間を2つに分割する。曲面の形は変わらず、独立な制御点が増える。
     *
     * @param segment 分割する区間。
     * @param t       分割位置。区間の中での位置を {@code (0, 1)} で指定する。
     */
    public BezierSurface splitV(int segment, double t) {
        SurfaceLayout split = new SurfaceLayout(layout.u(), layout.v().split(segment, t));
        Point3[][] curves = new Point3[controlPoints.length][];
        for (int p = 0; p < curves.length; p++) {
            curves[p] = splitCurve(layout.v(), split.v(), controlPoints[p], segment, t);
        }
        return new BezierSurface(split, curves);
    }

    /**
     * 全てのパッチを等分する。曲面の形は変わらない。
     *
     * @param partsU u方向の各区間を分ける数。
     * @param partsV v方向の各区間を分ける数。
     */
    public BezierSurface refine(int partsU, int partsV) {
        if (partsU < 1 || partsV < 1) {
            throw new IllegalArgumentException("分割数は1以上でなければなりません: " + partsU + "x" + partsV);
        }
        BezierSurface refined = this;
        for (int k = layout.u().segments() - 1; k >= 0; k--) {
            for (int part = partsU; part > 1; part--) {
                refined = refined.splitU(k + partsU - part, 1.0 / part);
            }
        }
        for (int l = layout.v().segments() - 1; l >= 0; l--) {
            for (int part = partsV; part > 1; part--) {
                refined = refined.splitV(l + partsV - part, 1.0 / part);
            }
        }
        return refined;
    }

    private static Point3[] splitCurve(Axis before, Axis after, Point3[] curve, int segment, double t) {
        Point3[][] nets = before.expand(curve);
        Point3[][] halves = DeCasteljau.subdivide(nets[segment], t);
        Point3[][] split = new Point3[nets.length + 1][];
        for (int k = 0; k < nets.length; k++) {
            split[k < segment ? k : k + 1] = nets[k];
        }
        split[segment] = halves[0];
        split[segment + 1] = halves[1];
        return after.contract(split);
    }
}
