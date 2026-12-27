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

import cherry.surfit.FittingError;
import cherry.surfit.FittingStep;
import cherry.surfit.geometry.Point3;
import cherry.surfit.surface.BezierPatch;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 当てはめの過程をブラウザで見るための HTML を書き出す。
 * <p>
 * データも含めて1つのファイルにまとめる。外部のファイルやネットワークは使わない。
 */
public final class ViewerWriter {

    private static final String TEMPLATE = "viewer.html";

    private static final String PLACEHOLDER = "/*DATA*/null";

    private ViewerWriter() {
    }

    /** 結果をまとめて書き出す。 */
    public static void write(Path path, List<ExperimentResult> results) throws IOException {
        String template;
        try (InputStream in = ViewerWriter.class.getResourceAsStream(TEMPLATE)) {
            if (in == null) {
                throw new IOException("テンプレートがありません: " + TEMPLATE);
            }
            template = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        String data = results.stream().map(ViewerWriter::toJson).collect(Collectors.joining(",\n", "[", "]"));
        Files.writeString(path, template.replace(PLACEHOLDER, data));
    }

    private static String toJson(ExperimentResult experiment) {
        List<FittingStep> steps = experiment.steps();
        return "{\"shape\":" + quote(experiment.shape())
                + ",\"condition\":" + quote(experiment.condition())
                + ",\"patches\":" + quote(experiment.patches())
                + ",\"converged\":" + experiment.result().converged()
                + ",\"history\":[" + experiment.result().history().stream()
                        .map(ViewerWriter::errorToJson).collect(Collectors.joining(",")) + "]"
                + ",\"points\":" + pointsToJson(experiment.points())
                + ",\"steps\":[" + selectSteps(steps.size()).mapToObj(i -> stepToJson(steps.get(i)))
                        .collect(Collectors.joining(",")) + "]}";
    }

    /** 書き出す段階を選ぶ。形の変化が大きい初めのうちは全て、その後は間隔を広げながら選ぶ。最初と最後は必ず含む。 */
    private static IntStream selectSteps(int count) {
        return IntStream.concat(
                IntStream.iterate(0, i -> i < count - 1, i -> i < 5 ? i + 1 : i + Math.max(1, i / 3)),
                IntStream.of(count - 1));
    }

    private static String stepToJson(FittingStep step) {
        BezierSurface surface = step.surface();
        List<Point3> feet = step.parameters().stream().map(surface::evaluate).toList();
        return "{\"iteration\":" + step.iteration()
                + ",\"error\":" + errorToJson(step.error())
                + ",\"patches\":" + patchesToJson(surface)
                + ",\"feet\":" + pointsToJson(feet) + "}";
    }

    /** パッチごとに、制御点を {@code [u方向][v方向][x, y, z]} の配列で表す。 */
    private static String patchesToJson(BezierSurface surface) {
        SurfaceLayout layout = surface.layout();
        return IntStream.range(0, layout.u().segments()).boxed()
                .flatMap(k -> IntStream.range(0, layout.v().segments()).mapToObj(l -> surface.patch(k, l)))
                .map(ViewerWriter::patchToJson)
                .collect(Collectors.joining(",", "[", "]"));
    }

    private static String patchToJson(BezierPatch patch) {
        return IntStream.rangeClosed(0, patch.degreeU())
                .mapToObj(i -> pointsToJson(IntStream.rangeClosed(0, patch.degreeV())
                        .mapToObj(j -> patch.controlPoint(i, j)).toList()))
                .collect(Collectors.joining(",", "[", "]"));
    }

    private static String pointsToJson(List<Point3> points) {
        return points.stream()
                .map(p -> "[" + coordinate(p.x()) + "," + coordinate(p.y()) + "," + coordinate(p.z()) + "]")
                .collect(Collectors.joining(",", "[", "]"));
    }

    private static String errorToJson(FittingError error) {
        return "[" + significant(error.meanSquared()) + "," + significant(error.maxSquared()) + "]";
    }

    /** 小数第4位まで。 */
    private static String coordinate(double value) {
        return trim(BigDecimal.valueOf(value).setScale(4, RoundingMode.HALF_EVEN));
    }

    /** 有効数字6桁。 */
    private static String significant(double value) {
        return trim(BigDecimal.valueOf(value).round(new MathContext(6)));
    }

    private static String trim(BigDecimal value) {
        return value.signum() == 0 ? "0" : value.stripTrailingZeros().toString();
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\u003c") + "\"";
    }
}
