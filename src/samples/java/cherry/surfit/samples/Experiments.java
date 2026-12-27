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

package cherry.surfit.samples;

import cherry.surfit.FittingResult;
import cherry.surfit.FittingStep;
import cherry.surfit.SurfaceFitter;
import cherry.surfit.geometry.Point3;
import cherry.surfit.geometry.PointSymmetry;
import cherry.surfit.initial.InitialSurfaces;
import cherry.surfit.samples.output.ExperimentResult;
import cherry.surfit.samples.output.ObjWriter;
import cherry.surfit.samples.output.ViewerWriter;
import cherry.surfit.solver.FixedControlPoints;
import cherry.surfit.solver.Side;
import cherry.surfit.surface.BezierSurface;
import cherry.surfit.surface.SurfaceLayout;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * 数値実験。3つの形状について、曲面の枚数、データ点の数、誤差の大きさを変えて当てはめ、収束の様子を表示する。
 * 当てはめの過程を見るための HTML（{@code index.html}）と、データ点、初期曲面、得られた曲面の OBJ ファイルを書き出す。
 */
public final class Experiments {

    private static final long SEED = 1;

    private static final int DIVISIONS = 12;

    /** ビューアに載せるデータ点の数の上限。 */
    private static final int VIEWED_POINTS = 576;

    private final Path directory;

    private final List<ExperimentResult> viewed = new ArrayList<>();

    private Experiments(Path directory) {
        this.directory = directory;
    }

    /**
     * 数値実験を実行する。
     *
     * @param args 出力先のディレクトリ。省略時は {@code build/experiment}。
     */
    public static void main(String[] args) throws IOException {
        Path directory = Path.of(args.length > 0 ? args[0] : "build/experiment");
        Files.createDirectories(directory);
        Experiments experiments = new Experiments(directory);
        experiments.wave();
        experiments.sphere();
        experiments.glass();
        Path viewer = directory.resolve("index.html");
        ViewerWriter.write(viewer, experiments.viewed);
        System.out.println();
        System.out.println("ビューア: " + viewer.toAbsolutePath().toUri());
    }

    private void wave() throws IOException {
        for (boolean fixed : new boolean[] {false, true}) {
            header("三角関数曲面 z = 2 sin(x) sin(y)" + (fixed ? "（境界を固定）" : ""));
            for (int segments = 1; segments <= 4; segments++) {
                wave(segments, 24, fixed);
            }
            for (int side : new int[] {12, 16, 20}) {
                wave(2, side, fixed);
            }
        }
    }

    private void wave(int segments, int side, boolean fixed) throws IOException {
        List<Point3> points = SampleShapes.wave(side, new SplittableRandom(SEED));
        BezierSurface initial = waveInitial(segments);
        run("三角関数曲面", "wave" + (fixed ? "-fixed" : ""), fixed ? "境界を固定" : "", points, initial,
                fixed ? FixedControlPoints.allSides() : FixedControlPoints.none(), side == 24);
    }

    private void sphere() throws IOException {
        header("球面（半径 10、極を固定）");
        for (int segments : new int[] {2, 3, 4, 6}) {
            sphere(segments, 24);
        }
        for (int side : new int[] {12, 16, 20, 28, 32}) {
            sphere(4, side);
        }
    }

    private void sphere(int segments, int side) throws IOException {
        List<Point3> points = SampleShapes.sphere(side, side, new SplittableRandom(SEED));
        run("球面", "sphere", "", points, sphereInitial(segments),
                FixedControlPoints.sides(Side.V_START, Side.V_END), side == 24);
    }

    private void glass() throws IOException {
        header("ワイングラス");
        for (int perPatch : new int[] {6, 3}) {
            glass(perPatch, 0.0, false);
            glass(perPatch, 0.1, false);
            glass(perPatch, 0.1, true);
            glass(perPatch, 0.2, false);
            glass(perPatch, 0.2, true);
        }
    }

    private void glass(int perPatch, double noise, boolean symmetric) throws IOException {
        List<Point3> points = SampleShapes.glass(4 * perPatch, perPatch, noise, new SplittableRandom(SEED));
        if (symmetric) {
            points = PointSymmetry.rotate(points, Point3.ORIGIN, new Point3(0.0, 0.0, 1.0), 4);
        }
        String condition = noise == 0.0 ? "誤差なし" : "±" + noise + (symmetric ? " 対称性" : "");
        String name = "glass" + (noise == 0.0 ? "" : "-noise" + noise) + (symmetric ? "-symmetric" : "");
        run("ワイングラス", name, condition, points, glassInitial(), FixedControlPoints.none(),
                points.size() <= VIEWED_POINTS);
    }

    /** 三角関数曲面の初期曲面。xy平面の上の正方形。 */
    public static BezierSurface waveInitial(int segments) {
        return InitialSurfaces.plane(SurfaceLayout.bicubic(segments, segments), Point3.ORIGIN,
                new Point3(2.0 * Math.PI, 0.0, 0.0), new Point3(0.0, 2.0 * Math.PI, 0.0));
    }

    /** 球面の初期曲面。両端を極に閉じた円筒。 */
    public static BezierSurface sphereInitial(int segments) {
        double radius = SampleShapes.SPHERE_RADIUS;
        return InitialSurfaces.capsule(SurfaceLayout.bicubicCylinder(segments, 2),
                new Point3(0.0, 0.0, -radius), new Point3(0.0, 0.0, radius), radius);
    }

    /** グラスの初期曲面。グラスを囲む円筒。 */
    public static BezierSurface glassInitial() {
        return InitialSurfaces.cylinder(SurfaceLayout.bicubicCylinder(4, 4),
                Point3.ORIGIN, new Point3(0.0, 0.0, SampleShapes.GLASS_HEIGHT), SampleShapes.GLASS_RADIUS);
    }

    private static void header(String title) {
        System.out.println();
        System.out.println(title);
        System.out.println("曲面数  データ点数  平均二乗誤差  最大二乗誤差  反復回数  収束  時間[ms]  条件");
    }

    private void run(String shape, String name, String condition, List<Point3> points, BezierSurface initial,
                     FixedControlPoints fixed, boolean view) throws IOException {
        SurfaceFitter fitter = SurfaceFitter.builder().fixed(fixed).build();
        List<FittingStep> steps = new ArrayList<>();
        long start = System.nanoTime();
        FittingResult result = fitter.fit(points, initial, steps::add);
        long elapsed = (System.nanoTime() - start) / 1_000_000;

        ExperimentResult experiment = new ExperimentResult(shape, condition, points, steps, result);
        System.out.printf("%-6s  %10d  %12.6g  %12.6g  %8d  %s  %8d  %s%n",
                experiment.patches(), points.size(), result.error().meanSquared(), result.error().maxSquared(),
                result.iterations(), result.converged() ? "はい  " : "いいえ", elapsed, condition);
        if (view) {
            viewed.add(experiment);
        }

        String prefix = name + "-" + experiment.patches() + "-" + points.size();
        ObjWriter.writePoints(directory.resolve(prefix + "-points.obj"), points);
        ObjWriter.writeSurface(directory.resolve(prefix + "-initial.obj"), initial, DIVISIONS);
        ObjWriter.writeSurface(directory.resolve(prefix + "-result.obj"), result.surface(), DIVISIONS);
    }
}
