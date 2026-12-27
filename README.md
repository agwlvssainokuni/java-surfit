# surfit

不規則に並んだ3次元のデータ点から、滑らかにつながった Bézier 曲面を構成する Java ライブラリです。

- Java 25 以上。実行時の依存ライブラリはありません
- 1枚から任意の `K x L` 枚まで、全てのパッチの制御点を同時に最小二乗法で求めます
- パッチは C1 連続、または G1 連続でつながります。円筒のように閉じた形も扱えます
- 境界曲線など、一部の制御点を固定したまま当てはめられます

円筒から始めて、576 個のデータ点（橙色）にワイングラスの形を当てはめた例です。

| 初期曲面 | 反復 1 回 | 反復 58 回（収束） |
| :---: | :---: | :---: |
| ![円筒の初期曲面と、その内外にあるデータ点](docs/images/glass-iteration-0.png) | ![大まかなグラスの形になった曲面](docs/images/glass-iteration-1.png) | ![脚や丸みまでデータ点に合った曲面](docs/images/glass-iteration-58.png) |

## 使い方

```java
List<Point3> points = ...;  // データ点。並び順は問わない

// 初期曲面: xy平面の上の正方形を、2x2 枚の双3次 Bézier 曲面で作る
BezierSurface initial = InitialSurfaces.plane(SurfaceLayout.bicubic(2, 2),
        new Point3(0, 0, 0), new Point3(6, 0, 0), new Point3(0, 6, 0));

FittingResult result = SurfaceFitter.withDefaults().fit(points, initial);

result.converged();                                              // 収束したか
result.error().meanSquared();                                    // 平均二乗誤差
result.surface().evaluate(new SurfaceParameter(0.5, 1.2));       // 曲面上の点
result.surface().patch(0, 1).controlPoint(3, 3);                 // パッチの制御点
```

条件を指定する場合:

```java
SurfaceFitter fitter = SurfaceFitter.builder()
        .fixed(FixedControlPoints.allSides())  // 境界曲線を初期曲面のまま固定する
        .tolerance(1e-6)                       // 平均二乗誤差の変化がこれより小さくなれば収束とみなす（既定値 1e-5）
        .maxIterations(200)                    // 反復回数の上限（既定値 100）
        .build();
```

`tolerance` は二乗距離の絶対値です。データ点の座標の大きさに合わせて指定してください。

### 初期曲面を選ぶ

初期曲面は、データ点どうしの大まかな位置関係を与えます。データ点の形に近いものを選びます。

| データ点の形 | 初期曲面 |
| --- | --- |
| 地形のように広がる形 | `InitialSurfaces.plane` |
| 筒や器のような形 | `InitialSurfaces.cylinder` |
| 球のように閉じた形 | `InitialSurfaces.capsule`（`Side.V_START` と `Side.V_END` を固定する） |
| その他 | `InitialSurfaces.approximate` に関数で与える |

### 精度を上げる

曲面を分割して枚数を増やします。分割しても曲面の形は変わりません。

```java
// 初期曲面を分割して、最初から当てはめ直す
fitter.fit(points, initial.refine(2, 2));

// 結果の曲面を分割して、続きから当てはめる
fitter.fit(points, result.surface().refine(2, 2));

// 一部だけを分割する（u方向の区間 0 を 0.3 の位置で2つに分ける）
fitter.fit(points, result.surface().splitU(0, 0.3));
```

どちらの誤差が小さくなるかは、形によって異なります。

### 測定誤差を含むデータ点

形状が軸対称だと分かっていれば、`PointSymmetry.rotate` で対称な位置の点を加えると、歪みを抑えられます。

## 計算の流れ

1. **初期パラメータ化**: 各データ点に、初期曲面の上で最も近い点のパラメータ値 `(u, v)` を割り当てる
2. **制御点の計算**: 対応する点どうしの二乗距離の和が最小になる制御点を求める
3. **再パラメータ化**: 得られた曲面の上で最も近い点を求め直し、パラメータ値を更新する
4. 平均二乗誤差の変化が許容値より小さくなるまで、2と3を繰り返す

パッチの継ぎ目の制御点は、連続条件によって両隣の制御点から決まります。この条件を曲面の式に代入すると、何枚のパッチでも
「独立な制御点と重み関数の線形結合」`b(u, v) = Σ c_i N_i(u, v)` の形にまとまるので、1枚の場合と同じ計算で全ての制御点が求まります。

