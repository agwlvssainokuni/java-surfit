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
 * 曲面を構成するパッチの並び。{@code K x L} 枚のパッチの次数、連続条件、位相を、方向ごとに {@link Axis} で定める。
 *
 * @param u u方向。
 * @param v v方向。
 */
public record SurfaceLayout(Axis u, Axis v) {

    /**
     * 開いた双3次の曲面の並びを作る。
     *
     * @param segmentsU u方向のパッチの数。
     * @param segmentsV v方向のパッチの数。
     */
    public static SurfaceLayout bicubic(int segmentsU, int segmentsV) {
        return new SurfaceLayout(Axis.open(3, segmentsU), Axis.open(3, segmentsV));
    }

    /**
     * u方向の始めと終わりがつながった、円筒位相の双3次の曲面の並びを作る。
     *
     * @param segmentsU u方向（周方向）のパッチの数。
     * @param segmentsV v方向（軸方向）のパッチの数。
     */
    public static SurfaceLayout bicubicCylinder(int segmentsU, int segmentsV) {
        return new SurfaceLayout(Axis.closed(3, segmentsU), Axis.open(3, segmentsV));
    }

    /** パッチの総数。 */
    public int patches() {
        return u.segments() * v.segments();
    }

    /** 独立な制御点の総数。 */
    public int controlPoints() {
        return u.controlPoints() * v.controlPoints();
    }

    /** パラメータ値が定義域に含まれるか。 */
    public boolean contains(SurfaceParameter parameter) {
        return u.contains(parameter.u()) && v.contains(parameter.v());
    }
}
