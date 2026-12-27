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

package cherry.surfit.samples;

import cherry.surfit.geometry.Point3;

import java.util.ArrayList;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * 数値実験に使う形状と、そのデータ点。
 * <p>
 * データ点は、形状のパラメータの範囲を格子に分け、各格子の中心付近から無作為に1点ずつ選ぶ。
 */
public final class SampleShapes {

    /** 球の半径。 */
    public static final double SPHERE_RADIUS = 10.0;

    /** グラスの高さ。 */
    public static final double GLASS_HEIGHT = 13.0;

    /** グラスの飲み口と台の半径。 */
    public static final double GLASS_RADIUS = 4.0;

    private SampleShapes() {
    }

    /**
     * 曲面 {@code z = 2 sin(x) sin(y)}（x, y は 0 から 2π）の上の点を選ぶ。
     *
     * @param side   一辺の格子の数。点の数は {@code side * side}。
     * @param random 乱数。
     */
    public static List<Point3> wave(int side, RandomGenerator random) {
        List<Point3> points = new ArrayList<>();
        for (int i = 0; i < side; i++) {
            for (int j = 0; j < side; j++) {
                double x = 2.0 * Math.PI * jitter(i, side, random);
                double y = 2.0 * Math.PI * jitter(j, side, random);
                points.add(new Point3(x, y, 2.0 * Math.sin(x) * Math.sin(y)));
            }
        }
        return points;
    }

    /**
     * 原点を中心とする球の上の点を選ぶ。
     *
     * @param around 周方向の格子の数。
     * @param along  軸方向の格子の数。
     * @param random 乱数。
     */
    public static List<Point3> sphere(int around, int along, RandomGenerator random) {
        List<Point3> points = new ArrayList<>();
        for (int i = 0; i < around; i++) {
            for (int j = 0; j < along; j++) {
                double longitude = 2.0 * Math.PI * jitter(i, around, random);
                double latitude = Math.PI * (jitter(j, along, random) - 0.5);
                points.add(around(SPHERE_RADIUS * Math.cos(latitude), longitude, SPHERE_RADIUS * Math.sin(latitude)));
            }
        }
        return points;
    }

    /**
     * グラスの上の点を選ぶ。グラスは、台・脚・底・胴の4つの部分をつないだ回転体で、z軸を中心に立つ。
     *
     * @param around 周方向の格子の数。
     * @param along  軸方向の、部分ごとの格子の数。
     * @param noise  各座標に加える誤差の大きさ。{@code [-noise, noise]} の一様乱数を加える。
     * @param random 乱数。
     */
    public static List<Point3> glass(int around, int along, double noise, RandomGenerator random) {
        List<Point3> points = new ArrayList<>();
        for (int part = 0; part < 4; part++) {
            for (int i = 0; i < around; i++) {
                for (int j = 0; j < along; j++) {
                    double angle = 2.0 * Math.PI * jitter(i, around, random);
                    double v = jitter(j, along, random);
                    Point3 point = switch (part) {
                        case 0 -> around(4.0 - 3.5 * v, angle, v);
                        case 1 -> around(0.5, angle, 1.0 + 4.0 * v);
                        case 2 -> around(4.0 * Math.sin(v * Math.PI / 2.0), angle, 9.0 - 4.0 * Math.cos(v * Math.PI / 2.0));
                        default -> around(4.0, angle, 9.0 + 4.0 * v);
                    };
                    points.add(point.plus(new Point3(
                            noise * (2.0 * random.nextDouble() - 1.0),
                            noise * (2.0 * random.nextDouble() - 1.0),
                            noise * (2.0 * random.nextDouble() - 1.0))));
                }
            }
        }
        return points;
    }

    private static Point3 around(double radius, double angle, double z) {
        return new Point3(radius * Math.cos(angle), radius * Math.sin(angle), z);
    }

    /** 格子の中心から、格子の幅の 1/4 までずらした位置を選ぶ。 */
    private static double jitter(int index, int count, RandomGenerator random) {
        return (index + 0.5 + 0.5 * (random.nextDouble() - 0.5)) / count;
    }
}
