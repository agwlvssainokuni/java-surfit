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

package cherry.surfit.solver;

import cherry.surfit.surface.SurfaceLayout;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 当てはめの際に、既知の値として動かさない制御点の指定。
 * <p>
 * 辺を指定すると、その境界曲線を定める制御点を全て固定する。
 */
public final class FixedControlPoints {

    private static final FixedControlPoints NONE = new FixedControlPoints(Set.of(), Set.of());

    private final Set<Side> sides;

    private final Set<Index> indices;

    private FixedControlPoints(Set<Side> sides, Set<Index> indices) {
        this.sides = sides;
        this.indices = indices;
    }

    /** 固定しない。 */
    public static FixedControlPoints none() {
        return NONE;
    }

    /** 指定した辺を固定する。 */
    public static FixedControlPoints sides(Side... sides) {
        EnumSet<Side> set = EnumSet.noneOf(Side.class);
        set.addAll(List.of(sides));
        return new FixedControlPoints(set, Set.of());
    }

    /** 全ての辺を固定する。両方向とも開いた曲面に使う。 */
    public static FixedControlPoints allSides() {
        return sides(Side.values());
    }

    /**
     * 固定する制御点を1つ加える。
     *
     * @param p 独立な制御点の、u方向の番号。
     * @param q 独立な制御点の、v方向の番号。
     */
    public FixedControlPoints with(int p, int q) {
        Set<Index> added = new HashSet<>(indices);
        added.add(new Index(p, q));
        return new FixedControlPoints(sides, added);
    }

    /** 曲面の並びに合わない指定であれば例外を投げる。 */
    void validate(SurfaceLayout layout) {
        if (layout.u().isClosed() && (sides.contains(Side.U_START) || sides.contains(Side.U_END))) {
            throw new IllegalArgumentException("u方向は閉じているため、辺を固定できません");
        }
        if (layout.v().isClosed() && (sides.contains(Side.V_START) || sides.contains(Side.V_END))) {
            throw new IllegalArgumentException("v方向は閉じているため、辺を固定できません");
        }
        for (Index index : indices) {
            if (index.p < 0 || index.p >= layout.u().controlPoints()
                    || index.q < 0 || index.q >= layout.v().controlPoints()) {
                throw new IllegalArgumentException("固定する制御点の番号が範囲外です: " + index.p + ", " + index.q);
            }
        }
    }

    boolean isFixed(SurfaceLayout layout, int p, int q) {
        return p == 0 && sides.contains(Side.U_START)
                || p == layout.u().controlPoints() - 1 && sides.contains(Side.U_END)
                || q == 0 && sides.contains(Side.V_START)
                || q == layout.v().controlPoints() - 1 && sides.contains(Side.V_END)
                || indices.contains(new Index(p, q));
    }

    private record Index(int p, int q) {
    }
}
