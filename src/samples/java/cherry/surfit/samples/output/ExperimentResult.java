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

package cherry.surfit.samples.output;

import cherry.surfit.FittingResult;
import cherry.surfit.FittingStep;
import cherry.surfit.geometry.Point3;

import java.util.List;

/**
 * 1つの条件で当てはめた結果。
 *
 * @param shape     形状の名前。
 * @param condition 条件の説明。なければ空文字列。
 * @param points    データ点。
 * @param steps     途中経過。先頭は初期パラメータ化を終えた時点。
 * @param result    当てはめの結果。
 */
public record ExperimentResult(
        String shape, String condition, List<Point3> points, List<FittingStep> steps, FittingResult result) {

    /** 曲面の枚数を {@code KxL} の形で表す。 */
    public String patches() {
        var layout = result.surface().layout();
        return layout.u().segments() + "x" + layout.v().segments();
    }
}
