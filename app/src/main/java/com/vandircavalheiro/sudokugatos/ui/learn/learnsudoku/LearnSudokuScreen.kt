package com.vandircavalheiro.sudokugatos.ui.learn.learnsudoku

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.destinations.LearnBasicDestination
import com.vandircavalheiro.sudokugatos.destinations.LearnHiddenPairsDestination
import com.vandircavalheiro.sudokugatos.destinations.LearnNakedPairsDestination
import com.vandircavalheiro.sudokugatos.destinations.LearnSudokuRulesDestination
import com.vandircavalheiro.sudokugatos.ui.components.AnimatedNavigation
import com.vandircavalheiro.sudokugatos.ui.learn.components.LearnRowItem
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Destination(style = AnimatedNavigation::class)
@Composable
fun LearnSudokuScreen(
    navigator: DestinationsNavigator
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        LazyColumn {
            item {
                LearnRowItem(
                    title = stringResource(R.string.learn_sudoku_rules),
                    onClick = { navigator.navigate(LearnSudokuRulesDestination()) }
                )
                LearnRowItem(
                    title = stringResource(R.string.learn_basic_title),
                    onClick = { navigator.navigate(LearnBasicDestination()) }
                )
                LearnRowItem(
                    title = stringResource(R.string.naked_pairs_title),
                    onClick = { navigator.navigate(LearnNakedPairsDestination()) }
                )
                LearnRowItem(
                    title = stringResource(R.string.learn_hidden_pairs_title),
                    onClick = { navigator.navigate(LearnHiddenPairsDestination()) }
                )
            }
        }
    }
}
