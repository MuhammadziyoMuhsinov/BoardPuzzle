package com.squaregames.ballisticpuzzle

/**
 * Defines 30 handcrafted levels using simple primitives:
 * - shots: allowed shots
 * - par: shots for 3★
 * - targets: list of (x,y,r)
 * - walls: list of rect walls (left,top,right,bottom)
 *
 * Coordinates are normalized 0..1; GameView scales to screen.
 */
data class Circle(val x: Float, val y: Float, val r: Float)
data class Wall(val l: Float, val t: Float, val r: Float, val b: Float)

data class Level(
    val shots: Int,
    val par: Int,
    val targets: List<Circle>,
    val walls: List<Wall>
)

object LevelData {
    val levels: List<Level> = buildList {
        // Pack 1: Basics (10)
        add(Level(3, 2, listOf(Circle(.8f,.7f,.04f)), listOf()))
        add(Level(3, 2, listOf(Circle(.7f,.6f,.04f), Circle(.85f,.3f,.04f)), listOf()))
        add(Level(4, 2, listOf(Circle(.6f,.6f,.04f), Circle(.9f,.5f,.04f)), listOf(Wall(.5f,.2f,.52f,.8f))))
        add(Level(4, 3, listOf(Circle(.85f,.8f,.04f), Circle(.85f,.2f,.04f)), listOf(Wall(.6f,.45f,.9f,.47f))))
        add(Level(5, 3, listOf(Circle(.75f,.75f,.04f), Circle(.9f,.65f,.04f), Circle(.9f,.25f,.04f)), listOf(Wall(.5f,.3f,.52f,.9f))))
        add(Level(4, 2, listOf(Circle(.7f,.5f,.04f), Circle(.85f,.5f,.04f)), listOf(Wall(.6f,.35f,.62f,.9f), Wall(.62f,.35f,.9f,.37f))))
        add(Level(4, 3, listOf(Circle(.8f,.4f,.04f), Circle(.9f,.8f,.04f)), listOf(Wall(.6f,.2f,.62f,.8f), Wall(.62f,.2f,.9f,.22f))))
        add(Level(5, 3, listOf(Circle(.8f,.3f,.04f), Circle(.8f,.7f,.04f), Circle(.9f,.5f,.04f)), listOf(Wall(.55f,.4f,.92f,.42f))))
        add(Level(5, 3, listOf(Circle(.88f,.25f,.04f), Circle(.88f,.75f,.04f), Circle(.7f,.5f,.04f)), listOf(Wall(.6f,.2f,.62f,.8f))))
        add(Level(5, 3, listOf(Circle(.9f,.5f,.04f), Circle(.8f,.6f,.04f), Circle(.8f,.4f,.04f)), listOf(Wall(.55f,.25f,.57f,.85f), Wall(.57f,.25f,.92f,.27f))))

        // Pack 2: Systems (10) – more walls/mazes
        add(Level(4, 2, listOf(Circle(.75f,.2f,.04f), Circle(.85f,.8f,.04f)), listOf(Wall(.6f,.4f,.92f,.42f))))
        add(Level(4, 3, listOf(Circle(.9f,.25f,.04f), Circle(.7f,.7f,.04f)), listOf(Wall(.55f,.2f,.57f,.9f), Wall(.57f,.7f,.92f,.72f))))
        add(Level(5, 3, listOf(Circle(.83f,.3f,.04f), Circle(.9f,.5f,.04f), Circle(.83f,.7f,.04f)), listOf(Wall(.6f,.2f,.92f,.22f), Wall(.6f,.78f,.92f,.8f))))
        add(Level(5, 3, listOf(Circle(.86f,.35f,.04f), Circle(.86f,.65f,.04f)), listOf(Wall(.62f,.2f,.64f,.9f), Wall(.64f,.45f,.92f,.47f))))
        add(Level(5, 3, listOf(Circle(.88f,.5f,.04f), Circle(.8f,.2f,.04f), Circle(.8f,.8f,.04f)), listOf(Wall(.58f,.3f,.92f,.32f), Wall(.58f,.68f,.92f,.7f))))
        add(Level(5, 3, listOf(Circle(.75f,.25f,.04f), Circle(.9f,.75f,.04f)), listOf(Wall(.6f,.2f,.62f,.8f), Wall(.62f,.5f,.92f,.52f))))
        add(Level(5, 3, listOf(Circle(.9f,.2f,.04f), Circle(.9f,.8f,.04f)), listOf(Wall(.6f,.4f,.92f,.42f), Wall(.6f,.55f,.92f,.57f))))
        add(Level(6, 4, listOf(Circle(.7f,.25f,.04f), Circle(.7f,.75f,.04f), Circle(.9f,.5f,.04f)), listOf(Wall(.58f,.2f,.6f,.9f), Wall(.6f,.45f,.92f,.47f))))
        add(Level(6, 4, listOf(Circle(.8f,.25f,.04f), Circle(.85f,.5f,.04f), Circle(.8f,.75f,.04f)), listOf(Wall(.6f,.3f,.92f,.32f), Wall(.6f,.68f,.92f,.7f), Wall(.75f,.32f,.77f,.68f))))
        add(Level(6, 4, listOf(Circle(.9f,.5f,.04f), Circle(.8f,.6f,.04f), Circle(.8f,.4f,.04f)), listOf(Wall(.58f,.2f,.6f,.9f), Wall(.6f,.25f,.92f,.27f), Wall(.6f,.73f,.92f,.75f))))

        // Pack 3: Mastery (10) – tight angles
        add(Level(4, 2, listOf(Circle(.88f,.5f,.03f), Circle(.75f,.3f,.03f)), listOf(Wall(.62f,.2f,.64f,.9f))))
        add(Level(5, 3, listOf(Circle(.82f,.25f,.03f), Circle(.82f,.75f,.03f), Circle(.9f,.5f,.03f)), listOf(Wall(.6f,.45f,.92f,.47f))))
        add(Level(5, 3, listOf(Circle(.9f,.6f,.03f), Circle(.9f,.4f,.03f)), listOf(Wall(.6f,.3f,.92f,.32f), Wall(.6f,.68f,.92f,.7f))))
        add(Level(5, 3, listOf(Circle(.78f,.25f,.03f), Circle(.9f,.75f,.03f)), listOf(Wall(.6f,.2f,.62f,.9f), Wall(.62f,.55f,.92f,.57f))))
        add(Level(6, 4, listOf(Circle(.85f,.2f,.03f), Circle(.85f,.8f,.03f), Circle(.75f,.5f,.03f)), listOf(Wall(.58f,.2f,.6f,.9f), Wall(.6f,.45f,.92f,.47f))))
        add(Level(6, 4, listOf(Circle(.9f,.5f,.03f), Circle(.8f,.6f,.03f), Circle(.8f,.4f,.03f)), listOf(Wall(.55f,.25f,.57f,.85f), Wall(.57f,.25f,.92f,.27f))))
        add(Level(6, 4, listOf(Circle(.86f,.35f,.03f), Circle(.86f,.65f,.03f)), listOf(Wall(.6f,.2f,.92f,.22f), Wall(.6f,.78f,.92f,.8f))))
        add(Level(6, 4, listOf(Circle(.8f,.25f,.03f), Circle(.85f,.5f,.03f), Circle(.8f,.75f,.03f)), listOf(Wall(.6f,.3f,.92f,.32f), Wall(.6f,.68f,.92f,.7f), Wall(.75f,.32f,.77f,.68f))))
        add(Level(6, 4, listOf(Circle(.88f,.25f,.03f), Circle(.88f,.75f,.03f), Circle(.7f,.5f,.03f)), listOf(Wall(.6f,.2f,.62f,.8f))))
        add(Level(7, 5, listOf(Circle(.9f,.5f,.03f), Circle(.8f,.6f,.03f), Circle(.8f,.4f,.03f)), listOf(Wall(.58f,.2f,.6f,.9f), Wall(.6f,.25f,.92f,.27f), Wall(.6f,.73f,.92f,.75f))))
    }

    val levelCount: Int get() = levels.size
}
