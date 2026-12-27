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
 * 当てはめの結果。
 *
 * @param surface    得られた曲面。
 * @param parameters 各データ点に対応するパラメータ値。
 * @param history    反復ごとの誤差。先頭が1回目。
 * @param converged  収束したか。偽なら、反復回数の上限に達して打ち切った。
 */
public record FittingResult(
        BezierSurface surface,
        List<SurfaceParameter> parameters,
        List<FittingError> history,
        boolean converged) {

    public FittingResult {
        parameters = List.copyOf(parameters);
        history = List.copyOf(history);
    }

    /** 反復回数。 */
    public int iterations() {
        return history.size();
    }

    /** 得られた曲面の誤差。 */
    public FittingError error() {
        return history.getLast();
    }
}
