package com.example.palmistryshowcase.ui

sealed class Screen(val route: String) {
    object Menu : Screen("menu")
    object Setsumei : Screen("setsumei/{hand}") // expects "左" or "右"
    object PhotoPicker : Screen("photo_picker/{hand}") // expects "左" or "右"
    object DOBPicker : Screen("dob_picker")
    object Fortune : Screen("fortune")
    object Terms : Screen("terms")
    object Privacy : Screen("privacy")
    // ✅ FIX: Added legal compliance route to match iOS
    object CommercialTransactionAct : Screen("commercial_transaction_act")
    // ✅ NEW: Puzzle game route
    object PuzzleGame : Screen("puzzle_game")
    // ✅ NEW: Mandala meditation route
    object Mandala : Screen("mandala")

    // Helper function to create routes with parameters
    fun createRoute(vararg args: String): String {
        var result = route
        args.forEach { arg ->
            result = result.replaceFirst("{hand}", arg)
        }
        return result
    }
}