- 最も近い点は、曲面との差が接平面に直交する条件を Newton-Raphson 法で解いて求めます。途中でパッチの外に出たら、隣のパッチで計算を続けます
- 最小二乗問題は、デザイン行列の特異値分解で解きます。小さすぎる特異値は 0 とみなします

安定して計算するために、次の工夫を加えています。

- 初期パラメータ化の Newton-Raphson 法は、曲面上に格子状に並べた点のうち最も近いものから始めます
- Newton-Raphson 法の1歩で距離が縮まらなければ、縮まるまで歩幅を抑えます
- 制御点は、今の曲面からの変位として求めます。データ点が足りず1通りに決まらない部分は、今の曲面の形が残ります

## 数値実験とビューア

```bash
./gradlew experiment
```

3つの形状（三角関数曲面、球面、ワイングラス）に、条件を変えて曲面を当てはめ、次のものを `build/experiment` に書き出します。

- `index.html`: 当てはめの過程を見るビューア。ブラウザで直接開けます。形を回転・拡大しながら、反復ごとの変化と誤差のグラフを確かめられます
- `*.obj`: データ点（`-points`）、初期曲面（`-initial`）、得られた曲面（`-result`）

![ビューアの画面。左に曲面とデータ点の3次元表示、右に反復ごとの誤差のグラフと条件の一覧がある](docs/images/viewer.png)

結果の一部:

| 形状 | 曲面数 | データ点 | 条件 | 平均二乗誤差 | 反復回数 |
| --- | --- | ---: | --- | ---: | ---: |
| 三角関数曲面 | 1x1 | 576 | | 1.32e-4 | 17 |
| 三角関数曲面 | 2x2 | 576 | | 2.39e-5 | 11 |
| 三角関数曲面 | 4x4 | 576 | | 4.39e-6 | 2 |
| 三角関数曲面 | 2x2 | 576 | 境界を固定 | 8.41e-5 | 14 |
| 球面（半径 10） | 4x2 | 576 | 極を固定 | 8.18e-4 | 20 |
| ワイングラス（高さ 13） | 4x4 | 576 | 誤差なし | 1.21e-3 | 58 |
| ワイングラス（高さ 13） | 4x4 | 576 | 誤差 ±0.1 | 4.10e-3 | 48 |

## 注意点

- **誤差が小さくても、形が正しいとは限りません。** データ点が足りないと、点のない縁の近くなどで曲面が大きく歪みます。
  例えばワイングラスは、144 点では誤差なしでも縁がめくれますが、576 点ではきれいな形になります。結果は形も見て確かめてください
- **収束と判定されても、誤差が最小とは限りません。** 誤差の減り方が一時的に緩やかになることがあります。`tolerance` を小さくするか、曲面を分割して続けてください
- 対応する点が曲面の端の外に出ると、曲面の式を端の外まで延長して計算します。`FittingResult.parameters()` に定義域の外の値が含まれることがあります
- 制御点の計算時間は、独立な制御点の数の2〜3乗で増えます。目安は、1回あたり 8x8 枚・1万点で 1 秒弱、16x16 枚・1万点で 20 秒弱です

## パッケージ構成

| パッケージ | 内容 |
| --- | --- |
| `cherry.surfit` | 入口の `SurfaceFitter` と、結果・途中経過・誤差 |
| `cherry.surfit.geometry` | 点 `Point3` と、データ点の扱い |
| `cherry.surfit.surface` | `BezierSurface`、パッチの並び `SurfaceLayout`、連続条件と重み関数 `Axis`、分割 |
| `cherry.surfit.parameterization` | 初期パラメータ化と再パラメータ化 `Parameterizer` |
| `cherry.surfit.solver` | 制御点の計算 `ControlPointSolver` と、固定する制御点の指定 |
| `cherry.surfit.initial` | 初期曲面 `InitialSurfaces` |

依存は一方向です。`surface` は `geometry` を、`parameterization` と `solver` は `surface` を、`initial` は `solver` を使います。
`Parameterizer` と `ControlPointSolver` は、それぞれ単独でも使えます。

## ビルド

```bash
./gradlew build
```

## ライセンス

[Apache License 2.0](LICENSE)
