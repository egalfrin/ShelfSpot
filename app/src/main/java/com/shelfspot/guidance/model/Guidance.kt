package com.shelfspot.guidance.model

enum class Direction { LEFT, RIGHT, UP, DOWN, FOUND }

data class GuidanceState(val direction: Direction)
