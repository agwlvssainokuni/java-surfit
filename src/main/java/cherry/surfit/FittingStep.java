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

package cherry.surfit;

import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceParameter;

import java.util.List;

/**
 * 当てはめの途中経過。
 *
 * @param iteration  反復の回数。0 は初期パラメータ化を終えた時点。
 * @param surface    その時点の曲面。{@code iteration} が 0 なら初期曲面。
 * @param parameters その時点の、各データ点に対応するパラメータ値。
 * @param error      その時点の誤差。
 */
public record FittingStep(
        int iteration, BezierSurface surface, List<SurfaceParameter> parameters, FittingError error) {
}
