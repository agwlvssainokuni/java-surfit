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

import cherry.surfit.geometry.Point3;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;
import cherry.surfit.surface.SurfaceParameter;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * 形状を Wavefront OBJ 形式で書き出す。
 */
public final class ObjWriter {

    private ObjWriter() {
    }

    /**
     * 曲面を四角形の網に分けて書き出す。
     *
     * @param path      出力先。
     * @param surface   曲面。
     * @param divisions 1枚のパッチの一辺を分ける数。
     */
    public static void writeSurface(Path path, BezierSurface surface, int divisions) throws IOException {
        SurfaceLayout layout = surface.layout();
        int countU = layout.u().segments() * divisions;
        int countV = layout.v().segments() * divisions;
        try (PrintWriter out = open(path)) {
            for (int i = 0; i <= countU; i++) {
                for (int j = 0; j <= countV; j++) {
                    writeVertex(out, surface.evaluate(new SurfaceParameter(
                            layout.u().length() * i / countU,
                            layout.v().length() * j / countV)));
                }
            }
            for (int i = 0; i < countU; i++) {
                for (int j = 0; j < countV; j++) {
                    int a = i * (countV + 1) + j + 1;
                    int b = a + countV + 1;
                    out.printf("f %d %d %d %d%n", a, b, b + 1, a + 1);
                }
            }
        }
    }

    /** データ点を書き出す。 */
    public static void writePoints(Path path, List<Point3> points) throws IOException {
        try (PrintWriter out = open(path)) {
            points.forEach(point -> writeVertex(out, point));
            for (int i = 1; i <= points.size(); i++) {
                out.printf("p %d%n", i);
            }
        }
    }

    private static PrintWriter open(Path path) throws IOException {
        return new PrintWriter(Files.newBufferedWriter(path, StandardCharsets.UTF_8));
    }

    private static void writeVertex(PrintWriter out, Point3 point) {
        out.printf(Locale.ROOT, "v %.9g %.9g %.9g%n", point.x(), point.y(), point.z());
    }
}
