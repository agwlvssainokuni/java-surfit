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
import cherry.surfit.SurfaceFitter;
import cherry.surfit.geometry.Point3;
import cherry.surfit.samples.Experiments;
import cherry.surfit.samples.SampleShapes;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.assertj.core.api.Assertions.assertThat;

class ViewerWriterTest {

    @TempDir
    private Path directory;

    @Test
    void データを埋め込んで外部を参照しないHTMLを書き出す() throws IOException {
        List<Point3> points = SampleShapes.wave(12, new SplittableRandom(1));
        List<FittingStep> steps = new ArrayList<>();
        FittingResult result = SurfaceFitter.withDefaults().fit(points, Experiments.waveInitial(2), steps::add);
        Path path = directory.resolve("index.html");

        ViewerWriter.write(path, List.of(new ExperimentResult("<形状>", "条件\"A\"", points, steps, result)));

        String html = Files.readString(path);
        assertThat(html)
                .doesNotContain("/*DATA*/")
                .contains("{\"shape\":\"\\u003c形状>\",\"condition\":\"条件\\\"A\\\"\",\"patches\":\"2x2\",\"converged\":true")
                .contains("\"iteration\":0,")
                .contains("\"iteration\":" + result.iterations() + ",")
                .doesNotContain("src=", "href=", "NaN,", "Infinity,\"");
    }
}
