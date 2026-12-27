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

/**
 * 3次元空間の点（またはベクトル）。
 *
 * @param x x座標。
 * @param y y座標。
 * @param z z座標。
 */
public record Point3(double x, double y, double z) {

    /** 原点（零ベクトル）。 */
    public static final Point3 ORIGIN = new Point3(0.0, 0.0, 0.0);

    /** ベクトルの和。 */
    public Point3 plus(Point3 other) {
        return new Point3(x + other.x, y + other.y, z + other.z);
    }

    /** ベクトルの差。 */
    public Point3 minus(Point3 other) {
        return new Point3(x - other.x, y - other.y, z - other.z);
    }

    /** スカラー倍。 */
    public Point3 times(double factor) {
        return new Point3(x * factor, y * factor, z * factor);
    }

    /** 内積。 */
    public double dot(Point3 other) {
        return x * other.x + y * other.y + z * other.z;
    }

    /** 外積。 */
    public Point3 cross(Point3 other) {
        return new Point3(
                y * other.z - z * other.y,
                z * other.x - x * other.z,
                x * other.y - y * other.x);
    }

    /** 長さ。 */
    public double norm() {
        return Math.sqrt(dot(this));
    }

    /** 二乗距離。 */
    public double distanceSquared(Point3 other) {
        double dx = x - other.x;
        double dy = y - other.y;
        double dz = z - other.z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** 線形補間 {@code (1 - t) * this + t * other}。 */
    public Point3 lerp(Point3 other, double t) {
        double s = 1.0 - t;
        return new Point3(s * x + t * other.x, s * y + t * other.y, s * z + t * other.z);
    }

    /** 全ての座標が有限の値か。 */
    public boolean isFinite() {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
    }
}
