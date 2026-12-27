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

/**
 * 不規則に並んだ3次元のデータ点から、滑らかにつながった Bézier 曲面を構成する。
 * <p>
 * 入口は {@link cherry.surfit.SurfaceFitter}。初期曲面は {@link cherry.surfit.initial.InitialSurfaces} で作る。
 */
package cherry.surfit;
