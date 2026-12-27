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
 * 曲面上の一点を決めるパラメータ値。
 * <p>
 * 全てのパッチをつないだ定義域での値を表す。どのパッチのどの位置に当たるかは {@link Axis#segmentAt(double)} と
 * {@link Axis#localAt(double)} で求める。
 *
 * @param u u方向の値。
 * @param v v方向の値。
 */
public record SurfaceParameter(double u, double v) {
}
